package botica.model.reporte;

import java.time.LocalDateTime;
import java.util.List;

public class ReporteCierre {

    private LocalDateTime fecha;
    private List<LineaVencimiento> vencidos;
    private List<LineaVencimiento> porVencer;
    private List<LineaReposicion> aReponer;

    public ReporteCierre(List<LineaVencimiento> vencidos, List<LineaVencimiento> porVencer,
                         List<LineaReposicion> aReponer) {
        this.fecha = LocalDateTime.now();
        this.vencidos = vencidos;
        this.porVencer = porVencer;
        this.aReponer = aReponer;
    }

    public boolean estaVacio() {
        return vencidos.isEmpty() && porVencer.isEmpty() && aReponer.isEmpty();
    }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public List<LineaVencimiento> getVencidos() { return vencidos; }
    public void setVencidos(List<LineaVencimiento> vencidos) { this.vencidos = vencidos; }

    public List<LineaVencimiento> getPorVencer() { return porVencer; }
    public void setPorVencer(List<LineaVencimiento> porVencer) { this.porVencer = porVencer; }

    public List<LineaReposicion> getAReponer() { return aReponer; }
    public void setAReponer(List<LineaReposicion> aReponer) { this.aReponer = aReponer; }
}