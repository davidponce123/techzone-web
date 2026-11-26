package com.example.demo.modelos;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "consulta")
public class Consulta {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_consulta")
    private Integer idConsulta;
    @Column(nullable = false, length = 60) private String nombres;
    @Column(name = "primer_apellido", nullable = false, length = 50) private String primerApellido;
    @Column(name = "segundo_apellido", length = 50) private String segundoApellido;
    @Column(nullable = false, length = 120) private String correo;
    @Column(nullable = false, length = 60) private String asunto;
    @Column(nullable = false, length = 500) private String mensaje;
    @Column(nullable = false) private LocalDateTime fecha = LocalDateTime.now();

    protected Consulta() {}
    public Consulta(String nombres, String primerApellido, String segundoApellido, String correo, String asunto, String mensaje) {
        this.nombres = nombres; this.primerApellido = primerApellido; this.segundoApellido = segundoApellido;
        this.correo = correo; this.asunto = asunto; this.mensaje = mensaje;
    }
    public Integer getIdConsulta() { return idConsulta; }
    public String getNombres() { return nombres; }
    public String getPrimerApellido() { return primerApellido; }
    public String getSegundoApellido() { return segundoApellido; }
    public String getCorreo() { return correo; }
    public String getAsunto() { return asunto; }
    public String getMensaje() { return mensaje; }
    public LocalDateTime getFecha() { return fecha; }
}
