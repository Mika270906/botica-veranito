package botica.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Montos en soles guardados como céntimos (long).
 * Entra el decimal de la BD (BigDecimal) o de la vista (double), se opera con enteros
 * y se vuelve a decimal solo para mostrar o guardar.
 */
public record Dinero(long centimos) implements Comparable<Dinero> {

    public static final Dinero CERO = new Dinero(0);

    // ---------- Creación ----------

    public static Dinero de(BigDecimal monto) {
        if (monto == null) {
            return CERO;
        }
        return new Dinero(monto.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact());
    }

    public static Dinero de(double monto) {
        return de(BigDecimal.valueOf(monto));
    }

    public static Dinero deCentimos(long centimos) {
        return new Dinero(centimos);
    }

    // ---------- Operaciones ----------

    public Dinero sumar(Dinero otro) {
        return new Dinero(Math.addExact(centimos, otro.centimos));
    }

    public Dinero restar(Dinero otro) {
        return new Dinero(Math.subtractExact(centimos, otro.centimos));
    }

    public Dinero multiplicar(int cantidad) {
        return new Dinero(Math.multiplyExact(centimos, (long) cantidad));
    }

    /**
     * El precio ya incluye IGV: devuelve [base gravada, IGV].
     * base = total * 100 / (100 + tasa), redondeado al céntimo; IGV = total - base (así siempre cuadra).
     */
    public Dinero[] separarIgv() {
        if (centimos < 0) {
            throw new IllegalArgumentException("Monto negativo");
        }
        long divisor = 100L + Configuracion.IGV_PORCENTAJE;
        long base = (centimos * 100L * 2 + divisor) / (2 * divisor);
        return new Dinero[]{new Dinero(base), new Dinero(centimos - base)};
    }

    public Dinero gravada() {
        return separarIgv()[0];
    }

    public Dinero igv() {
        return separarIgv()[1];
    }

    // ---------- Salida ----------

    public BigDecimal aBigDecimal() {
        return BigDecimal.valueOf(centimos, 2);
    }

    public double aDouble() {
        return aBigDecimal().doubleValue();
    }

    public boolean esCero() {
        return centimos == 0;
    }

    @Override
    public int compareTo(Dinero o) {
        return Long.compare(centimos, o.centimos);
    }

    @Override
    public String toString() {
        return "S/ " + aBigDecimal().toPlainString();
    }
}
