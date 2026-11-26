package com.example.demo.controladores;

import com.example.demo.modelos.Consulta;
import com.example.demo.repositorios.ConsultaRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contacto")
public class ContactoController {
    private final ConsultaRepository consultas;
    public ContactoController(ConsultaRepository consultas) { this.consultas = consultas; }

    private static final String NOMBRE = "[\\p{L}]+(?:[ '\\-][\\p{L}]+)*";
    public record ContactoRequest(
        @NotBlank(message = "Ingresa tus nombres.") @Size(min=2,max=60,message="Los nombres deben tener entre 2 y 60 caracteres.")
        @Pattern(regexp=NOMBRE,message="Los nombres solo admiten letras, espacios, apóstrofos y guiones.") String nombres,
        @NotBlank(message="Ingresa tu primer apellido.") @Size(min=2,max=50,message="El primer apellido debe tener entre 2 y 50 caracteres.")
        @Pattern(regexp=NOMBRE,message="El primer apellido no es válido.") String primerApellido,
        @Size(max=50,message="El segundo apellido admite hasta 50 caracteres.")
        @Pattern(regexp="(?:"+NOMBRE+")?",message="El segundo apellido no es válido.") String segundoApellido,
        @NotBlank(message="Ingresa tu correo.") @Email(message="Ingresa un correo válido.") @Size(max=120,message="El correo admite hasta 120 caracteres.") String correo,
        @NotBlank(message="Ingresa un asunto.") @Size(min=5,max=60,message="El asunto debe tener entre 5 y 60 caracteres.") String asunto,
        @NotBlank(message="Escribe tu consulta.") @Size(min=10,max=500,message="La consulta debe tener entre 10 y 500 caracteres.") String consulta) {}

    @PostMapping
    public ResponseEntity<?> enviar(@Valid @RequestBody ContactoRequest datos) {
        if (datos.asunto().strip().length() < 5 || datos.consulta().strip().length() < 10) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", "El asunto y la consulta deben tener contenido suficiente, sin contar espacios de los extremos."));
        }
        Consulta consulta = new Consulta(datos.nombres(), datos.primerApellido(), datos.segundoApellido(),
            datos.correo().toLowerCase(Locale.ROOT), datos.asunto().strip(), datos.consulta().strip());
        consultas.saveAndFlush(consulta);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("ok", true, "mensaje", "Consulta registrada correctamente. Nuestro equipo podrá revisarla en el panel."));
    }
}
