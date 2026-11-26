package com.example.demo.repositorios;

import com.example.demo.modelos.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {
    @Override
    @EntityGraph(attributePaths = {"categoria"})
    List<Producto> findAll();

    @Override
    @EntityGraph(attributePaths = {"categoria"})
    Optional<Producto> findById(Integer id);

    List<Producto> findByActivoTrueOrderByIdProductoAsc();

    // SELECT ... FOR UPDATE (MySQL/InnoDB). Bloquea filas hasta commit o rollback.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.idProducto = :id")
    Optional<Producto> bloquearPorId(@Param("id") Integer id);
}
