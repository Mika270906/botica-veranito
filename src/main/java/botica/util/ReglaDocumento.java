package botica.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Reglas de cada tipo de documento (largo y caracteres permitidos).
 * Los tipos salen de la tabla tipo_documento; aquí solo se define qué acepta cada uno.
 * Si hay que cambiar un largo, se cambia en un solo lugar: el método de().
 */
public final class ReglaDocumento {

    /** Solo letras (con tildes y ñ) separadas por un espacio. */
    public static final Pattern SOLO_LETRAS = Pattern.compile("^\\p{L}+( \\p{L}+)*$");

    private final String nombreCorto;
    private final int min;
    private final int max;
    private final boolean soloNumeros;
    private final String ejemplo;

    private ReglaDocumento(String nombreCorto, int min, int max, boolean soloNumeros, String ejemplo) {
        this.nombreCorto = nombreCorto;
        this.min = min;
        this.max = max;
        this.soloNumeros = soloNumeros;
        this.ejemplo = ejemplo;
    }

    /** Regla según el nombre del tipo guardado en la base de datos (no distingue mayúsculas ni tildes). */
    public static ReglaDocumento de(String nombreTipo) {
        String n = Normalizer.normalize(nombreTipo == null ? "" : nombreTipo, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").trim().toLowerCase(Locale.ROOT);
        return switch (n) {
            case "dni" -> new ReglaDocumento("DNI", 8, 8, true, "00000000");
            case "ruc" -> new ReglaDocumento("RUC", 11, 11, true, "00000000000");
            case "pasaporte" -> new ReglaDocumento("Pasaporte", 6, 12, false, "AB123456");
            case "carnet de extranjeria" -> new ReglaDocumento("Carnet de extranjería", 9, 12, false, "000000000");
            case "cpp" -> new ReglaDocumento("CPP", 9, 9, true, "000000000");
            default -> new ReglaDocumento(nombreTipo == null || nombreTipo.isBlank() ? "Documento" : nombreTipo.trim(),
                    1, 15, false, "");
        };
    }

    public String getNombreCorto() {
        return nombreCorto;
    }

    public int getMax() {
        return max;
    }

    public String getEjemplo() {
        return ejemplo;
    }

    /** Texto corto de la regla: "8 dígitos", "de 6 a 12 letras y números"... */
    public String descripcion() {
        String unidad = soloNumeros ? "dígitos" : "letras y números";
        return min == max ? min + " " + unidad : "de " + min + " a " + max + " " + unidad;
    }

    /** Etiqueta del campo: "DNI · 8 dígitos". */
    public String etiqueta() {
        return nombreCorto + " · " + descripcion();
    }

    /** Quita lo que el tipo no permite, pone en mayúsculas y corta al largo máximo (sirve al escribir y al pegar). */
    public String filtrar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : texto.toCharArray()) {
            boolean ok = soloNumeros ? (c >= '0' && c <= '9')
                    : ((c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z'));
            if (ok && sb.length() < max) {
                sb.append(Character.toUpperCase(c));
            }
        }
        return sb.toString();
    }

    /** Número tal como se guarda (sin espacios y en mayúsculas). */
    public String normalizar(String nro) {
        return nro == null ? "" : nro.trim().toUpperCase(Locale.ROOT);
    }

    public boolean esValido(String nro) {
        String t = normalizar(nro);
        return t.length() >= min && t.length() <= max && t.equals(filtrar(t));
    }

    public String mensajeFormato() {
        String restriccion = soloNumeros ? "solo números" : "solo letras y números";
        String largo = min == max ? min + (soloNumeros ? " dígitos" : " caracteres")
                : "de " + min + " a " + max + " caracteres";
        return "El " + nombreCorto + " debe tener " + largo + " (" + restriccion + ").";
    }
}
