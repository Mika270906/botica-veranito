package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.catalogo.ProductoRecepcion;
import botica.model.catalogo.Proveedor;
import botica.model.contrato.IVendedor;
import botica.model.persona.Administrador;
import botica.model.reporte.ItemRecepcion;
import botica.model.reporte.RecepcionRegistrada;
import botica.model.reporte.RecepcionResumen;
import botica.repository.RecepcionRepository;
import botica.util.Auditoria;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** RF20: el Administrador recibe la mercadería del proveedor. También carga precios desde Excel (CSV). */
public class RecepcionService {

    public static final List<String> TIPOS_COMPROBANTE = List.of("Factura", "Boleta", "Guía de remisión");

    private final RecepcionRepository recepcionRepository;

    public RecepcionService(RecepcionRepository recepcionRepository) {
        this.recepcionRepository = recepcionRepository;
    }

    public List<ProductoRecepcion> buscarProductos(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new DatosInvalidosException("Escribe el código, el nombre comercial o el genérico");
        }
        return recepcionRepository.buscarProductos(texto);
    }

    /** Valida un producto antes de agregarlo al ingreso. */
    public static ItemRecepcion validarItem(ProductoRecepcion producto, String lote, LocalDate vence, int cantidad,
                                           double costo, double venta, String registroSanitario, LocalDate hoy) {
        if (producto == null) {
            throw new DatosInvalidosException("Busca y elige el producto");
        }
        if (lote == null || lote.isBlank() || lote.trim().length() > 30) {
            throw new DatosInvalidosException("Ingresa el número de lote (máximo 30 caracteres)");
        }
        if (vence == null || !vence.isAfter(hoy)) {
            throw new DatosInvalidosException("La fecha de vencimiento debe ser posterior a hoy");
        }
        if (cantidad <= 0) {
            throw new DatosInvalidosException("La cantidad debe ser mayor a cero");
        }
        if (costo < 0 || venta <= 0) {
            throw new DatosInvalidosException("Revisa el precio de costo y el precio de venta");
        }
        if (venta < costo) {
            throw new DatosInvalidosException("El precio de venta no puede ser menor que el costo");
        }
        return new ItemRecepcion(producto, lote.trim(), vence, cantidad, costo, venta,
                registroSanitario == null ? null : registroSanitario.trim());
    }

    public int registrar(IVendedor responsable, Proveedor proveedor, String tipoComprobante, String nroComprobante,
                         List<ItemRecepcion> items) {
        exigirAdministrador(responsable);
        if (proveedor == null || proveedor.idProveedor() <= 0) {
            throw new DatosInvalidosException("Elige el proveedor");
        }
        if (!TIPOS_COMPROBANTE.contains(tipoComprobante)) {
            throw new DatosInvalidosException("Elige el tipo de comprobante");
        }
        if (nroComprobante == null || nroComprobante.isBlank()) {
            throw new DatosInvalidosException("Ingresa el número del comprobante (ej. F001-000123)");
        }
        if (items == null || items.isEmpty()) {
            throw new DatosInvalidosException("Agrega al menos un producto al ingreso");
        }
        int id = recepcionRepository.registrar(proveedor.idProveedor(), tipoComprobante,
                nroComprobante.trim().toUpperCase(), items, responsable.getId());
        Auditoria.registrar("empleado " + responsable.getId(), "RECEPCION",
                proveedor.razonSocial() + " " + tipoComprobante + " " + nroComprobante.trim() + ", " + items.size() + " productos");
        return id;
    }

    public List<RecepcionRegistrada> listarRecientes() {
        return recepcionRepository.listarRecientes(40);
    }

    /** Ingresos de los últimos días para avisar a todo el personal (máximo 10, los más recientes). */
    public List<RecepcionResumen> listarResumenesRecientes(int dias) {
        return recepcionRepository.listarResumenes(dias, 10);
    }

    /** Resultado de leer el CSV de precios. */
    public record LecturaPrecios(Map<String, BigDecimal> precios, List<String> errores) {
    }

    /**
     * Lee líneas "codigo;precio" (también acepta coma como separador y una fila de encabezado).
     * Las líneas con error no se cargan y se informan.
     */
    public static LecturaPrecios leerPrecios(List<String> lineas) {
        Map<String, BigDecimal> precios = new LinkedHashMap<>();
        List<String> errores = new ArrayList<>();
        int n = 0;
        for (String linea : lineas) {
            n++;
            String l = linea.replace("﻿", "").trim();
            if (l.isEmpty()) {
                continue;
            }
            String[] partes = l.split("[;,\\t]");
            if (partes.length < 2) {
                errores.add("Línea " + n + ": falta el precio");
                continue;
            }
            String codigo = partes[0].trim().replace("\"", "");
            String texto = partes[partes.length - 1].trim().replace("\"", "").replace("S/", "").trim();
            if (n == 1 && !codigo.matches(".*\\d.*")) {
                continue;   // encabezado (ej. "Codigo;Precio")
            }
            if (!codigo.matches("[0-9A-Za-z-]{1,13}")) {
                errores.add("Línea " + n + ": código no válido (" + codigo + ")");
                continue;
            }
            try {
                BigDecimal precio = new BigDecimal(texto).setScale(2, RoundingMode.HALF_UP);
                if (precio.signum() <= 0) {
                    errores.add("Línea " + n + ": el precio debe ser mayor a cero");
                    continue;
                }
                precios.put(codigo, precio);
            } catch (NumberFormatException e) {
                errores.add("Línea " + n + ": precio no válido (" + texto + ")");
            }
        }
        return new LecturaPrecios(precios, errores);
    }

    public int actualizarPrecios(IVendedor responsable, Map<String, BigDecimal> precios) {
        exigirAdministrador(responsable);
        if (precios.isEmpty()) {
            throw new DatosInvalidosException("El archivo no tiene precios válidos");
        }
        int n = recepcionRepository.actualizarPrecios(precios);
        Auditoria.registrar("empleado " + responsable.getId(), "CARGA DE PRECIOS", n + " productos actualizados");
        return n;
    }

    private static void exigirAdministrador(IVendedor responsable) {
        if (!(responsable instanceof Administrador)) {
            throw new VendedorNoAutorizadoException("Solo el Administrador puede hacer esta operación");
        }
    }
}
