package botica.model.contrato;

public interface IVendedor {
    int getId();
    String getCargo();
    boolean puedeVender(boolean esControlado);
}