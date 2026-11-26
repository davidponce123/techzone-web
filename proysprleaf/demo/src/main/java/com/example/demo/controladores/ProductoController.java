package com.example.demo.controladores;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;

import com.example.demo.modelos.Categoria;
import com.example.demo.modelos.Producto;
import com.example.demo.repositorios.CategoriaRepository;
import com.example.demo.servicios.ProductoService;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@PreAuthorize("hasAnyRole('VENDEDOR', 'ADMINISTRADOR')")
@RequestMapping("/vendedor/gestion_productos")
public class ProductoController {
    private final ProductoService productoService;
    private final CategoriaRepository categoriaRepository;

    public ProductoController(ProductoService productoService, CategoriaRepository categoriaRepository) {
        this.productoService = productoService;
        this.categoriaRepository = categoriaRepository;
    }

    // Solo permitir campos del formulario; nunca enlazar activo ni atributos internos.
    @InitBinder("producto")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields("idProducto", "nombreProducto", "precio", "stock", "categoria.idCategoria", "imagenUrl", "descripcion");
    }

    @ModelAttribute("producto")
    public Producto nuevoProducto() {
        Producto producto = new Producto();
        producto.setCategoria(new Categoria());
        return producto;
    }

    // LISTAR + FORMULARIO EN UNA SOLA PÁGINA
    @GetMapping
    public String listar(Model modelo) {

        Producto producto = new Producto();
        producto.setCategoria(new Categoria());

        modelo.addAttribute("producto", producto);
        modelo.addAttribute("productos",
                productoService.listarProductos());
        modelo.addAttribute("categorias",
                categoriaRepository.findAll());
        modelo.addAttribute("editando", false);

        return "vendedor/gestion_productos";
    }

    // GUARDAR O ACTUALIZAR
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("producto") Producto producto,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (producto.getCategoria() == null || producto.getCategoria().getIdCategoria() == null) {
            if (!result.hasFieldErrors("categoria")) result.rejectValue("categoria", "categoria.requerida", "Selecciona una categoría.");
        }
        if (result.hasErrors()) {
            return mostrarErrores(model, producto);
        }

        try {
            productoService.guardarProducto(producto);

        } catch (IllegalArgumentException e) {
            result.reject("error.producto", e.getMessage());
            return mostrarErrores(model, producto);
        }

        redirectAttributes.addFlashAttribute(
                "mensaje", "Producto guardado correctamente");

        return "redirect:/vendedor/gestion_productos";
    }

    // EDITAR
    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id,
            Model model, RedirectAttributes redirectAttributes) {

        Producto producto;
        try { producto = productoService.buscarPorId(id); }
        catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/vendedor/gestion_productos";
        }

        model.addAttribute("producto", producto);
        model.addAttribute("productos",
                productoService.listarProductos());
        model.addAttribute("categorias",
                categoriaRepository.findAll());
        model.addAttribute("editando", true);

        return "vendedor/gestion_productos";
    }

    // DESACTIVAR PRODUCTO
    @PostMapping("/desactivar/{id}")
    public String desactivar(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {

        try { productoService.desactivarProducto(id); }
        catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/vendedor/gestion_productos";
        }

        redirectAttributes.addFlashAttribute(
                "mensaje", "Producto desactivado correctamente");

        return "redirect:/vendedor/gestion_productos";
    }

    // REACTIVAR PRODUCTO
    @PostMapping("/activar/{id}")
    public String activar(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {

        try { productoService.activarProducto(id); }
        catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/vendedor/gestion_productos";
        }

        redirectAttributes.addFlashAttribute(
                "mensaje", "Producto activado correctamente");

        return "redirect:/vendedor/gestion_productos";
    }

    // ELIMINAR DEFINITIVAMENTE
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PostMapping("/eliminar/{id}")
    public String eliminar(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {

        try {

            productoService.eliminarDefinitivamente(id);

            redirectAttributes.addFlashAttribute(
                    "mensaje", "Producto eliminado definitivamente");

        } catch (org.springframework.dao.DataIntegrityViolationException | IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar este producto porque tiene registros relacionados. Puedes desactivarlo.");
        }

        return "redirect:/vendedor/gestion_productos";
    }

    // RECARGAR LA VISTA SI EXISTEN ERRORES
    private String mostrarErrores(Model model, Producto producto) {

        model.addAttribute("productos",
                productoService.listarProductos());
        model.addAttribute("categorias",
                categoriaRepository.findAll());
        model.addAttribute("editando",
                producto.getIdProducto() != null);

        return "vendedor/gestion_productos";
    }

}
