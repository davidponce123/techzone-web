package com.example.demo.seguridad;

import com.example.demo.repositorios.UsuarioRepository;
import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class TechZoneUserDetailsService implements UserDetailsService {
    private final UsuarioRepository usuarios;
    public TechZoneUserDetailsService(UsuarioRepository usuarios) { this.usuarios = usuarios; }
    @Override
    public UserDetails loadUserByUsername(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo.trim().toLowerCase(Locale.ROOT))
                .map(TechZoneUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("Credenciales incorrectas."));
    }
}
