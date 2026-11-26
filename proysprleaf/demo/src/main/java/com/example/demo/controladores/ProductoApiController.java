package com.example.demo.controladores;

import com.example.demo.modelos.Producto;
import com.example.demo.repositorios.ProductoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/productos")
public class ProductoApiController {
    private final ProductoRepository productos;
    public ProductoApiController(ProductoRepository productos) { this.productos = productos; }

    public record ProductoVista(Integer idProducto, String nombre, String descripcion,
                               String imagen, BigDecimal precio, Integer stock, Boolean activo) {
        public static ProductoVista desde(Producto p) {
            return new ProductoVista(p.getIdProducto(), p.getNombreProducto(), p.getDescripcion(),
                p.getImagenUrl(), p.getPrecio(), p.getStock(), p.getActivo());
        }
    }

    @GetMapping
    public List<ProductoVista> listar() {
        return productos.findByActivoTrueOrderByIdProductoAsc().stream()
                .map(ProductoVista::desde).toList();
    }

    @GetMapping("/{id}")
    public ProductoVista detalle(@PathVariable Integer id) {
        return productos.findById(id).filter(p -> Boolean.TRUE.equals(p.getActivo())).map(ProductoVista::desde)
                .orElseThrow(() -> new IllegalArgumentException("El producto ya no existe."));
    }
}
