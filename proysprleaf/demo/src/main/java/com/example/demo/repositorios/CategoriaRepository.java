package com.example.demo.repositorios;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.modelos.Categoria;

public interface CategoriaRepository extends JpaRepository <Categoria, Integer> {
        // Buscar una categoría por su nombre
    Optional<Categoria> findByNombreCategoria(String nombreCategoria);

    // Verificar si ya existe una categoría con ese nombre
    boolean existsByNombreCategoriaIgnoreCase(String nombreCategoria);
}
