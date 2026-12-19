package botica.model.catalogo;

import botica.model.contrato.IDescribible;

public class TipoContrato implements IDescribible {
    private int idTipoContrato;
    private String modalidad;
    private String tiempo;
    private String plazo;

    public TipoContrato(int idTipoContrato, String modalidad, String tiempo, String plazo) {
        this.idTipoContrato = idTipoContrato;
        this.modalidad = modalidad;
        this.tiempo = tiempo;
        this.plazo = plazo;
    }

    public int getIdTipoContrato() { return idTipoContrato; }
    public void setIdTipoContrato(int idTipoContrato) { this.idTipoContrato = idTipoContrato; }

    public String getModalidad() { return modalidad; }
    public void setModalidad(String modalidad) { this.modalidad = modalidad; }

    public String getTiempo() { return tiempo; }
    public void setTiempo(String tiempo) { this.tiempo = tiempo; }

    public String getPlazo() { return plazo; }
    public void setPlazo(String plazo) { this.plazo = plazo; }

    @Override
    public String describir() {
        return modalidad + " / " + tiempo + " / " + plazo;
    }
}