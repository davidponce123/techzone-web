package com.example.demo.controladores;

import com.example.demo.servicios.VentaService;
import com.example.demo.servicios.VentaService.LineaCompra;
import com.example.demo.repositorios.UsuarioRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.example.demo.seguridad.TechZoneUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import com.example.demo.seguridad.Roles;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Email;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CompraController {
    private final VentaService ventas;
    private final UsuarioRepository usuarios;

    public CompraController(VentaService ventas, UsuarioRepository usuarios) {
        this.ventas = ventas;
        this.usuarios = usuarios;
    }

    public record CompraRequest(
            @NotEmpty(message = "Agrega al menos un producto.")
            @Size(max = 50, message = "Máximo 50 productos por pedido.")
            List<@NotNull(message = "La línea no puede estar vacía.") @Valid LineaCompra> productos) {}
    public record VentaPresencialRequest(
            @NotBlank(message = "Ingresa el correo del cliente.")
            @Email(message = "El correo del cliente no es válido.")
            @Size(max = 120, message = "El correo admite hasta 120 caracteres.") String correoCliente,
            @NotEmpty(message = "Agrega al menos un producto.")
            @Size(max = 50, message = "Máximo 50 productos por venta.")
            List<@NotNull(message = "La línea no puede estar vacía.") @Valid LineaCompra> productos) {}

    @PreAuthorize("hasRole('CLIENTE')")
    @PostMapping("/compras")
    public ResponseEntity<?> comprar(@Valid @RequestBody CompraRequest request, @AuthenticationPrincipal TechZoneUserDetails usuario) {
        Integer id = usuario.getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(ventas.comprar(id, request.productos()));
    }

    @PreAuthorize("hasRole('CLIENTE')")
    @GetMapping("/compras")
    public List<VentaService.VentaVista> misCompras(@AuthenticationPrincipal TechZoneUserDetails usuario) {
        return ventas.listarCliente(usuario.getId());
    }

    @PreAuthorize("hasAnyRole('VENDEDOR', 'ADMINISTRADOR')")
    @GetMapping("/ventas")
    public List<VentaService.VentaVista> listarVentas() {
        return ventas.listar();
    }

    // Venta asistida, únicamente a clientes registrados, para mantener FK usuario en la boleta.
    @PreAuthorize("hasAnyRole('VENDEDOR', 'ADMINISTRADOR')")
    @PostMapping("/ventas")
    public ResponseEntity<?> ventaAsistida(@Valid @RequestBody VentaPresencialRequest request) {
        String correo = request.correoCliente().trim().toLowerCase(Locale.ROOT);
        Integer id = usuarios.findByCorreoIgnoreCase(correo)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()) && "CLIENTE".equals(Roles.normalizarRol(u)))
                .orElseThrow(() -> new IllegalArgumentException("El correo debe pertenecer a un cliente registrado y activo."))
                .getIdUsuario();
        return ResponseEntity.status(HttpStatus.CREATED).body(ventas.comprar(id, request.productos()));
    }
}
