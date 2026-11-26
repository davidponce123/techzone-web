package com.example.demo.controladores;

import java.util.Locale;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.modelos.Rol;
import com.example.demo.modelos.Usuario;
import com.example.demo.repositorios.RolRepository;
import com.example.demo.repositorios.UsuarioRepository;
import com.example.demo.seguridad.TechZoneUserDetails;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.RequestAttribute;
import jakarta.servlet.http.HttpServletResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy loginSessionStrategy;

    public AuthController(UsuarioRepository usuarioRepository, RolRepository rolRepository,
            PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository, SessionAuthenticationStrategy loginSessionStrategy) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.loginSessionStrategy = loginSessionStrategy;
    }

    @PostMapping("/registro")
    public ResponseEntity<Map<String, Object>> registrar(@Valid @RequestBody RegistroRequest request) {
        String correo = request.getCorreo().trim().toLowerCase(Locale.ROOT);
        if (!request.getContrasena().equals(request.getConfirmarContrasena())) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "Las contraseñas no coinciden.", "errores", Map.of("confirmarContrasena", "Las contraseñas no coinciden.")));
        }
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            return respuesta(HttpStatus.CONFLICT, false,
                    "Ese correo ya está registrado. Inicia sesión o utiliza otro correo.");
        }

        Rol rolCliente = rolRepository.findByDescripcionRolIgnoreCase("CLIENTE")
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol CLIENTE. Ejecuta el SQL de la base de datos TechZone."));

        Usuario usuario = new Usuario();
        usuario.setRol(rolCliente);
        usuario.setNombres(limpiarTexto(request.getNombres()));
        usuario.setApellidoPaterno(limpiarTexto(request.getApellidoPaterno()));
        String materno = limpiarTexto(request.getApellidoMaterno());
        usuario.setApellidoMaterno(materno.isBlank() ? null : materno);
        usuario.setCorreo(correo);
        usuario.setContrasenaHash(passwordEncoder.encode(request.getContrasena()));
        usuario.setActivo(true);

        try {
            // saveAndFlush valida la restricción UNIQUE de correo en MySQL.
            usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            // La transacción que falla pertenece al repositorio y ya se revierte.
            return respuesta(HttpStatus.CONFLICT, false,
                    "Ese correo ya está registrado. Utiliza otro correo.");
        }

        return respuesta(HttpStatus.CREATED, true,
                "Cuenta creada correctamente. Ahora puedes iniciar sesión.");
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> iniciarSesion(@Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        String correo = request.getCorreo().trim().toLowerCase(Locale.ROOT);
        try {
            var auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(correo, request.getContrasena()));
            loginSessionStrategy.onAuthentication(auth, servletRequest, servletResponse);
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, servletRequest, servletResponse);
            var usuario = (TechZoneUserDetails) auth.getPrincipal();
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Inicio de sesión correcto.",
                    "usuario", usuario.datosPublicos()));
        } catch (AuthenticationException ex) {
            return respuesta(HttpStatus.UNAUTHORIZED, false,
                    "El correo o la contraseña son incorrectos, o la cuenta está desactivada.");
        }
    }

    @GetMapping("/sesion")
    public Map<String, Object> consultarSesion(@AuthenticationPrincipal TechZoneUserDetails usuario,
            @RequestAttribute("_csrf") CsrfToken csrf, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        // Spring Security expone un token enmascarado válido para la cabecera X-CSRF-TOKEN.
        if (usuario == null) return Map.of("autenticado", false, "csrfToken", csrf.getToken());
        return Map.of("autenticado", true, "usuario", usuario.datosPublicos(), "csrfToken", csrf.getToken());
    }

    // El cierre de sesión POST /api/auth/logout lo procesa el LogoutFilter de Spring Security.

    private String limpiarTexto(String valor) {
        return valor == null ? "" : valor.trim().replaceAll("\\s+", " ");
    }

    private ResponseEntity<Map<String, Object>> respuesta(HttpStatus status, boolean ok, String mensaje) {
        return ResponseEntity.status(status).body(Map.of("ok", ok, "mensaje", mensaje));
    }

    public static class RegistroRequest {
        @NotBlank(message = "Ingresa tus nombres.")
        @Size(min = 2, max = 60, message = "Los nombres deben tener entre 2 y 60 caracteres.")
        @Pattern(regexp = "[\\p{L}]+(?:[ '\\-][\\p{L}]+)*", message = "Los nombres solo deben contener letras, espacios, apóstrofos o guiones.")
        private String nombres;

        @NotBlank(message = "Ingresa tu primer apellido.")
        @Size(min = 2, max = 50, message = "El primer apellido debe tener entre 2 y 50 caracteres.")
        @Pattern(regexp = "[\\p{L}]+(?:[ '\\-][\\p{L}]+)*", message = "El primer apellido no tiene un formato válido.")
        private String apellidoPaterno;

        @Size(max = 50, message = "El segundo apellido admite hasta 50 caracteres.")
        @Pattern(regexp = "(?:[\\p{L}]+(?:[ '\\-][\\p{L}]+)*)?", message = "El segundo apellido no tiene un formato válido.")
        private String apellidoMaterno;

        @NotBlank(message = "Ingresa tu correo.")
        @Email(message = "Ingresa un correo electrónico válido.")
        @Size(max = 120, message = "El correo admite hasta 120 caracteres.")
        private String correo;

        @NotBlank(message = "Ingresa una contraseña.")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.")
        @Pattern(regexp = "(?=.*\\p{L})(?=.*\\d).{8,72}", message = "La contraseña debe incluir letras y números.")
        private String contrasena;

        @NotBlank(message = "Confirma tu contraseña.")
        @Size(max = 72, message = "La confirmación admite hasta 72 caracteres.")
        private String confirmarContrasena;
        @AssertTrue(message = "Debes aceptar los términos y condiciones.")
        private boolean aceptaTerminos;

        public String getConfirmarContrasena() { return confirmarContrasena; }
        public void setConfirmarContrasena(String valor) { confirmarContrasena = valor; }
        public boolean isAceptaTerminos() { return aceptaTerminos; }
        public void setAceptaTerminos(boolean valor) { aceptaTerminos = valor; }
        public String getNombres() { return nombres; }
        public void setNombres(String nombres) { this.nombres = nombres; }
        public String getApellidoPaterno() { return apellidoPaterno; }
        public void setApellidoPaterno(String apellidoPaterno) { this.apellidoPaterno = apellidoPaterno; }
        public String getApellidoMaterno() { return apellidoMaterno; }
        public void setApellidoMaterno(String apellidoMaterno) { this.apellidoMaterno = apellidoMaterno; }
        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getContrasena() { return contrasena; }
        public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    }

    public static class LoginRequest {
        @NotBlank(message = "Ingresa tu correo.")
        @Email(message = "Ingresa un correo electrónico válido.")
        @Size(max = 120, message = "El correo admite hasta 120 caracteres.")
        private String correo;

        @NotBlank(message = "Ingresa tu contraseña.")
        @Size(max = 72, message = "La contraseña admite hasta 72 caracteres.")
        private String contrasena;

        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getContrasena() { return contrasena; }
        public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    }
}
