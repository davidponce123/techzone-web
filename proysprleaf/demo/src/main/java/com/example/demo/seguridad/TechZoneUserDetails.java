package com.example.demo.seguridad;

import com.example.demo.modelos.Usuario;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/** Principal de Spring Security. User implementa UserDetails y CredentialsContainer. */
public class TechZoneUserDetails extends User {
    private final Integer id;
    private final String nombre;
    private final String apellidoPaterno;
    private final String apellidoMaterno;
    private final String rol;

    public TechZoneUserDetails(Usuario usuario) {
        super(usuario.getCorreo(), usuario.getContrasenaHash(),
              Boolean.TRUE.equals(usuario.getActivo()) && Roles.VALIDOS.contains(Roles.normalizarRol(usuario)),
              true, true, true, List.of(new SimpleGrantedAuthority("ROLE_" + Roles.normalizarRol(usuario))));
        this.id = usuario.getIdUsuario();
        this.nombre = usuario.getNombres();
        this.apellidoPaterno = usuario.getApellidoPaterno();
        this.apellidoMaterno = usuario.getApellidoMaterno() == null ? "" : usuario.getApellidoMaterno();
        this.rol = Roles.normalizarRol(usuario);
    }
    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public String getRol() { return rol; }
    public Map<String, Object> datosPublicos() {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("id", id);
        datos.put("nombre", nombre);
        datos.put("apellido", (apellidoPaterno + " " + apellidoMaterno).trim());
        datos.put("apellidoPaterno", apellidoPaterno);
        datos.put("apellidoMaterno", apellidoMaterno);
        datos.put("correo", getUsername());
        datos.put("rol", rol);
        return datos;
    }
}
