package com.example.demo.repositorios;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.modelos.Rol;

public interface RolRepository extends JpaRepository<Rol, Integer> {
    Optional<Rol> findByDescripcionRolIgnoreCase(String descripcionRol);
}
