package com.example.demo.seguridad;

import com.example.demo.repositorios.UsuarioRepository;
import com.example.demo.servicios.PasswordHashService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    public PasswordEncoder passwordEncoder() {
        // Nuevas cuentas: encoder oficial. Las cuentas PBKDF2$ anteriores siguen funcionando.
        var encoder = new DelegatingPasswordEncoder("pbkdf2", Map.of(
                "pbkdf2", Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8()));
        encoder.setDefaultPasswordEncoderForMatches(new PasswordHashService());
        return encoder;
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(TechZoneUserDetailsService users, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return provider;
    }
    @Bean
    public AuthenticationManager authenticationManager(DaoAuthenticationProvider provider) {
        return new ProviderManager(provider);
    }
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }
    @Bean
    public HttpSessionCsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }
    // El login JSON invoca explícitamente esta estrategia al autenticar.
    @Bean
    public SessionAuthenticationStrategy loginSessionStrategy(HttpSessionCsrfTokenRepository csrf) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(csrf)));
    }
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, UsuarioRepository usuarios,
            SecurityContextRepository context, HttpSessionCsrfTokenRepository csrf) throws Exception {
        http
            .securityContext(c -> c.securityContextRepository(context).requireExplicitSave(true))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .csrf(c -> c.csrfTokenRepository(csrf))
            .requestCache(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .addFilterAfter(new CuentaVigenteFilter(usuarios), SecurityContextHolderFilter.class)
            .authorizeHttpRequests(a -> a
                .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
                .requestMatchers(HttpMethod.GET, "/", "/index", "/productos", "/Cuenta", "/contacto", "/carrito",
                        "/api/productos", "/api/productos/*", "/api/auth/sesion", "/css/**", "/javascript/**",
                        "/imagenes/**", "/favicon.ico").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/registro", "/api/auth/login", "/api/contacto").permitAll()
                .requestMatchers("/pago", "/mis-compras", "/api/compras").hasRole("CLIENTE")
                .requestMatchers("/admin/**", "/vendedor/gestion_productos/eliminar/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/panel_roles", "/vendedor/**", "/api/ventas").hasAnyRole("VENDEDOR", "ADMINISTRADOR")
                .anyRequest().denyAll())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> {
                    if (esApi(req)) json(res, 401, "Inicia sesión para continuar.");
                    else res.sendRedirect(req.getContextPath() + "/Cuenta");
                })
                .accessDeniedHandler((req, res, ex) -> {
                    if (esApi(req)) json(res, 403, "Acceso denegado o token de seguridad inválido. Recarga la página.");
                    else res.sendError(403);
                }))
            .logout(l -> l.logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true).clearAuthentication(true).deleteCookies("JSESSIONID")
                .logoutSuccessHandler((req, res, auth) -> {
                    res.setStatus(200);
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"ok\":true,\"mensaje\":\"Sesión cerrada correctamente.\"}");
                }).permitAll());
        return http.build();
    }
    private static boolean esApi(HttpServletRequest req) {
        return req.getRequestURI().substring(req.getContextPath().length()).startsWith("/api/");
    }
    private static void json(HttpServletResponse res, int status, String mensaje) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"ok\":false,\"mensaje\":\"" + mensaje + "\"}");
    }
}
