package com.example.demo.servicios;

import com.example.demo.modelos.Rol;
import com.example.demo.repositorios.RolRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/** Semilla de roles sin cuentas ni contraseñas predeterminadas. */
@Component
public class InicializadorCuentasDemo implements CommandLineRunner {
    private final RolRepository roles;
    public InicializadorCuentasDemo(RolRepository roles) { this.roles = roles; }
    @Override @Transactional
    public void run(String... args) {
        for (String nombre : List.of("CLIENTE", "VENDEDOR", "ADMINISTRADOR")) {
            if (roles.findByDescripcionRolIgnoreCase(nombre).isEmpty()) roles.save(new Rol(nombre));
        }
    }
}
