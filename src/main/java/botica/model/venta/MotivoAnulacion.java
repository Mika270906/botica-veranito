package botica.model.venta;

import botica.model.contrato.IDescribible;

public class MotivoAnulacion implements IDescribible {
    private int idMotivo;
    private String codigoSunat;
    private String descripcion;

    public MotivoAnulacion(int idMotivo, String codigoSunat, String descripcion) {
        this.idMotivo = idMotivo;
        this.codigoSunat = codigoSunat;
        this.descripcion = descripcion;
    }

    public int getIdMotivo() { return idMotivo; }
    public void setIdMotivo(int idMotivo) { this.idMotivo = idMotivo; }

    public String getCodigoSunat() { return codigoSunat; }
    public void setCodigoSunat(String codigoSunat) { this.codigoSunat = codigoSunat; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    @Override
    public String describir() {
        return codigoSunat + " - " + descripcion;
    }
}