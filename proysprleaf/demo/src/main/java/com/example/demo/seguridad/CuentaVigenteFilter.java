package com.example.demo.seguridad;

import com.example.demo.repositorios.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

/** Revoca la sesión si la cuenta se desactiva o cambia de rol en MySQL. */
public class CuentaVigenteFilter extends OncePerRequestFilter {
    private final UsuarioRepository usuarios;
    public CuentaVigenteFilter(UsuarioRepository usuarios) { this.usuarios = usuarios; }
    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String path = req.getServletPath();
        return path.startsWith("/css/") || path.startsWith("/javascript/") || path.startsWith("/imagenes/") || path.equals("/favicon.ico");
    }
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof TechZoneUserDetails principal) {
            boolean vigente = usuarios.findById(principal.getId()).filter(u ->
                    Boolean.TRUE.equals(u.getActivo()) && Objects.equals(u.getCorreo(), principal.getUsername())
                    && principal.getRol().equals(Roles.normalizarRol(u))).isPresent();
            if (!vigente) new SecurityContextLogoutHandler().logout(req, res, auth);
        }
        chain.doFilter(req, res);
    }
}
