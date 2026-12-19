package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.catalogo.Proveedor;
import botica.model.contrato.IVendedor;
import botica.model.persona.Administrador;
import botica.repository.ProveedorRepository;
import botica.util.Auditoria;
import botica.util.TipoEmpresa;
import java.util.List;

public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

    public ProveedorService(ProveedorRepository proveedorRepository) {
        this.proveedorRepository = proveedorRepository;
    }

    public List<Proveedor> listarActivos() {
        return proveedorRepository.listarActivos();
    }

    /** Valida los datos del proveedor (RUC con dígito verificador SUNAT) sin tocar la base de datos. */
    public static Proveedor validar(String razonSocial, String ruc, String telefono, String correo, String direccion) {
        if (razonSocial == null || razonSocial.isBlank() || razonSocial.trim().length() > 150) {
            throw new DatosInvalidosException("Ingresa la razón social");
        }
        String r = ruc == null ? "" : ruc.trim();
        if (!r.matches("(10|20)\\d{9}")) {
            throw new DatosInvalidosException("El RUC debe tener 11 dígitos y empezar con 10 o 20");
        }
        if (!TipoEmpresa.esDigitoVerificadorValido(r)) {
            throw new DatosInvalidosException("El RUC no es válido (dígito verificador incorrecto)");
        }
        String tel = telefono == null ? "" : telefono.trim();
        if (!tel.isEmpty() && !tel.matches("\\d{9}")) {
            throw new DatosInvalidosException("El teléfono debe tener 9 dígitos");
        }
        String cor = correo == null ? "" : correo.trim();
        if (!cor.isEmpty() && !cor.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new DatosInvalidosException("El correo no tiene un formato válido");
        }
        String dir = direccion == null ? "" : direccion.trim();
        return new Proveedor(0, razonSocial.trim(), r, tel.isEmpty() ? null : tel, cor.isEmpty() ? null : cor,
                dir.isEmpty() ? null : dir, true);
    }

    public Proveedor registrar(IVendedor responsable, String razonSocial, String ruc, String telefono, String correo,
                               String direccion) {
        if (!(responsable instanceof Administrador)) {
            throw new VendedorNoAutorizadoException("Solo el Administrador registra proveedores");
        }
        Proveedor p = validar(razonSocial, ruc, telefono, correo, direccion);
        int id = proveedorRepository.crear(p);
        Auditoria.registrar("empleado " + responsable.getId(), "PROVEEDOR NUEVO", p.razonSocial() + " " + p.ruc());
        return new Proveedor(id, p.razonSocial(), p.ruc(), p.telefono(), p.correo(), p.direccion(), true);
    }
}
