package botica.model.reporte;

import botica.model.persona.Cliente;

/** Fila de "Clientes y puntos": el cliente y su saldo de puntos (vista v_puntos_cliente). */
public class ClientePuntos {
    private final Cliente cliente;
    private final int puntos;

    public ClientePuntos(Cliente cliente, int puntos) {
        this.cliente = cliente;
        this.puntos = puntos;
    }

    public Cliente getCliente() { return cliente; }
    public int getPuntos() { return puntos; }
}
