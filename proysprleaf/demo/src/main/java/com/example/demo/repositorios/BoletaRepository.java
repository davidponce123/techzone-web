package com.example.demo.repositorios;

import com.example.demo.modelos.Boleta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface BoletaRepository extends JpaRepository<Boleta, Integer> {
    @Override
    @EntityGraph(attributePaths = {"usuario", "detalles", "detalles.producto"})
    List<Boleta> findAll();

    @EntityGraph(attributePaths = {"usuario", "detalles", "detalles.producto"})
    List<Boleta> findByUsuario_IdUsuarioOrderByIdBoletaDesc(Integer idUsuario);
}
