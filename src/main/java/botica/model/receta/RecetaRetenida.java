package botica.model.receta;

import java.time.LocalDate;

public class RecetaRetenida {

    private int idReceta;
    private LocalDate fechaEmision;
    private String medico;
    private String cmpMedico;
    private String cliente;
    private String documentoCliente;
    private String estado;

    public RecetaRetenida(int idReceta, LocalDate fechaEmision, String medico, String cmpMedico,
                          String cliente, String documentoCliente, String estado) {
        this.idReceta = idReceta;
        this.fechaEmision = fechaEmision;
        this.medico = medico;
        this.cmpMedico = cmpMedico;
        this.cliente = cliente;
        this.documentoCliente = documentoCliente;
        this.estado = estado;
    }

    public int getIdReceta() { return idReceta; }
    public void setIdReceta(int idReceta) { this.idReceta = idReceta; }

    public LocalDate getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDate fechaEmision) { this.fechaEmision = fechaEmision; }

    public String getMedico() { return medico; }
    public void setMedico(String medico) { this.medico = medico; }

    public String getCmpMedico() { return cmpMedico; }
    public void setCmpMedico(String cmpMedico) { this.cmpMedico = cmpMedico; }

    public String getCliente() { return cliente; }
    public void setCliente(String cliente) { this.cliente = cliente; }

    public String getDocumentoCliente() { return documentoCliente; }
    public void setDocumentoCliente(String documentoCliente) { this.documentoCliente = documentoCliente; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}