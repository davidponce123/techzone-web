package com.example.demo.controladores;

import com.example.demo.modelos.Rol;
import com.example.demo.modelos.Usuario;
import com.example.demo.repositorios.*;
import com.example.demo.seguridad.SecurityConfig;
import com.example.demo.seguridad.TechZoneUserDetailsService;
import com.example.demo.servicios.*;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Ejecuta la cadena real de Spring Security, no interceptores simulados. */
@SpringJUnitWebConfig(PermisosMvcTest.Config.class)
class PermisosMvcTest {
    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, TechZoneUserDetailsService.class, AuthController.class,
        CompraController.class, ProductoController.class, PortalController.class,
        ValidacionApiHandler.class, ApiErrorHandler.class})
    static class Config {
        @Bean UsuarioRepository usuarios() { return mock(UsuarioRepository.class); }
        @Bean RolRepository roles() { return mock(RolRepository.class); }
        @Bean VentaService ventas() { return mock(VentaService.class); }
        @Bean ProductoService productos() { return mock(ProductoService.class); }
        @Bean CategoriaRepository categorias() { return mock(CategoriaRepository.class); }
        @Bean ConsultaRepository consultas() { return mock(ConsultaRepository.class); }
        @Bean InternalResourceViewResolver vistas() { return new InternalResourceViewResolver("/views/", ".html"); }
    }
    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired VentaService ventas;
    @Autowired ProductoService productos;
    @Autowired ConsultaRepository consultas;
    @Autowired PasswordEncoder encoder;
    private MockMvc mvc;
    private Usuario cuenta;
    private static final String CORREO = "ana@example.com";
    private static final String CLAVE = "Clave1234";
    private record Sesion(MockHttpSession session, String token) {}

    @BeforeEach void preparar() {
        reset(usuarios, roles, ventas, productos, consultas);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        cuenta = new Usuario(); cuenta.setIdUsuario(12); cuenta.setNombres("Ana");
        cuenta.setApellidoPaterno("García"); cuenta.setCorreo(CORREO);
        cuenta.setContrasenaHash(encoder.encode(CLAVE)); cuenta.setRol(new Rol("CLIENTE"));
        when(usuarios.findByCorreoIgnoreCase(CORREO)).thenReturn(Optional.of(cuenta));
        when(usuarios.findById(12)).thenReturn(Optional.of(cuenta));
        when(ventas.listarCliente(12)).thenReturn(List.of());
        when(ventas.listar()).thenReturn(List.of());
    }
    private Sesion token(MockHttpSession session) throws Exception {
        var req = get("/api/auth/sesion");
        if (session != null) req.session(session);
        MvcResult result = mvc.perform(req).andExpect(status().isOk()).andReturn();
        return new Sesion((MockHttpSession) result.getRequest().getSession(false),
                JsonPath.read(result.getResponse().getContentAsString(), "$.csrfToken"));
    }
    private Sesion login(String rol) throws Exception {
        cuenta.setRol(new Rol(rol));
        Sesion anterior = token(null);
        String idAnterior = anterior.session().getId();
        var result = mvc.perform(post("/api/auth/login").session(anterior.session())
                .header("X-CSRF-TOKEN", anterior.token()).contentType("application/json")
                .content("{\"correo\":\""+CORREO+"\",\"contrasena\":\""+CLAVE+"\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.rol").value(rol)).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotEquals(idAnterior, session.getId());
        return token(session);
    }
    @Test void visitanteSinSesion() throws Exception {
        mvc.perform(get("/api/ventas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/panel_roles")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/Cuenta"));
    }
    @Test void credencialesIncorrectas() throws Exception {
        var s = token(null);
        mvc.perform(post("/api/auth/login").session(s.session()).header("X-CSRF-TOKEN",s.token())
            .contentType("application/json").content("{\"correo\":\"ana@example.com\",\"contrasena\":\"incorrecta\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/sesion").session(s.session())).andExpect(jsonPath("$.autenticado").value(false));
    }
    @Test void clienteNoAccedeAVentas() throws Exception {
        var s=login("CLIENTE");
        mvc.perform(get("/api/ventas").session(s.session())).andExpect(status().isForbidden());
        verifyNoInteractions(ventas);
    }
    @Test void historialUsaPrincipalNoIdDelNavegador() throws Exception {
        var s=login("CLIENTE");
        mvc.perform(get("/api/compras?clienteId=99").session(s.session())).andExpect(status().isOk());
        verify(ventas).listarCliente(12);
    }
    @Test void compraInvalidaNoLlegaAlServicio() throws Exception {
        var s=login("CLIENTE");
        mvc.perform(post("/api/compras").session(s.session()).header("X-CSRF-TOKEN",s.token())
            .contentType("application/json").content("{\"productos\":[{\"idProducto\":1,\"cantidad\":0}]}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores").exists());
        verifyNoInteractions(ventas);
    }
    @Test void postSinCsrfRechazado() throws Exception {
        var s=login("CLIENTE");
        mvc.perform(post("/api/compras").session(s.session()).contentType("application/json").content("{}"))
            .andExpect(status().isForbidden()); verifyNoInteractions(ventas);
    }
    @Test void vendedorPuedeListarVentasPeroNoComprarNiEliminar() throws Exception {
        var s=login("VENDEDOR");
        mvc.perform(get("/api/ventas").session(s.session())).andExpect(status().isOk());
        mvc.perform(post("/api/compras").session(s.session()).header("X-CSRF-TOKEN",s.token())
            .contentType("application/json").content("{}")).andExpect(status().isForbidden());
        mvc.perform(post("/vendedor/gestion_productos/eliminar/1").session(s.session())
            .param("_csrf",s.token())).andExpect(status().isForbidden());
        mvc.perform(get("/admin/consultas").session(s.session())).andExpect(status().isForbidden());
        verifyNoInteractions(productos, consultas);
    }
    @Test void administradorPuedeEliminarYListarVentas() throws Exception {
        var s=login("ADMINISTRADOR");
        mvc.perform(get("/api/ventas").session(s.session())).andExpect(status().isOk());
        mvc.perform(post("/vendedor/gestion_productos/eliminar/1").session(s.session()).param("_csrf",s.token()))
            .andExpect(status().is3xxRedirection());
        verify(productos).eliminarDefinitivamente(1);
    }
    @Test void cuentaDesactivadaPierdeSesion() throws Exception {
        var s=login("VENDEDOR"); cuenta.setActivo(false);
        mvc.perform(get("/api/ventas").session(s.session())).andExpect(status().isUnauthorized());
        assertTrue(s.session().isInvalid());
    }
    @Test void cambioDeRolRevocaSesion() throws Exception {
        var s=login("ADMINISTRADOR"); cuenta.setRol(new Rol("CLIENTE"));
        mvc.perform(get("/api/ventas").session(s.session())).andExpect(status().isUnauthorized());
        assertTrue(s.session().isInvalid());
    }
    @Test void logoutInvalidaSesion() throws Exception {
        var s=login("CLIENTE");
        mvc.perform(post("/api/auth/logout").session(s.session()).header("X-CSRF-TOKEN",s.token()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.ok").value(true));
        assertTrue(s.session().isInvalid());
        mvc.perform(get("/api/compras")).andExpect(status().isUnauthorized());
    }
    @Test void encoderAceptaFormatoAnteriorYActual() {
        String antiguo=new PasswordHashService().hash(CLAVE);
        assertTrue(encoder.matches(CLAVE, antiguo));
        assertFalse(encoder.matches("incorrecta", antiguo));
        String actual=encoder.encode(CLAVE);
        assertTrue(actual.startsWith("{pbkdf2}"));
        assertTrue(encoder.matches(CLAVE, actual));
        assertFalse(encoder.matches("incorrecta", actual));
    }
    @Test void registroAsignaClienteYHash() throws Exception {
        var s=token(null);
        Rol cliente=new Rol("CLIENTE");
        when(roles.findByDescripcionRolIgnoreCase("CLIENTE")).thenReturn(Optional.of(cliente));
        mvc.perform(post("/api/auth/registro").session(s.session()).header("X-CSRF-TOKEN",s.token())
            .contentType("application/json").content("{\"nombres\":\"Ana\",\"apellidoPaterno\":\"García\",\"correo\":\"nueva@example.com\",\"contrasena\":\"Clave1234\",\"confirmarContrasena\":\"Clave1234\",\"aceptaTerminos\":true}"))
            .andExpect(status().isCreated());
        verify(usuarios).saveAndFlush(argThat(u -> u.getRol() == cliente && encoder.matches(CLAVE,u.getContrasenaHash())));
    }
}
