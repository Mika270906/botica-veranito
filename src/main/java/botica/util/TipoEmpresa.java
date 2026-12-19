package botica.util;

import java.util.List;

/** Las 12 formas empresariales válidas en Perú para emisión de factura en botica. */
public enum TipoEmpresa {
    EIRL("E.I.R.L.", "Empresa Individual de Responsabilidad Limitada", "20"),
    SAC("S.A.C.", "Sociedad Anónima Cerrada", "20"),
    SACS("S.A.C.S.", "Sociedad por Acciones Cerrada Simplificada", "20"),
    SRL("S.R.L.", "Sociedad Comercial de Responsabilidad Limitada", "20"),
    SA("S.A.", "Sociedad Anónima (Ordinaria)", "20"),
    SAA("S.A.A.", "Sociedad Anónima Abierta", "20"),
    SC("S.C.", "Sociedad Colectiva", "20"),
    S_EN_C("S. en C.", "Sociedad en Comandita Simple", "20"),
    S_EN_C_POR_A("S. en C. por A.", "Sociedad en Comandita por Acciones", "20"),
    S_CIVIL("S. Civil", "Sociedad Civil Ordinaria", "20"),
    S_CIVIL_RL("S. Civil de R.L.", "Sociedad Civil de Responsabilidad Limitada", "20"),
    PERSONA_NATURAL("Persona Natural con Negocio", "Persona Natural con actividad empresarial", "10");

    private final String etiqueta;
    private final String nombreCompleto;
    private final String prefijoRuc;

    TipoEmpresa(String etiqueta, String nombreCompleto, String prefijoRuc) {
        this.etiqueta = etiqueta;
        this.nombreCompleto = nombreCompleto;
        this.prefijoRuc = prefijoRuc;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getPrefijoRuc() {
        return prefijoRuc;
    }

    public boolean esPersonaNatural() {
        return this == PERSONA_NATURAL;
    }

    /** Valida longitud, prefijo (10 o 20 según el tipo) y dígito verificador SUNAT. */
    public String validarRuc(String ruc) {
        if (ruc == null || !ruc.matches("\\d{11}")) {
            return "El RUC debe tener 11 dígitos.";
        }
        if (!ruc.startsWith(prefijoRuc)) {
            return esPersonaNatural()
                    ? "Para Persona Natural con Negocio el RUC debe empezar con 10."
                    : "Para " + etiqueta + " el RUC debe empezar con 20.";
        }
        if (!esDigitoVerificadorValido(ruc)) {
            return "El RUC ingresado no es válido (dígito verificador incorrecto).";
        }
        return null;
    }

    /** Algoritmo oficial SUNAT (módulo 11 con factores 5,4,3,2,7,6,5,4,3,2). */
    public static boolean esDigitoVerificadorValido(String ruc) {
        if (ruc == null || !ruc.matches("\\d{11}")) return false;
        int[] factores = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};
        int suma = 0;
        for (int i = 0; i < 10; i++) {
            suma += (ruc.charAt(i) - '0') * factores[i];
        }
        int resto = suma % 11;
        int verificador = 11 - resto;
        if (verificador == 10) verificador = 0;
        else if (verificador == 11) verificador = 1;
        return verificador == (ruc.charAt(10) - '0');
    }

    /** Agrega las siglas al final si es sociedad y el usuario aún no las escribió. */
    public String formatearRazonSocial(String base) {
        String limpio = base == null ? "" : base.trim().replaceAll("\\s+", " ");
        if (limpio.isEmpty() || esPersonaNatural()) {
            return limpio;
        }
        String normBase = limpio.toUpperCase().replace(".", "").replace(" ", "");
        String normSigla = etiqueta.toUpperCase().replace(".", "").replace(" ", "");
        if (normBase.endsWith(normSigla)) {
            return limpio;
        }
        return limpio + " " + etiqueta;
    }

    @Override
    public String toString() {
        return esPersonaNatural()
                ? "Persona Natural con Negocio (RUC 10)"
                : etiqueta + " — " + nombreCompleto + " (RUC 20)";
    }

    public static List<TipoEmpresa> todos() {
        return List.of(values());
    }
}