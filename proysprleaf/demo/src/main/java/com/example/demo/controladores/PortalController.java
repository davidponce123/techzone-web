package com.example.demo.controladores;

import org.springframework.security.access.prepost.PreAuthorize;
import com.example.demo.repositorios.ConsultaRepository;
import com.example.demo.servicios.VentaService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.example.demo.seguridad.TechZoneUserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PortalController {
    private final VentaService ventas;
    private final ConsultaRepository consultas;
    public PortalController(VentaService ventas, ConsultaRepository consultas) {
        this.ventas = ventas; this.consultas = consultas;
    }
    @PreAuthorize("hasRole('CLIENTE')")
    @GetMapping("/mis-compras")
    public String misCompras(@AuthenticationPrincipal TechZoneUserDetails usuario, Model model) {
        model.addAttribute("compras", ventas.listarCliente(usuario.getId()));
        return "mis_compras";
    }
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @GetMapping("/admin/consultas")
    public String consultas(Model model) {
        model.addAttribute("consultas", consultas.findAllByOrderByIdConsultaDesc());
        return "admin/consultas";
    }
}
