package com.example.demo.seguridad;

import com.example.demo.proyecto;
import com.example.demo.controladores.ProductoController;
import com.example.demo.controladores.PortalController;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Thymeleaf recibe solo datos públicos del principal; el menú no autoriza por sí mismo. */
@ControllerAdvice(assignableTypes = {proyecto.class, ProductoController.class, PortalController.class})
public class VistaUsuarioAdvice {
    public record VistaUsuario(Integer id, String nombre, String rol) {}
    @ModelAttribute
    public void usuario(Model model) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        VistaUsuario vista = auth != null && auth.getPrincipal() instanceof TechZoneUserDetails u
                ? new VistaUsuario(u.getId(), u.getNombre(), u.getRol())
                : new VistaUsuario(null, null, null);
        // Un objeto no simple evita que los atributos se conviertan en parámetros del redirect.
        model.addAttribute("usuarioVista", vista);
    }
}
