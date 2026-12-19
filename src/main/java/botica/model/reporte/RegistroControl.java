package botica.model.reporte;

import java.time.LocalDateTime;

public class RegistroControl {

    private int idVenta;
    private LocalDateTime fecha;
    private String estado;
    private String medicamento;
    private int cantidad;
    private String cliente;
    private String documentoCliente;
    private String medico;
    private String cmpMedico;
    private String vendedor;

    public RegistroControl(int idVenta, LocalDateTime fecha, String estado, String medicamento,
                           int cantidad, String cliente, String documentoCliente,
                           String medico, String cmpMedico, String vendedor) {
        this.idVenta = idVenta;
        this.fecha = fecha;
        this.estado = estado;
        this.medicamento = medicamento;
        this.cantidad = cantidad;
        this.cliente = cliente;
        this.documentoCliente = documentoCliente;
        this.medico = medico;
        this.cmpMedico = cmpMedico;
        this.vendedor = vendedor;
    }

    public int getIdVenta() { return idVenta; }
    public void setIdVenta(int idVenta) { this.idVenta = idVenta; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getMedicamento() { return medicamento; }
    public void setMedicamento(String medicamento) { this.medicamento = medicamento; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public String getCliente() { return cliente; }
    public void setCliente(String cliente) { this.cliente = cliente; }

    public String getDocumentoCliente() { return documentoCliente; }
    public void setDocumentoCliente(String documentoCliente) { this.documentoCliente = documentoCliente; }

    public String getMedico() { return medico; }
    public void setMedico(String medico) { this.medico = medico; }

    public String getCmpMedico() { return cmpMedico; }
    public void setCmpMedico(String cmpMedico) { this.cmpMedico = cmpMedico; }

    public String getVendedor() { return vendedor; }
    public void setVendedor(String vendedor) { this.vendedor = vendedor; }
}