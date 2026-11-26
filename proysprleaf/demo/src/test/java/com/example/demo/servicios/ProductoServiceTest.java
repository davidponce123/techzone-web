package com.example.demo.servicios;

import com.example.demo.modelos.*;
import com.example.demo.repositorios.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {
    @Mock ProductoRepository productos;
    @Mock CategoriaRepository categorias;
    @Mock DetalleBoletaRepository detalles;
    @InjectMocks ProductoService servicio;

    @Test void noGuardaCategoriaInexistente() {
        Producto p=new Producto(); Categoria c=new Categoria();c.setIdCategoria(345);p.setCategoria(c);
        when(categorias.findById(345)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,()->servicio.guardarProducto(p));
        verify(productos,never()).save(any());
    }

    @Test void noBorraProductoQueYaTieneVentas() {
        Producto p=new Producto();p.setIdProducto(7);p.setStock(2);p.setPrecio(BigDecimal.TEN);
        when(productos.bloquearPorId(7)).thenReturn(Optional.of(p));
        when(detalles.existsByProducto_IdProducto(7)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,()->servicio.eliminarDefinitivamente(7));
        verify(productos,never()).delete(any());
    }
}
