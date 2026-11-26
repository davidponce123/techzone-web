package com.example.demo.servicios;

import com.example.demo.modelos.*;
import com.example.demo.repositorios.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceTest {
    @Mock ProductoRepository productos;
    @Mock UsuarioRepository usuarios;
    @Mock BoletaRepository boletas;
    @InjectMocks VentaService ventas;

    private Usuario comprador() {
        Usuario u=new Usuario();u.setIdUsuario(8);u.setActivo(true);u.setRol(new Rol("CLIENTE"));
        u.setNombres("Ana");u.setApellidoPaterno("Garcia");u.setCorreo("ana@test.com");
        return u;
    }
    private Producto producto(int id, int stock, boolean activo, String precio) {
        Producto p=new Producto();p.setIdProducto(id);p.setStock(stock);p.setActivo(activo);
        p.setPrecio(new BigDecimal(precio));p.setNombreProducto("Equipo");return p;
    }

    @Test void calculaImporteSoloConPrecioMysqlYDescuentaStock() {
        Producto p=producto(5,8,true,"125.00");
        when(usuarios.findById(8)).thenReturn(Optional.of(comprador()));
        when(productos.bloquearPorId(5)).thenReturn(Optional.of(p));
        when(boletas.saveAndFlush(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));
        var vista=ventas.comprar(8,List.of(new VentaService.LineaCompra(5,2)));
        assertEquals(6,p.getStock());
        assertEquals(0,new BigDecimal("265.00").compareTo(vista.total())); // 250 + 15 envío
        ArgumentCaptor<Boleta> captura=ArgumentCaptor.forClass(Boleta.class);
        verify(boletas).saveAndFlush(captura.capture());
        assertEquals(1,captura.getValue().getDetalles().size());
        assertEquals(0,new BigDecimal("125.00").compareTo(captura.getValue().getDetalles().get(0).getPrecioUnitario()));
    }

    @Test void envioGratisDesdeTrescientos() {
        Producto p=producto(5,6,true,"155.00");
        when(usuarios.findById(8)).thenReturn(Optional.of(comprador()));
        when(productos.bloquearPorId(5)).thenReturn(Optional.of(p));
        when(boletas.saveAndFlush(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));
        var v=ventas.comprar(8,List.of(new VentaService.LineaCompra(5,2)));
        assertEquals(0,new BigDecimal("310.00").compareTo(v.total()));
    }

    @Test void rechazaStockInsuficienteSinGuardarBoleta() {
        when(usuarios.findById(8)).thenReturn(Optional.of(comprador()));
        when(productos.bloquearPorId(5)).thenReturn(Optional.of(producto(5,1,true,"50")));
        assertThrows(IllegalArgumentException.class,()->ventas.comprar(8,List.of(new VentaService.LineaCompra(5,2))));
        verify(boletas,never()).saveAndFlush(any());
    }

    @Test void rechazaProductoDesactivado() {
        when(usuarios.findById(8)).thenReturn(Optional.of(comprador()));
        when(productos.bloquearPorId(5)).thenReturn(Optional.of(producto(5,5,false,"50")));
        assertThrows(IllegalArgumentException.class,()->ventas.comprar(8,List.of(new VentaService.LineaCompra(5,1))));
        verify(boletas,never()).saveAndFlush(any());
    }

    @Test void rechazaDuplicadosYCantidadesNoValidas() {
        when(usuarios.findById(8)).thenReturn(Optional.of(comprador()));
        assertThrows(IllegalArgumentException.class,()->ventas.comprar(8,List.of(
                new VentaService.LineaCompra(5,1),new VentaService.LineaCompra(5,2))));
        assertThrows(IllegalArgumentException.class,()->ventas.comprar(8,List.of(new VentaService.LineaCompra(5,-1))));
        verifyNoInteractions(productos,boletas);
    }
}
