package com.example.demo.seguridad;

import com.example.demo.modelos.Usuario;
import java.util.Locale;
import java.util.Set;

public final class Roles {
    private Roles() {}
    public static final Set<String> VALIDOS = Set.of("CLIENTE", "VENDEDOR", "ADMINISTRADOR");
    public static String normalizarRol(Usuario usuario) {
        if (usuario.getRol() == null || usuario.getRol().getDescripcionRol() == null) return "";
        String rol = usuario.getRol().getDescripcionRol().trim().toUpperCase(Locale.ROOT);
        return rol.equals("ADMIN") ? "ADMINISTRADOR" : rol;
    }
}
