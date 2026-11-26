package com.example.demo;

import org.springframework.security.access.prepost.PreAuthorize;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.demo.modelos.Categoria;
import com.example.demo.repositorios.CategoriaRepository;
import com.example.demo.servicios.ProductoService;

@Controller
public class proyecto {
    private final ProductoService productoService;
    private final CategoriaRepository categoriaRepository;

    public proyecto(
            ProductoService productoService,
            CategoriaRepository categoriaRepository) {

        this.productoService = productoService;
        this.categoriaRepository = categoriaRepository;
    }

    @GetMapping({"/", "/index"})
    public String principal(Model model) {
        // Un producto activo por categoría; máximo cuatro, con precio y stock reales.
        var destacados = new java.util.LinkedHashMap<Integer, com.example.demo.modelos.Producto>();
        productoService.listarProductosActivos().stream()
            .sorted(Comparator.comparing(com.example.demo.modelos.Producto::getIdProducto))
            .forEach(p -> destacados.putIfAbsent(p.getCategoria().getIdCategoria(), p));
        model.addAttribute("destacados", destacados.values().stream().limit(4).toList());
        return "index";
    }

    @GetMapping("/productos")
    public String prod(Model model) {

        List<String> nombres = List.of(
                "Smartphones", "Laptops", "Audio", "Gaming");

        List<Categoria> categorias = categoriaRepository.findAll()
                .stream()
                .filter(c -> nombres.contains(c.getNombreCategoria()))
                .sorted(Comparator.comparingInt(
                        c -> nombres.indexOf(c.getNombreCategoria())))
                .toList();

        model.addAttribute("categorias", categorias);

        model.addAttribute("productos",
                productoService.listarProductosActivos());

        model.addAttribute("productosPorCategoria",
                productoService.obtenerCatalogoPorCategoria());

        return "productos";
    }

    @GetMapping("/Cuenta")
    public String acount(@org.springframework.security.core.annotation.AuthenticationPrincipal
            com.example.demo.seguridad.TechZoneUserDetails usuario) {
        if (usuario != null) {
            return "CLIENTE".equals(usuario.getRol()) ? "redirect:/index" : "redirect:/panel_roles";
        }
        return "Cuenta";
    }

    @GetMapping("/contacto")
    public String contacto() {
        return "contacto";
    }

    @GetMapping("/carrito")
    public String carro() {
        return "carrito";
    }

    @PreAuthorize("hasRole('CLIENTE')")
    @GetMapping("/pago")
    public String pagar() {
        return "pago";
    }

    @PreAuthorize("hasAnyRole('VENDEDOR', 'ADMINISTRADOR')")
    @GetMapping("/panel_roles")
    public String roles() {
        return "panel_roles";
    }
}
