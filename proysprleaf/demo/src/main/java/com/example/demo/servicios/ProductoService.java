package com.example.demo.servicios;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.demo.modelos.Categoria;
import com.example.demo.modelos.Producto;
import com.example.demo.repositorios.CategoriaRepository;
import com.example.demo.repositorios.ProductoRepository;

import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final com.example.demo.repositorios.DetalleBoletaRepository detalleRepository;

    public ProductoService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository,
            com.example.demo.repositorios.DetalleBoletaRepository detalleRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.detalleRepository = detalleRepository;
    }

    // Listar productos activos
    @Transactional(readOnly = true)
    public List<Producto> listarProductos() {
        return productoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Producto> listarProductosActivos() {

        return productoRepository.findAll()
                .stream()
                .filter(producto -> Boolean.TRUE.equals(producto.getActivo()))
                .toList();
    }

    // Buscar producto por ID
    @Transactional(readOnly = true)
    public Producto buscarPorId(Integer id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El producto no existe"));
    }

    // Registrar o actualizar producto
    @Transactional
    public void guardarProducto(Producto producto) {

        if (producto.getCategoria() == null ||
                producto.getCategoria().getIdCategoria() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una categoría");
        }

        Categoria categoria = categoriaRepository
                .findById(producto.getCategoria().getIdCategoria())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La categoría seleccionada no existe"));

        producto.setCategoria(categoria);

        producto.setNombreProducto(producto.getNombreProducto().strip());
        if (producto.getIdProducto() == null) {
            producto.setActivo(true);
            productoRepository.save(producto);
        } else {
            Producto existente = productoRepository.bloquearPorId(producto.getIdProducto())
                    .orElseThrow(() -> new IllegalArgumentException("El producto no existe"));
            existente.setNombreProducto(producto.getNombreProducto());
            existente.setDescripcion(producto.getDescripcion());
            existente.setImagenUrl(producto.getImagenUrl());
            existente.setPrecio(producto.getPrecio());
            existente.setStock(producto.getStock());
            existente.setCategoria(categoria);
            productoRepository.save(existente);
        }
    }

    @Transactional
    public void desactivarProducto(Integer id) {

        Producto producto = productoRepository.bloquearPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("El producto no existe"));

        producto.setActivo(false);

        productoRepository.save(producto);
    }

    @Transactional
    public void activarProducto(Integer id) {

        Producto producto = productoRepository.bloquearPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("El producto no existe"));

        producto.setActivo(true);

        productoRepository.save(producto);
    }

    @Transactional
    public void eliminarDefinitivamente(Integer id) {

        Producto producto = productoRepository.bloquearPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("El producto no existe"));

        if (detalleRepository.existsByProducto_IdProducto(id)) {
            throw new IllegalArgumentException("El producto tiene ventas registradas. Desactívalo en lugar de borrarlo.");
        }
        productoRepository.delete(producto);

        productoRepository.flush();
    }

    @Transactional(readOnly = true)
    public Map<Integer, List<Producto>> obtenerCatalogoPorCategoria() {

        return productoRepository.findAll()
                .stream()
                .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                .collect(Collectors.groupingBy(
                        p -> p.getCategoria().getIdCategoria()));
    }

}
