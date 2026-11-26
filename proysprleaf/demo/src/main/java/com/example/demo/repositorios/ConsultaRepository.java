package com.example.demo.repositorios;

import com.example.demo.modelos.Consulta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConsultaRepository extends JpaRepository<Consulta, Integer> {
    List<Consulta> findAllByOrderByIdConsultaDesc();
}
