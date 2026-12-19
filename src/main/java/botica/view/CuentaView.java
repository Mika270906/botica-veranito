package botica.view;

import botica.Contexto;
import botica.exception.AccesoDatosException;
import botica.model.contrato.IVendedor;
import botica.model.persona.Persona;
import botica.model.persona.Administrador;
import botica.model.persona.Quimico;
import botica.model.persona.Tecnico;
import botica.model.receta.RecetaRetenida;
import botica.model.reporte.LineaReposicion;
import botica.model.reporte.LineaVencimiento;
import botica.model.reporte.RecepcionResumen;
import botica.repository.AsistenciaRepository;
import botica.repository.AsistenciaRepository.RegistroAsistencia;
import botica.repository.EmpleadoRepository;
import botica.repository.RecetaConsultaRepository;
import botica.repository.ReporteRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class CuentaView {

    public static class AvisoItem {
        public final String clave;
        public final String titulo;
        public final String detalle;
        public final LocalDateTime fecha;

        public AvisoItem(String clave, String titulo, String detalle, LocalDateTime fecha) {
            this.clave = clave;
            this.titulo = titulo;
            this.detalle = detalle;
            this.fecha = fecha == null ? LocalDateTime.now() : fecha;
        }
    }

    // Cuántos días se sigue mostrando el aviso de una mercadería recibida
    private static final int PLAZO_DIAS_RECEPCION = 2;

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_HORA_RELOJ = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.of("es", "PE"));
    private static final DateTimeFormatter FMT_HORA_REG = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.of("es", "PE"));

    private final IVendedor usuario;
    private final Navegador nav;
    private final Region raizApp;
    private final Runnable alActualizarPerfil;

    private final ReporteRepository reporteRepo = new ReporteRepository();
    private final RecetaConsultaRepository recetaRepo = new RecetaConsultaRepository();
    private final AsistenciaRepository asistenciaRepo = new AsistenciaRepository();

    private boolean cfgStock = true;
    private boolean cfgVence = true;
    private boolean cfgCtrl = true;
    private boolean cfgRecep = true;
    private int cfgPlazo = 90;
    private boolean cfgBajaSaturacion = App.bajaSaturacion;
    private boolean cfgSugerencias = true;

    private final Set<String> leidas = new HashSet<>();   // avisos leídos; se guardan en un archivo por usuario
    private Timeline relojAsistencia;

    public CuentaView(IVendedor usuario, Navegador nav, Region raizApp, Runnable alActualizarPerfil) {
        this.usuario = usuario;
        this.nav = nav;
        this.raizApp = raizApp;
        this.alActualizarPerfil = alActualizarPerfil;
        cargarLeidas();
    }

    // ---- avisos leídos: se recuerdan aunque se cierre sesión o la aplicación ----

    private java.nio.file.Path archivoLeidas() {
        return java.nio.file.Path.of(System.getProperty("user.home"), ".botica-veranito",
                "leidas-" + usuario.getId() + ".txt");
    }

    private void cargarLeidas() {
        try {
            java.nio.file.Path f = archivoLeidas();
            if (java.nio.file.Files.exists(f)) {
                leidas.addAll(java.nio.file.Files.readAllLines(f, java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (java.io.IOException | RuntimeException e) {
            // si no se puede leer, los avisos simplemente vuelven a salir como nuevos
        }
    }

    private void guardarLeidas() {
        try {
            java.nio.file.Path f = archivoLeidas();
            java.nio.file.Files.createDirectories(f.getParent());
            java.nio.file.Files.write(f, leidas, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException | RuntimeException e) {
            // no es grave: el aviso queda leído solo durante esta sesión
        }
    }

    /** Un aviso cuenta como leído mientras su texto no cambie (si cambia el número de lotes, vuelve a salir). */
    private static String huella(AvisoItem a) {
        return a.clave + "#" + (a.detalle == null ? 0 : a.detalle.hashCode());
    }

    private boolean esLeida(AvisoItem a) {
        return leidas.contains(huella(a));
    }

    private void marcarLeida(AvisoItem a) {
        if (leidas.add(huella(a))) {
            guardarLeidas();
        }
    }

    public int contarSinLeer() {
        int c = 0;
        for (AvisoItem a : calcularNotificaciones()) {
            if (!esLeida(a)) c++;
        }
        return c;
    }

    /** Cuenta los avisos no leídos de una lista ya calculada (así la consulta puede hacerse en segundo plano). */
    public int contarSinLeer(List<AvisoItem> avisos) {
        int c = 0;
        for (AvisoItem a : avisos) {
            if (!esLeida(a)) c++;
        }
        return c;
    }

    public List<AvisoItem> calcularNotificaciones() {
        List<AvisoItem> lista = new ArrayList<>();

        try {
            // Químico o Administrador sin PIN: todavía no puede autorizar anulaciones
            if ((usuario instanceof Administrador || usuario instanceof Quimico) && !Contexto.sesion().tienePin()) {
                lista.add(new AvisoItem(
                        "pin-pendiente",
                        "Crea tu PIN de anulaciones",
                        "Aún no tienes PIN. Créalo en Cuenta > PIN de anulaciones para poder autorizar anulaciones.",
                        null
                ));
            }
            if (cfgStock) {
                // Solo el Administrador crea las solicitudes de reposición; el resto solo ve el aviso de stock
                if (usuario instanceof Administrador) {
                    try {
                        Integer idEmp = Contexto.sesion().getUsuarioActual().getId();
                        Contexto.reposicion().sincronizar(idEmp, false);
                    } catch (RuntimeException ignorado) {
                        // sin conexión: se muestran los avisos con la fecha de ahora
                    }
                }
                // fecha y hora en que se creó cada solicitud (el aviso nace cuando el producto llega al mínimo)
                Map<String, LocalDateTime> fechaSolicitud = new HashMap<>();
                LocalDateTime ultimaSolicitud = null;
                try {
                    for (var g : Contexto.reposicion().listarAbiertas()) {
                        fechaSolicitud.put(g.medicamento(), g.fecha());
                        if (ultimaSolicitud == null || g.fecha().isAfter(ultimaSolicitud)) {
                            ultimaSolicitud = g.fecha();
                        }
                    }
                } catch (RuntimeException ignorado) {
                    // se usan las fechas de ahora
                }
                List<LineaReposicion> bajos = reporteRepo.listarStockMinimo();
                for (LineaReposicion r : bajos) {
                    lista.add(new AvisoItem(
                            "stock-" + r.getMedicamento(),
                            "Stock mínimo",
                            r.getMedicamento() + ": quedan " + r.getStockActual() + " u. (mínimo " + r.getStockMinimo() + ").",
                            fechaSolicitud.get(r.getMedicamento())
                    ));
                }
                if (!bajos.isEmpty() && usuario instanceof Administrador) {
                    lista.add(new AvisoItem(
                            "sol-rep",
                            "Reposición sugerida",
                            bajos.size() + " medicamento(s) requieren orden de reposición según stock mínimo.",
                            ultimaSolicitud
                    ));
                }
            }

            if (cfgVence) {
                List<LineaVencimiento> lotes = reporteRepo.listarVencimientos(cfgPlazo);
                int prox = 0;
                int venc = 0;
                LocalDateTime fechaProx = null;
                LocalDateTime fechaVenc = null;
                LocalDateTime ahoraAviso = LocalDateTime.now();
                for (LineaVencimiento lv : lotes) {
                    if (lv.getDiasRestantes() < 0) {
                        venc++;
                        // el aviso de vencido nace el día que el lote venció
                        LocalDateTime f = lv.getFechaVencimiento().atStartOfDay();
                        if (fechaVenc == null || f.isAfter(fechaVenc)) fechaVenc = f;
                    } else {
                        prox++;
                        // el aviso de próximo a vencer nace cuando el lote entra al plazo configurado
                        LocalDateTime f = lv.getFechaVencimiento().minusDays(cfgPlazo).atStartOfDay();
                        if (f.isAfter(ahoraAviso)) f = ahoraAviso;
                        if (fechaProx == null || f.isAfter(fechaProx)) fechaProx = f;
                    }
                }
                if (prox > 0) {
                    lista.add(new AvisoItem(
                            "prox-" + cfgPlazo,
                            "Próximos a vencer",
                            prox + " lote(s) vencen dentro de " + cfgPlazo + " días.",
                            fechaProx
                    ));
                }
                if (venc > 0) {
                    lista.add(new AvisoItem(
                            "venc",
                            "Lotes vencidos",
                            venc + " lote(s) vencido(s) con stock esperan su baja (CU07).",
                            fechaVenc
                    ));
                }
            }

            if (cfgCtrl && !(usuario instanceof botica.model.persona.Tecnico)) {
                List<RecetaRetenida> recetas = recetaRepo.buscar(null, null, null);
                if (!recetas.isEmpty()) {
                    lista.add(new AvisoItem(
                            "ctrl",
                            "Ventas controladas",
                            "Hay " + recetas.size() + " receta(s) retenida(s) registradas para revisión.",
                            recetas.stream().map(r -> r.getFechaEmision()).filter(f -> f != null)
                                    .max(Comparator.naturalOrder()).map(f -> f.atStartOfDay()).orElse(null)
                    ));
                }
            }
            // Ventas de controlados derivadas: al Químico de turno le llegan las que debe atender;
            // a quien derivó, las que el Químico ya validó o rechazó
            try {
                if (usuario instanceof Quimico) {
                    for (var v : Contexto.derivacion().listarParaQuimico()) {
                        lista.add(new AvisoItem("deriv-" + v.idVenta(), "Venta derivada",
                                String.format("V-%06d", v.idVenta()) + " de " + v.derivadaPor() + ": " + v.resumen()
                                        + ". Paciente: " + v.cliente() + ".", v.fecha()));
                    }
                } else {
                    for (var v : Contexto.derivacion().listarMias()) {
                        if (v.autorizada()) {
                            lista.add(new AvisoItem("deriv-ok-" + v.idVenta(), "Receta validada",
                                    String.format("V-%06d", v.idVenta()) + " (" + v.resumen()
                                            + ") ya puede cobrarse en \"Derivadas al Químico\".", v.fecha()));
                        } else if (v.rechazada()) {
                            lista.add(new AvisoItem("deriv-no-" + v.idVenta(), "Venta derivada rechazada",
                                    String.format("V-%06d", v.idVenta()) + " (" + v.resumen()
                                            + "): el Químico rechazó la receta.", v.fecha()));
                        }
                    }
                }
            } catch (RuntimeException ignorado) {
                // sin las vistas de derivación todavía: no se muestran estos avisos
            }
            if (cfgRecep) {
                // el aviso nace cuando el Administrador registra el ingreso; lo ve todo el personal
                for (RecepcionResumen r : Contexto.recepcion().listarResumenesRecientes(PLAZO_DIAS_RECEPCION)) {
                    lista.add(new AvisoItem(
                            "recep-" + r.idRecepcion(),
                            "Mercadería recibida",
                            r.proveedor() + " · " + r.comprobante() + ": " + r.productos() + " producto(s), "
                                    + r.unidades() + " u. Registrado por " + r.empleado() + ".",
                            r.fecha()
                    ));
                }
            }
        } catch (AccesoDatosException ignored) {
        }
        // del aviso más reciente al más antiguo
        lista.sort(Comparator.comparing((AvisoItem a) -> a.fecha).reversed());
        return lista;
    }

    public void abrirNotificaciones() {
        VBox listaBox = new VBox(10);
        final int porPagina = 5;
        final int[] pag = {0};
        final boolean[] soloNuevas = {false};
        // se calcula una sola vez al abrir, así cambiar de página no vuelve a consultar MySQL
        final List<AvisoItem> todas = new ArrayList<>(calcularNotificaciones());
        Button fTodas = Ui.boton("Todas", "cor-op", "sel");
        Button fNuevas = Ui.boton("Sin leer", "cor-op");
        Runnable pintarLista = new Runnable() {
            @Override
            public void run() {
                listaBox.getChildren().clear();
                List<AvisoItem> avisos = new ArrayList<>();
                for (AvisoItem a : todas) {
                    if (!soloNuevas[0] || !esLeida(a)) {
                        avisos.add(a);
                    }
                }
                fTodas.setText("Todas (" + todas.size() + ")");
                fNuevas.setText("Sin leer (" + contarSinLeer(todas) + ")");
                fTodas.getStyleClass().remove("sel");
                fNuevas.getStyleClass().remove("sel");
                (soloNuevas[0] ? fNuevas : fTodas).getStyleClass().add("sel");
                if (avisos.isEmpty()) {
                    Label vacio = Ui.label(soloNuevas[0] ? "No tienes notificaciones sin leer."
                            : "No tienes notificaciones.", "rl-vacio");
                    vacio.setMaxWidth(Double.MAX_VALUE);
                    listaBox.getChildren().add(vacio);
                    return;
                }
                int paginas = Math.max(1, (int) Math.ceil(avisos.size() / (double) porPagina));
                pag[0] = Math.max(0, Math.min(pag[0], paginas - 1));
                int ini = pag[0] * porPagina;
                List<AvisoItem> paginaActual = avisos.subList(ini, Math.min(avisos.size(), ini + porPagina));
                for (AvisoItem n : paginaActual) {
                    boolean yaLeida = esLeida(n);
                    String detTxt = n.detalle == null ? "" : n.detalle;
                    String detLower = detTxt.toLowerCase();
                    boolean esAgotado = detLower.contains("quedan 0 u.");
                    boolean esStock = n.clave.startsWith("stock-") || n.clave.startsWith("sol-rep-")
                            || detLower.contains("stock mínimo") || detLower.contains("reposición");

                    boolean esDerivada = n.clave.startsWith("deriv-");
                    if (esDerivada) {
                        esStock = false;
                    }
                    // El stock y la reposición son solo del Administrador
                    boolean esAdmin = usuario instanceof Administrador;
                    boolean esQuimicoUsr = usuario instanceof Quimico;
                    boolean conEnlaceStock = esStock && esAdmin;
                    boolean esIngreso = n.clave.startsWith("recep-");
                    boolean puedeVerIngresos = esIngreso && usuario instanceof Administrador;

                    Label chip = Ui.label(esDerivada ? "Controlado" : esAgotado ? "Agotado"
                                    : (esStock ? "Stock bajo" : (esIngreso ? "Ingreso" : "Aviso")), "rl-badge");
                    if (esDerivada) {
                        chip.setStyle("-fx-background-color: #ede9fe; -fx-text-fill: #5b21b6;");
                    } else if (esAgotado) {
                        chip.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #b91c1c;");
                    } else if (esStock) {
                        chip.setStyle("-fx-background-color: #fef3c7; -fx-text-fill: #b45309;");
                    } else if (esIngreso) {
                        chip.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #166534;");
                    } else {
                        chip.setStyle("-fx-background-color: #e6f0ec; -fx-text-fill: #2f5241;");
                    }

                    HBox cabItem = new HBox(8, Ui.label(n.titulo, "b"), chip);
                    cabItem.setAlignment(Pos.CENTER_LEFT);
                    if (!yaLeida) {
                        cabItem.getChildren().add(Ui.label("Nueva", "rl-badge"));
                    }
                    cabItem.getChildren().addAll(Ui.espacio(), Ui.label(
                            n.fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy · hh:mm a", Locale.of("es", "PE"))), "rl-sub"));
                    Label det = Ui.envolver(Ui.label(detTxt, "rl-sub"));
                    VBox item = new VBox(4, cabItem, det);
                    item.getStyleClass().add("rl-item");
                    item.setCursor(Cursor.HAND);
                    if (!yaLeida) {
                        item.getStyleClass().add("sel");
                    }

                    if (esDerivada) {
                        Label irDer = Ui.label(esQuimicoUsr ? "Ir a Ventas Controladas →" : "Ir al catálogo →", "ver-todas");
                        irDer.setStyle("-fx-text-fill: #2f5241; -fx-font-weight: bold; -fx-font-size: 12px;");
                        item.getChildren().add(new HBox(Ui.espacio(), irDer));
                    }

                    if (conEnlaceStock) {
                        Label irRep = Ui.label("Ir a reposición →", "ver-todas");
                        irRep.setStyle("-fx-text-fill: #2f5241; -fx-font-weight: bold; -fx-font-size: 12px;");
                        item.getChildren().add(new HBox(Ui.espacio(), irRep));
                    }

                    if (puedeVerIngresos) {
                        Label irRecep = Ui.label("Ver recepción →", "ver-todas");
                        irRecep.setStyle("-fx-text-fill: #2f5241; -fx-font-weight: bold; -fx-font-size: 12px;");
                        item.getChildren().add(new HBox(Ui.espacio(), irRecep));
                    }

                    item.setOnMouseClicked(e -> {
                        marcarLeida(n);
                        if (alActualizarPerfil != null) alActualizarPerfil.run();
                        if (esDerivada) {
                            detenerReloj();
                            nav.cerrarModal();
                            nav.irVista(esQuimicoUsr ? "controladas" : "inicio");
                        } else if (conEnlaceStock) {
                            detenerReloj();
                            nav.cerrarModal();
                            nav.irVista("reposicion");
                        } else if (puedeVerIngresos) {
                            detenerReloj();
                            nav.cerrarModal();
                            nav.irVista("recepcion");
                        } else {
                            this.run();
                        }
                    });
                    listaBox.getChildren().add(item);
                }
                Button ant = Ui.boton("‹ Anterior", "rl-btn", "peq");
                ant.setDisable(pag[0] == 0);
                ant.setOnAction(e -> { pag[0]--; this.run(); });
                Button sig = Ui.boton("Siguiente ›", "rl-btn", "peq");
                sig.setDisable(pag[0] >= paginas - 1);
                sig.setOnAction(e -> { pag[0]++; this.run(); });
                Label estadoPag = Ui.label("Página " + (pag[0] + 1) + " de " + paginas, "rl-sub");
                HBox pie = new HBox(10, ant, estadoPag, sig);
                pie.setAlignment(Pos.CENTER);
                listaBox.getChildren().add(pie);
            }
        };
        fTodas.setOnAction(e -> { soloNuevas[0] = false; pag[0] = 0; pintarLista.run(); });
        fNuevas.setOnAction(e -> { soloNuevas[0] = true; pag[0] = 0; pintarLista.run(); });
        pintarLista.run();

        Button btnTodas = Ui.boton("Marcar todas como leídas", "rl-btn", "peq");
        btnTodas.setOnAction(e -> {
            for (AvisoItem n : todas) marcarLeida(n);
            if (alActualizarPerfil != null) alActualizarPerfil.run();
            pintarLista.run();
        });

        Button btnCfg = Ui.boton("Configurar avisos", "rl-btn", "peq");
        btnCfg.setOnAction(e -> abrirConfiguraciones());

        // los botones van arriba: ya no hay que bajar toda la lista para encontrarlos
        HBox filaAcciones = new HBox(8, fTodas, fNuevas, Ui.espacio(), btnTodas, btnCfg);
        filaAcciones.setAlignment(Pos.CENTER_LEFT);

        VBox cuerpo = new VBox(12, filaAcciones, listaBox);
        nav.mostrarModal(crearModal("Notificaciones", cuerpo, null, true));
    }

    public void abrirPerfil() {
        Persona p = usuario instanceof Persona per ? per : null;
        String nomIni = p != null ? nz(p.getNombre()) : "";
        String apeIni = p != null ? nz(p.getApellido()) : "";
        String corIni = p != null ? nz(p.getCorreo()) : "";
        String telIni = p != null ? nz(p.getTelefono()) : "";
        String usrTxt = obtenerUsuarioLogin();
        String dniTxt = obtenerDni();

        Label avatar = Ui.label(iniciales((nomIni + " " + apeIni).trim()), "avatar");
        avatar.setMinSize(64, 64);
        avatar.setMaxSize(64, 64);
        avatar.setAlignment(Pos.CENTER);

        Label lblNombreCompleto = Ui.label((nomIni + " " + apeIni).trim(), "b");
        Label lblSub = Ui.label(rolDescriptivo() + " · usuario " + usrTxt + " · DNI " + dniTxt, "rl-sub");
        VBox infoCab = new VBox(3, lblNombreCompleto, lblSub);
        infoCab.setAlignment(Pos.CENTER_LEFT);
        HBox cabPerfil = new HBox(16, avatar, infoCab);
        cabPerfil.setAlignment(Pos.CENTER_LEFT);

        boolean esAdminPerfil = usuario instanceof Administrador;
        boolean tienePin = usuario instanceof Administrador || usuario instanceof Quimico;
        TextField txtCor = new TextField(corIni);
        txtCor.setPromptText("nombre@boticaveranito.pe");
        TextField txtTel = new TextField(telIni);
        txtTel.setPromptText("9 dígitos");

        GridPane gridDatos = new GridPane();
        gridDatos.setHgap(14);
        gridDatos.setVgap(12);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            gridDatos.getColumnConstraints().add(cc);
        }
        gridDatos.add(campo("Nombre", datoFijo(nomIni)), 0, 0);
        gridDatos.add(campo("Apellido", datoFijo(apeIni)), 1, 0);
        gridDatos.add(campo("Correo", txtCor), 0, 1);
        gridDatos.add(campo("Teléfono", txtTel), 1, 1);

        Label msg = mensajeLabel();

        Button btnGuardar = Ui.boton("Guardar cambios", "rl-btn", "osc");
        btnGuardar.setOnAction(e -> {
            try {
                // el nombre y el apellido no se editan aquí: se envían tal como están
                Contexto.sesion().actualizarPerfil(nomIni, apeIni, txtCor.getText(), txtTel.getText());
                if (alActualizarPerfil != null) alActualizarPerfil.run();
                mostrarMensaje(msg, "Datos guardados correctamente en la base de datos.", false);
            } catch (AccesoDatosException ex) {
                mostrarMensaje(msg, "No se pudo guardar en MySQL. Verifica la conexión.", true);
            } catch (RuntimeException ex) {
                mostrarMensaje(msg, ex.getMessage(), true);
            }
        });

        PasswordField pwAct = new PasswordField();
        pwAct.setPromptText("Clave actual para habilitar");
        PasswordField pwNew = new PasswordField();
        PasswordField pwRep = new PasswordField();
        pwNew.setDisable(true);
        pwRep.setDisable(true);

        Button btnClave = Ui.boton("Actualizar contraseña", "rl-btn");
        btnClave.setDisable(true);

        pwAct.textProperty().addListener((obs, oldV, newV) -> {
            String real = "";
            if (usuario instanceof Quimico q) real = nz(q.getContrasena());
            else if (usuario instanceof Tecnico t) real = nz(t.getContrasena());
            else if (usuario instanceof Administrador prop) real = nz(prop.getContrasena());

            boolean coincide = !real.isEmpty() && real.equals(EmpleadoRepository.hashear(newV));
            pwNew.setDisable(!coincide);
            pwRep.setDisable(!coincide);
            btnClave.setDisable(!coincide);
            if (!coincide) {
                pwNew.clear();
                pwRep.clear();
            }
        });

        VBox gridClave = new VBox(12,
                campo("Contraseña actual", conOjo(pwAct)),
                campo("Nueva contraseña", conOjo(pwNew)),
                campo("Repetir nueva contraseña", conOjo(pwRep)));

        btnClave.setOnAction(e -> {
            try {
                Contexto.sesion().cambiarContrasena(pwAct.getText(), pwNew.getText(), pwRep.getText());
                pwAct.clear();
                pwNew.clear();
                pwRep.clear();
                mostrarMensaje(msg, "Contraseña actualizada correctamente.", false);
            } catch (AccesoDatosException ex) {
                mostrarMensaje(msg, "No se pudo actualizar la contraseña en MySQL.", true);
            } catch (RuntimeException ex) {
                mostrarMensaje(msg, ex.getMessage(), true);
            }
        });

        Label avisoNombre = Ui.envolver(Ui.label(esAdminPerfil
                ? "Para cambiar tu nombre o apellido, edítalo desde la lista de trabajadores."
                : "Tu nombre y apellido los cambia el Administrador. Si hay un error, avísale.", "cor-ayuda"));
        VBox panelDatos = new VBox(14, gridDatos, avisoNombre, new HBox(btnGuardar));

        Label ayudaClave = Ui.envolver(Ui.label(
                "Escribe primero tu contraseña actual. Así se habilitan los otros dos campos.", "cor-ayuda"));
        VBox panelClave = new VBox(14, ayudaClave, gridClave, new HBox(btnClave));

        // pestañas: así el Perfil se ve completo sin bajar con el scroll
        Button tabDatos = Ui.boton("Mis datos", "cor-op", "sel");
        Button tabClave = Ui.boton("Contraseña", "cor-op");
        Button tabPin = Ui.boton("PIN de anulaciones", "cor-op");
        Button[] tabs = tienePin ? new Button[]{tabDatos, tabClave, tabPin} : new Button[]{tabDatos, tabClave};
        Node[] paneles = tienePin ? new Node[]{panelDatos, panelClave, seccionPin(msg)}
                : new Node[]{panelDatos, panelClave};
        VBox contenido = new VBox(paneles[0]);
        HBox filaTabs = new HBox(8);
        for (int i = 0; i < tabs.length; i++) {
            final int k = i;
            tabs[i].setOnAction(e -> {
                for (Button t : tabs) {
                    t.getStyleClass().remove("sel");
                }
                tabs[k].getStyleClass().add("sel");
                contenido.getChildren().setAll(paneles[k]);
                msg.setVisible(false);
            });
            filaTabs.getChildren().add(tabs[i]);
        }

        VBox cuerpo = new VBox(14, cabPerfil, Ui.separador(), filaTabs, contenido, msg);
        nav.mostrarModal(crearModal("Perfil", cuerpo, null, true));
    }

    // RF32: el Administrador cambia el PIN con el que autoriza anulaciones
    private Node seccionPin(Label msg) {
        PasswordField pinClave = new PasswordField();
        pinClave.setPromptText("Tu contraseña");
        PasswordField pinNuevo = new PasswordField();
        PasswordField pinRep = new PasswordField();
        for (PasswordField f : new PasswordField[]{pinNuevo, pinRep}) {
            f.setPromptText("4 a 6 dígitos");
            f.setTextFormatter(new javafx.scene.control.TextFormatter<String>(
                    c -> c.getControlNewText().matches("\\d{0,6}") ? c : null));
        }
        GridPane grid = new GridPane();
        grid.setHgap(12);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            grid.getColumnConstraints().add(cc);
        }
        grid.add(campo("Contraseña actual", pinClave), 0, 0);
        grid.add(campo("Nuevo PIN", pinNuevo), 1, 0);
        grid.add(campo("Repetir PIN", pinRep), 2, 0);

        Button btnPin = Ui.boton("Actualizar PIN", "rl-btn");
        btnPin.setOnAction(e -> {
            try {
                Contexto.sesion().cambiarPin(pinClave.getText(), pinNuevo.getText(), pinRep.getText());
                pinClave.clear();
                pinNuevo.clear();
                pinRep.clear();
                mostrarMensaje(msg, "PIN actualizado correctamente.", false);
            } catch (AccesoDatosException ex) {
                mostrarMensaje(msg, "No se pudo actualizar el PIN en MySQL.", true);
            } catch (RuntimeException ex) {
                mostrarMensaje(msg, ex.getMessage(), true);
            }
        });
        Label ayudaPin = Ui.envolver(Ui.label(
                "Es el número que escribes para autorizar la anulación de una venta. No es la contraseña con la que entras al sistema.",
                "cor-ayuda"));
        return new VBox(14, ayudaPin, grid, new HBox(btnPin));
    }

    /** Dato que se muestra pero no se puede editar (nombre y apellido). */
    private Node datoFijo(String texto) {
        Label l = Ui.label(texto == null || texto.isBlank() ? "—" : texto, "b");
        l.setPadding(new javafx.geometry.Insets(6, 0, 6, 0));
        return l;
    }

    /** Campo de contraseña con un botón para ver u ocultar lo que se escribe. */
    private Node conOjo(PasswordField pf) {
        TextField visible = new TextField();
        visible.textProperty().bindBidirectional(pf.textProperty());
        visible.promptTextProperty().bind(pf.promptTextProperty());
        visible.disableProperty().bind(pf.disableProperty());
        visible.getStyleClass().add("cor-input");
        pf.getStyleClass().add("cor-input");
        visible.setVisible(false);
        visible.managedProperty().bind(visible.visibleProperty());
        pf.managedProperty().bind(pf.visibleProperty());
        Button ver = Ui.boton("Ver", "rl-btn", "peq");
        ver.setFocusTraversable(false);
        ver.disableProperty().bind(pf.disableProperty());
        ver.setOnAction(e -> {
            boolean mostrar = !visible.isVisible();
            visible.setVisible(mostrar);
            pf.setVisible(!mostrar);
            ver.setText(mostrar ? "Ocultar" : "Ver");
        });
        javafx.scene.layout.StackPane pila = new javafx.scene.layout.StackPane(pf, visible);
        HBox fila = new HBox(8, pila, ver);
        HBox.setHgrow(pila, javafx.scene.layout.Priority.ALWAYS);
        fila.setAlignment(Pos.CENTER_LEFT);
        return fila;
    }

    public void abrirAsistencia() {
        detenerReloj();

        Label lblFechaValor = Ui.label(LocalDate.now().format(FMT_FECHA), "b");
        Label lblHoraValor = Ui.label(formatearHoraActual(), "b");

        VBox cardReloj = new VBox(4,
                Ui.label("Fecha de hoy", "small"),
                lblFechaValor,
                spacer(6),
                Ui.label("Hora actual", "small"),
                lblHoraValor
        );
        estilizarTarjetaAsistencia(cardReloj);

        Label lblEntradaValor = Ui.label("—", "b");
        Label lblSalidaValor = Ui.label("—", "b");

        VBox cardMarcado = new VBox(4,
                Ui.label("Hora de entrada", "small"),
                lblEntradaValor,
                spacer(6),
                Ui.label("Hora de salida", "small"),
                lblSalidaValor
        );
        estilizarTarjetaAsistencia(cardMarcado);

        Button btnEntrada = Ui.boton("Firmar hora de entrada", "rl-btn");
        Button btnSalida = Ui.boton("Firmar hora de salida", "rl-btn");
        Label msg = mensajeLabel();

        int idEmp = obtenerIdEmpleado();

        Runnable refrescar = () -> {
            if (idEmp <= 0) {
                btnEntrada.setDisable(true);
                btnSalida.setDisable(true);
                return;
            }
            try {
                RegistroAsistencia hoy = asistenciaRepo.buscarHoy(idEmp);
                if (hoy == null) {
                    lblEntradaValor.setText("—");
                    lblSalidaValor.setText("—");
                    btnEntrada.setDisable(false);
                    btnSalida.setDisable(true);
                } else if (hoy.horaSalida == null) {
                    lblEntradaValor.setText(hoy.horaEntrada.format(FMT_HORA_REG).toLowerCase());
                    lblSalidaValor.setText("—");
                    btnEntrada.setDisable(true);
                    btnSalida.setDisable(false);
                } else {
                    lblEntradaValor.setText(hoy.horaEntrada.format(FMT_HORA_REG).toLowerCase());
                    lblSalidaValor.setText(hoy.horaSalida.format(FMT_HORA_REG).toLowerCase());
                    btnEntrada.setDisable(true);
                    btnSalida.setDisable(true);
                }
            } catch (AccesoDatosException ex) {
                mostrarMensaje(msg, "No se pudo consultar la tabla asistencia en MySQL.", true);
                btnEntrada.setDisable(true);
                btnSalida.setDisable(true);
            }
        };

        btnEntrada.setOnAction(e -> {
            try {
                asistenciaRepo.marcarEntrada(idEmp);
                refrescar.run();
                mostrarMensaje(msg, "Hora de entrada firmada correctamente.", false);
            } catch (AccesoDatosException ex) {
                mostrarMensaje(msg, ex.getMessage(), true);
            }
        });

        btnSalida.setOnAction(e -> {
            try {
                asistenciaRepo.marcarSalida(idEmp);
                refrescar.run();
                mostrarMensaje(msg, "Hora de salida firmada correctamente.", false);
            } catch (AccesoDatosException ex) {
                mostrarMensaje(msg, ex.getMessage(), true);
            }
        });

        relojAsistencia = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            lblFechaValor.setText(LocalDate.now().format(FMT_FECHA));
            lblHoraValor.setText(formatearHoraActual());
        }));
        relojAsistencia.setCycleCount(Animation.INDEFINITE);
        relojAsistencia.play();

        refrescar.run();

        HBox filaBotones = new HBox(10, btnEntrada, btnSalida);
        filaBotones.setAlignment(Pos.CENTER_LEFT);

        VBox cuerpo = new VBox(12, cardReloj, cardMarcado, filaBotones, msg);
        nav.mostrarModal(crearModal("Asistencia", cuerpo, null, false));
    }

    private void estilizarTarjetaAsistencia(VBox card) {
        card.setPadding(new Insets(14, 16, 14, 16));
        card.setStyle("-fx-background-color: #ffffff; -fx-border-color: #dfe4e2; -fx-border-radius: 10; -fx-background-radius: 10;");
    }

    private static Region spacer(double alto) {
        Region r = new Region();
        r.setMinHeight(alto);
        r.setPrefHeight(alto);
        return r;
    }

    private static String formatearHoraActual() {
        return LocalTime.now().format(FMT_HORA_RELOJ).toLowerCase();
    }

    private void detenerReloj() {
        if (relojAsistencia != null) {
            relojAsistencia.stop();
            relojAsistencia = null;
        }
    }

    public void abrirConfiguraciones() {
        VBox cuerpo = new VBox(12);
        cuerpo.getChildren().add(Ui.label("Avisos que quiero recibir", "cor-seccion"));

        CheckBox chkStock = new CheckBox("Stock mínimo y solicitudes de reposición");
        chkStock.setSelected(cfgStock);
        chkStock.getStyleClass().add("rl-check");
        cuerpo.getChildren().add(chkStock);

        CheckBox chkVence = new CheckBox("Medicamentos próximos a vencer y vencidos");
        chkVence.setSelected(cfgVence);
        chkVence.getStyleClass().add("rl-check");
        cuerpo.getChildren().add(chkVence);

        CheckBox chkCtrl = new CheckBox("Ventas controladas");
        chkCtrl.setSelected(cfgCtrl);
        chkCtrl.getStyleClass().add("rl-check");
        cuerpo.getChildren().add(chkCtrl);

        CheckBox chkRecep = new CheckBox("Mercadería recibida (ingresos de proveedores)");
        chkRecep.setSelected(cfgRecep);
        chkRecep.getStyleClass().add("rl-check");
        cuerpo.getChildren().add(chkRecep);

        TextField txtPlazo = new TextField(String.valueOf(cfgPlazo));
        cuerpo.getChildren().add(Ui.label("Reporte de próximos a vencer", "cor-seccion"));
        VBox cPlazo = campo("Plazo de anticipación (días)", txtPlazo);
        cPlazo.setMaxWidth(260);
        cuerpo.getChildren().add(cPlazo);

        cuerpo.getChildren().add(Ui.label("Personalización", "cor-seccion"));
        ToggleGroup grupoModo = new ToggleGroup();
        RadioButton rbNormal = new RadioButton("Ver en modo normal");
        rbNormal.setToggleGroup(grupoModo);
        rbNormal.setSelected(!cfgBajaSaturacion);
        rbNormal.getStyleClass().add("rl-check");

        RadioButton rbBaja = new RadioButton("Ver en modo baja saturación");
        rbBaja.setToggleGroup(grupoModo);
        rbBaja.setSelected(cfgBajaSaturacion);
        rbBaja.getStyleClass().add("rl-check");

        rbNormal.setOnAction(e -> aplicarModoSaturacion(false));
        rbBaja.setOnAction(e -> aplicarModoSaturacion(true));

        CheckBox chkSug = new CheckBox("Mostrar sugerencias de medicamentos mientras escribo en el buscador");
        chkSug.setSelected(cfgSugerencias);
        chkSug.getStyleClass().add("rl-check");
        chkSug.setOnAction(e -> cfgSugerencias = chkSug.isSelected());

        Label msg = mensajeLabel();

        Button btnGuardar = Ui.boton("Guardar configuración", "rl-btn", "osc");
        btnGuardar.setOnAction(e -> {
            cfgStock = chkStock.isSelected();
            cfgVence = chkVence.isSelected();
            try {
                int d = Integer.parseInt(txtPlazo.getText().trim());
                if (d < 1 || d > 365) {
                    mostrarMensaje(msg, "El plazo debe estar entre 1 y 365 días.", true);
                    return;
                }
                cfgPlazo = d;
            } catch (NumberFormatException ex) {
                mostrarMensaje(msg, "Ingresa un número válido de días (1 a 365).", true);
                return;
            }
            cfgCtrl = chkCtrl.isSelected();
            cfgRecep = chkRecep.isSelected();
            if (alActualizarPerfil != null) alActualizarPerfil.run();
            mostrarMensaje(msg, "Configuración guardada.", false);
        });

        cuerpo.getChildren().addAll(rbNormal, rbBaja, chkSug, new HBox(btnGuardar), msg);
        nav.mostrarModal(crearModal("Configuraciones", cuerpo, null, true));
    }

    private void aplicarModoSaturacion(boolean baja) {
        cfgBajaSaturacion = baja;
        if (raizApp != null) {
            raizApp.getStyleClass().remove("baja-sat");
            if (baja) raizApp.getStyleClass().add("baja-sat");
        }
    }

    private Node crearModal(String titulo, VBox cuerpo, Button extra, boolean conPie) {
        Button x = Ui.boton("✕", "x");
        x.setOnAction(e -> {
            detenerReloj();
            nav.cerrarModal();
        });
        HBox cab = new HBox(Ui.label(titulo, "cor-h2"), Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);
        cab.getStyleClass().add("cor-cab");

        cuerpo.getStyleClass().add("cor-cuerpo");

        VBox m;
        if (conPie) {
            ScrollPane sp = new ScrollPane(cuerpo);
            sp.setFitToWidth(true);
            sp.setPrefViewportHeight(440);
            sp.getStyleClass().add("sin-fondo");

            Button cerrar = Ui.boton("Cerrar", "cor-btn", "cor-sec");
            cerrar.setOnAction(e -> {
                detenerReloj();
                nav.cerrarModal();
            });
            HBox pie = extra != null ? new HBox(10, cerrar, extra) : new HBox(cerrar);
            pie.setAlignment(Pos.CENTER_RIGHT);
            pie.getStyleClass().add("cor-pie");
            m = new VBox(cab, sp, pie);
        } else {
            m = new VBox(cab, cuerpo);
        }

        m.getStyleClass().add("cor-modal");
        m.setPrefWidth(600);
        m.setMaxWidth(600);
        return m;
    }

    private VBox campo(String etiqueta, Node control) {
        if (control instanceof TextField t) t.getStyleClass().add("cor-input");
        if (control instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
        VBox v = new VBox(4, Ui.label(etiqueta, "small"), control);
        v.getStyleClass().add("cor-campo");
        return v;
    }

    private Label mensajeLabel() {
        Label l = Ui.label("", "rl-msg");
        l.setWrapText(true);
        l.managedProperty().bind(l.visibleProperty());
        l.setVisible(false);
        return l;
    }

    private void mostrarMensaje(Label l, String texto, boolean error) {
        l.setText(texto);
        l.getStyleClass().removeAll("nota-error", "rl-msg");
        l.getStyleClass().add(error ? "nota-error" : "rl-msg");
        l.setVisible(true);
    }

    private int obtenerIdEmpleado() {
        if (usuario instanceof Persona p) return p.getId();
        return 0;
    }

    private String rolDescriptivo() {
        if (usuario instanceof Quimico) return "Químico Farmacéutico";
        if (usuario instanceof Administrador) return "Administrador";
        return "Técnico de Farmacia";
    }

    private String obtenerUsuarioLogin() {
        if (usuario instanceof Quimico q) return nz(q.getUsuario());
        if (usuario instanceof Tecnico t) return nz(t.getUsuario());
        if (usuario instanceof Administrador p) return nz(p.getUsuario());
        return "—";
    }

    private String obtenerDni() {
        if (usuario instanceof Quimico q) return nz(q.getDni());
        if (usuario instanceof Tecnico t) return nz(t.getDni());
        if (usuario instanceof Administrador p) return nz(p.getDni());
        return "—";
    }

    private static String iniciales(String nombre) {
        StringBuilder sb = new StringBuilder();
        for (String p : nombre.trim().split("\\s+")) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.isEmpty() ? "NA" : sb.toString();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
