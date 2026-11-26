package com.example.demo.controladores;

import com.example.demo.modelos.*;
import com.example.demo.servicios.VentaService.LineaCompra;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

class ValidacionesFinalTest {
    private static ValidatorFactory factory;
    @BeforeAll static void abrir() { factory = Validation.buildDefaultValidatorFactory(); }
    @AfterAll static void cerrar() { factory.close(); }
    private Set<String> campos(Object dato) {
        return factory.getValidator().validate(dato).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }
    @Test void registroVacioRechazado() {
        var campos = campos(new AuthController.RegistroRequest());
        assertTrue(campos.containsAll(Set.of("nombres","apellidoPaterno","correo","contrasena","confirmarContrasena","aceptaTerminos")));
    }
    @Test void registroValido() {
        var r = new AuthController.RegistroRequest(); r.setNombres("Ana María"); r.setApellidoPaterno("García"); r.setCorreo("ana@example.com");
        r.setContrasena("Clave1234"); r.setConfirmarContrasena("Clave1234"); r.setAceptaTerminos(true);
        assertTrue(campos(r).isEmpty());
    }
    @Test void validaLineasAnidadas() {
        var errores = campos(new CompraController.CompraRequest(List.of(new LineaCompra(-1,0))));
        assertTrue(errores.stream().anyMatch(s -> s.endsWith("idProducto")));
        assertTrue(errores.stream().anyMatch(s -> s.endsWith("cantidad")));
        assertFalse(campos(new CompraController.CompraRequest(List.of())).isEmpty());
    }
    @Test void ventaNoAceptaCorreoVacio() {
        assertTrue(campos(new CompraController.VentaPresencialRequest("",List.of(new LineaCompra(1,1)))).contains("correoCliente"));
    }
    @Test void contactoValidaServidor() {
        var errores = campos(new ContactoController.ContactoRequest("123","",null,"mal","x","corta"));
        assertTrue(errores.containsAll(Set.of("nombres","primerApellido","correo","asunto","consulta")));
        assertTrue(campos(new ContactoController.ContactoRequest("Ana","García",null,"ana@example.com","Garantía","Consulta sobre garantía del equipo")).isEmpty());
    }
    @Test void productoNoAceptaStockNegativoPrecioInvalidoNiRutaExterna() {
        var p = new Producto(); p.setNombreProducto("  "); p.setPrecio(new BigDecimal("-2")); p.setStock(-1); p.setImagenUrl("https://example.com/x.jpg");
        assertTrue(campos(p).containsAll(Set.of("nombreProducto","precio","stock","categoria","imagenUrl")));
    }
}
