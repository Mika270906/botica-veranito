package botica.model.receta;

import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Receta {
    private int idReceta;
    private String nombreMedico;
    private String nroColegiaturaMedico;
    private LocalDate fechaEmision;
    private boolean firmaSello;
    private Cliente cliente;
    private Quimico quimico;          // el químico que validó la receta
    private List<DetalleReceta> detalles;

    public Receta(int idReceta, String nombreMedico, String nroColegiaturaMedico,
                  LocalDate fechaEmision, boolean firmaSello, Cliente cliente, Quimico quimico) {
        this.idReceta = idReceta;
        this.nombreMedico = nombreMedico;
        this.nroColegiaturaMedico = nroColegiaturaMedico;
        this.fechaEmision = fechaEmision;
        this.firmaSello = firmaSello;
        this.cliente = cliente;
        this.quimico = quimico;
        this.detalles = new ArrayList<>();
    }

    public int getIdReceta() { return idReceta; }
    public void setIdReceta(int idReceta) { this.idReceta = idReceta; }

    public String getNombreMedico() { return nombreMedico; }
    public void setNombreMedico(String nombreMedico) { this.nombreMedico = nombreMedico; }

    public String getNroColegiaturaMedico() { return nroColegiaturaMedico; }
    public void setNroColegiaturaMedico(String nroColegiaturaMedico) { this.nroColegiaturaMedico = nroColegiaturaMedico; }

    public LocalDate getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDate fechaEmision) { this.fechaEmision = fechaEmision; }

    public boolean isFirmaSello() { return firmaSello; }
    public void setFirmaSello(boolean firmaSello) { this.firmaSello = firmaSello; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Quimico getQuimico() { return quimico; }
    public void setQuimico(Quimico quimico) { this.quimico = quimico; }

    public List<DetalleReceta> getDetalles() { return detalles; }

    public void agregarDetalle(DetalleReceta detalle) {
        detalles.add(detalle);
    }
}