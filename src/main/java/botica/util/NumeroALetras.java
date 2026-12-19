package botica.util;

public class NumeroALetras {

    private static final String[] UNIDADES = {"", "UN", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE",
        "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISEIS", "DIECISIETE", "DIECIOCHO", "DIECINUEVE",
        "VEINTE", "VEINTIUN", "VEINTIDOS", "VEINTITRES", "VEINTICUATRO", "VEINTICINCO", "VEINTISEIS", "VEINTISIETE",
        "VEINTIOCHO", "VEINTINUEVE"};
    private static final String[] DECENAS = {"", "", "", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA",
        "OCHENTA", "NOVENTA"};
    private static final String[] CENTENAS = {"", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS", "QUINIENTOS",
        "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"};

    private NumeroALetras() {
    }

    // Ejemplo: 120.5 -> "SON: CIENTO VEINTE CON 50/100 SOLES"
    public static String convertir(double monto) {
        long centimosTotales = Math.round(monto * 100);
        long entero = centimosTotales / 100;
        long centimos = centimosTotales % 100;
        String letras = entero == 0 ? "CERO" : enLetras(entero);
        if (letras.endsWith("UN")) {
            letras = letras + "O";
        }
        return String.format("SON: %s CON %02d/100 SOLES", letras, centimos);
    }

    private static String enLetras(long n) {
        if (n >= 1000000) {
            long millones = n / 1000000;
            long resto = n % 1000000;
            String texto = millones == 1 ? "UN MILLON" : enLetras(millones) + " MILLONES";
            return resto == 0 ? texto : texto + " " + enLetras(resto);
        }
        if (n >= 1000) {
            long miles = n / 1000;
            long resto = n % 1000;
            String texto = miles == 1 ? "MIL" : enLetras(miles) + " MIL";
            return resto == 0 ? texto : texto + " " + enLetras(resto);
        }
        if (n == 100) {
            return "CIEN";
        }
        if (n > 100) {
            long resto = n % 100;
            String texto = CENTENAS[(int) (n / 100)];
            return resto == 0 ? texto : texto + " " + enLetras(resto);
        }
        if (n < 30) {
            return UNIDADES[(int) n];
        }
        long unidad = n % 10;
        String texto = DECENAS[(int) (n / 10)];
        return unidad == 0 ? texto : texto + " Y " + UNIDADES[(int) unidad];
    }
}