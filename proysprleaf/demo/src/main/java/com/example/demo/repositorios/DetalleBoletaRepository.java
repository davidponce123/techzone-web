package com.example.demo.repositorios;

import com.example.demo.modelos.DetalleBoleta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetalleBoletaRepository extends JpaRepository<DetalleBoleta, Integer> {
    boolean existsByProducto_IdProducto(Integer idProducto);
}
