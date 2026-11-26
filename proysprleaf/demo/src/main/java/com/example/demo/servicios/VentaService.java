package com.example.demo.servicios;

import com.example.demo.modelos.*;
import com.example.demo.seguridad.Roles;
import com.example.demo.repositorios.*;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VentaService {
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final BoletaRepository boletas;

    public record LineaCompra(
            @NotNull(message = "Selecciona un producto.") @Positive(message = "El producto debe ser válido.") Integer idProducto,
            @NotNull(message = "Ingresa la cantidad.") @Min(value = 1, message = "La cantidad mínima es 1.")
            @Max(value = 1000, message = "La cantidad máxima es 1000.") Integer cantidad) {}
    public record LineaVenta(Integer idProducto, String nombre, Integer cantidad,
                             BigDecimal precioUnitario, BigDecimal subtotal) {}
    public record VentaVista(Integer id, String cliente, String correoCliente, String fecha,
                            String estado, BigDecimal total, List<LineaVenta> productos) {}

    public VentaService(ProductoRepository productos, UsuarioRepository usuarios, BoletaRepository boletas) {
        this.productos = productos;
        this.usuarios = usuarios;
        this.boletas = boletas;
    }

    @Transactional
    public VentaVista comprar(Integer clienteId, List<LineaCompra> lineas) {
        if (clienteId == null) throw new SecurityException("Debes iniciar sesión.");
        Usuario comprador = usuarios.findById(clienteId)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()) && "CLIENTE".equals(Roles.normalizarRol(u)))
                .orElseThrow(() -> new SecurityException("La cuenta no está disponible."));
        if (lineas == null || lineas.isEmpty() || lineas.size() > 50) {
            throw new IllegalArgumentException("El carrito debe tener entre 1 y 50 líneas.");
        }
        SortedMap<Integer, Integer> cantidades = new TreeMap<>();
        for (LineaCompra linea : lineas) {
            if (linea == null || linea.idProducto() == null || linea.idProducto() <= 0 ||
                    linea.cantidad() == null || linea.cantidad() < 1 || linea.cantidad() > 1000) {
                throw new IllegalArgumentException("Producto o cantidad inválida.");
            }
            // Rechazar IDs duplicados en vez de confiar en totales del navegador.
            if (cantidades.putIfAbsent(linea.idProducto(), linea.cantidad()) != null) {
                throw new IllegalArgumentException("Hay un producto repetido en el carrito.");
            }
        }

        Boleta boleta = new Boleta();
        boleta.setUsuario(comprador);
        BigDecimal subtotal = BigDecimal.ZERO;
        // Orden constante de bloqueos: reduce interbloqueos entre pedidos simultáneos.
        for (var entrada : cantidades.entrySet()) {
            Producto producto = productos.bloquearPorId(entrada.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Un producto ya no existe."));
            if (!Boolean.TRUE.equals(producto.getActivo())) {
                throw new IllegalArgumentException("El producto " + producto.getNombreProducto() + " está desactivado.");
            }
            int cantidad = entrada.getValue();
            if (producto.getStock() == null || producto.getStock() < cantidad) {
                throw new IllegalArgumentException("Stock insuficiente para " + producto.getNombreProducto()
                        + ". Disponibles: " + producto.getStock());
            }
            BigDecimal precio = producto.getPrecio();
            if (precio == null || precio.signum() <= 0) {
                throw new IllegalArgumentException("El precio del producto no es válido.");
            }
            BigDecimal lineaTotal = precio.multiply(BigDecimal.valueOf(cantidad));
            subtotal = subtotal.add(lineaTotal);
            producto.setStock(producto.getStock() - cantidad);
            DetalleBoleta detalle = new DetalleBoleta();
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(lineaTotal);
            boleta.agregarDetalle(detalle);
        }
        // Regla existente del frontend: S/15 bajo S/300, gratis desde S/300.
        BigDecimal envio = subtotal.compareTo(new BigDecimal("300.00")) >= 0
                ? BigDecimal.ZERO : new BigDecimal("15.00");
        BigDecimal total = subtotal.add(envio);
        if (total.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("El total supera el importe máximo permitido. Divide el pedido.");
        }
        boleta.setPrecioTotal(total);
        boletas.saveAndFlush(boleta);
        return vista(boleta);
    }

    @Transactional(readOnly = true)
    public List<VentaVista> listar() {
        return boletas.findAll().stream()
                .sorted(Comparator.comparing(Boleta::getIdBoleta).reversed())
                .map(this::vista).toList();
    }

    @Transactional(readOnly = true)
    public List<VentaVista> listarCliente(Integer clienteId) {
        return boletas.findByUsuario_IdUsuarioOrderByIdBoletaDesc(clienteId).stream().map(this::vista).toList();
    }

    private VentaVista vista(Boleta boleta) {
        Usuario u = boleta.getUsuario();
        List<LineaVenta> lineas = boleta.getDetalles().stream().map(d ->
            new LineaVenta(d.getProducto().getIdProducto(), d.getProducto().getNombreProducto(),
                    d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal())).toList();
        return new VentaVista(boleta.getIdBoleta(), u.getNombres() + " " + u.getApellidoPaterno(),
                u.getCorreo(), boleta.getFechaEmision().toString(), boleta.getEstado(),
                boleta.getPrecioTotal(), lineas);
    }
}
