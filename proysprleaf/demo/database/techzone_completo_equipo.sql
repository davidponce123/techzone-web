-- TECHZONE | SCRIPT UNICO PARA COMPARTIR CON EL EQUIPO
-- Base de datos: MySQL 8.0+
-- Incluye las 6 tablas, sus relaciones, 3 roles, 4 categorias y 16 productos.
-- Se puede ejecutar varias veces: no borra datos existentes y evita duplicados
-- de los 16 productos iniciales por nombre y categoria.
-- OJO: Si ya tienen tablas creadas con estructura DIFERENTE, CREATE TABLE IF NOT EXISTS
-- NO modifica esas tablas. Ejecutar preferentemente sobre base nueva.
-- Usuarios, boletas y detalles quedan vacios hasta integrar login/compras con Java.

-- TechZone: esquema inicial para el avance Spring Boot + Thymeleaf
-- Ejecutar sobre una base nueva; no elimina tablas ni datos existentes.
CREATE DATABASE IF NOT EXISTS techzone CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE techzone;

CREATE TABLE IF NOT EXISTS rol (
 id_rol INT AUTO_INCREMENT PRIMARY KEY,
 descripcion_rol VARCHAR(20) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS categoria (
 id_categoria INT AUTO_INCREMENT PRIMARY KEY,
 nombre_categoria VARCHAR(60) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS usuario (
 id_usuario INT AUTO_INCREMENT PRIMARY KEY,
 id_rol INT NOT NULL,
 nombres VARCHAR(60) NOT NULL,
 apellidoPaterno VARCHAR(50) NOT NULL,
 apellidoMaterno VARCHAR(50),
 correo VARCHAR(120) NOT NULL UNIQUE,
 contrasena_hash VARCHAR(255) NOT NULL,
 activo BOOLEAN NOT NULL DEFAULT TRUE,
 CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol(id_rol)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS producto (
 id_producto INT AUTO_INCREMENT PRIMARY KEY,
 id_categoria INT NOT NULL,
 nombre_producto VARCHAR(100) NOT NULL,
 descripcion VARCHAR(500),
 imagen_url VARCHAR(255),
 stock INT NOT NULL DEFAULT 0,
 precio DECIMAL(10,2) NOT NULL,
 activo BOOLEAN NOT NULL DEFAULT TRUE,
 CONSTRAINT chk_producto_stock CHECK (stock >= 0),
 CONSTRAINT chk_producto_precio CHECK (precio > 0),
 CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria) REFERENCES categoria(id_categoria)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS boleta (
 id_boleta INT AUTO_INCREMENT PRIMARY KEY,
 id_usuario INT NOT NULL,
 fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 precio_total DECIMAL(12,2) NOT NULL,
 estado VARCHAR(20) NOT NULL DEFAULT 'CONFIRMADA',
 CONSTRAINT chk_boleta_total CHECK (precio_total >= 0),
 CONSTRAINT fk_boleta_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS detalle_boleta (
 id_detalle INT AUTO_INCREMENT PRIMARY KEY,
 id_boleta INT NOT NULL,
 id_producto INT NOT NULL,
 cantidad INT NOT NULL,
 precio_unitario DECIMAL(10,2) NOT NULL,
 subtotal DECIMAL(12,2) NOT NULL,
 CONSTRAINT chk_detalle_cantidad CHECK (cantidad > 0),
 CONSTRAINT chk_detalle_precio CHECK (precio_unitario >= 0),
 CONSTRAINT chk_detalle_subtotal CHECK (subtotal >= 0),
 CONSTRAINT fk_detalle_boleta FOREIGN KEY (id_boleta) REFERENCES boleta(id_boleta),
 CONSTRAINT fk_detalle_producto FOREIGN KEY (id_producto) REFERENCES producto(id_producto)
) ENGINE=InnoDB;

INSERT IGNORE INTO rol (descripcion_rol) VALUES ('CLIENTE'), ('VENDEDOR'), ('ADMINISTRADOR');


-- DATOS INICIALES DEL CATALOGO
-- Recupera los 16 productos del HTML original de TechZone.
-- No elimina productos existentes. Evita duplicar por nombre y categoria.


INSERT INTO categoria (nombre_categoria)
SELECT 'Audio'
WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre_categoria = 'Audio');

-- Las otras tres categorias se crean solo si aun no existen.
INSERT INTO categoria (nombre_categoria)
SELECT 'Smartphones'
WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre_categoria = 'Smartphones');
INSERT INTO categoria (nombre_categoria)
SELECT 'Laptops'
WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre_categoria = 'Laptops');
INSERT INTO categoria (nombre_categoria)
SELECT 'Gaming'
WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre_categoria = 'Gaming');

-- Los stocks (10) son valores iniciales de ejemplo; ajustalos en la gestion.
INSERT INTO producto (id_categoria, nombre_producto, descripcion, imagen_url, stock, precio, activo)
SELECT c.id_categoria, v.nombre, v.descripcion, v.imagen, 10, v.precio, 1
FROM (
  SELECT 'Smartphones' categoria, 'Smartphone Pro X' nombre, 'Pantalla AMOLED y cámara de alta resolución.' descripcion, '/imagenes/cel.jfif' imagen, 2499.00 precio
  UNION ALL SELECT 'Smartphones','Smartphone Lite 5G','Buen rendimiento y batería de larga duración.','/imagenes/cel2.jfif',1299.00
  UNION ALL SELECT 'Smartphones','Samsung S22 Ultra','Samsung Galaxy S22 Ultra 128GB','/imagenes/cel3.jfif',1899.00
  UNION ALL SELECT 'Smartphones','Smartphone Max','Excelente pantalla y gran capacidad de almacenamiento.','/imagenes/imagen 4.png',2099.00
  UNION ALL SELECT 'Laptops','Laptop Ultra 15','Potencia para estudiar, trabajar y crear.','/imagenes/laptop1.webp',3499.00
  UNION ALL SELECT 'Laptops','Laptop Slim 14','Ligera y portátil, ideal para el día a día.','/imagenes/laptop2.webp',2199.00
  UNION ALL SELECT 'Laptops','Laptop Pro 16','Gran pantalla y excelente rendimiento.','/imagenes/laptop3.webp',4299.00
  UNION ALL SELECT 'Laptops','Laptop Gamer X','Potente equipo para videojuegos y aplicaciones exigentes.','/imagenes/laptop4.webp',4999.00
  UNION ALL SELECT 'Audio','Headphones Air','Sonido envolvente y batería de larga duración.','/imagenes/audio1.webp',399.00
  UNION ALL SELECT 'Audio','Audifonos G2839','Sonido potente en un formato compacto.','/imagenes/audio2.webp',249.00
  UNION ALL SELECT 'Audio','Earbuds Pro','Audífonos inalámbricos con sonido de alta calidad.','/imagenes/audio3.webp',299.00
  UNION ALL SELECT 'Audio','Speaker Max','Potencia y calidad de sonido para cualquier espacio.','/imagenes/audi4.webp',549.00
  UNION ALL SELECT 'Gaming','Gaming Pack','Mouse, teclado y audífonos para gaming.','/imagenes/pack1.webp',599.00
  UNION ALL SELECT 'Gaming','Mando Inalámbrico Pro','Compatible con PC y consolas.','/imagenes/pack2.webp',249.00
  UNION ALL SELECT 'Gaming','Mouse Gaming RGB','Precisión y velocidad para tus partidas.','/imagenes/pack3.webp',179.00
  UNION ALL SELECT 'Gaming','Teclado Mecánico RGB','Teclado mecánico diseñado para gaming.','/imagenes/pack4.jfif',299.00
) v
JOIN categoria c ON c.nombre_categoria = v.categoria
WHERE NOT EXISTS (
 SELECT 1 FROM producto p
 WHERE p.id_categoria = c.id_categoria AND p.nombre_producto = v.nombre
);

SELECT c.nombre_categoria, COUNT(*) cantidad
FROM producto p JOIN categoria c ON c.id_categoria = p.id_categoria
WHERE c.nombre_categoria IN ('Smartphones','Laptops','Audio','Gaming')
GROUP BY c.nombre_categoria;


-- COMPROBACION
SELECT 'rol' AS tabla, COUNT(*) AS registros FROM rol
UNION ALL SELECT 'categoria', COUNT(*) FROM categoria
UNION ALL SELECT 'producto', COUNT(*) FROM producto
UNION ALL SELECT 'usuario', COUNT(*) FROM usuario
UNION ALL SELECT 'boleta', COUNT(*) FROM boleta
UNION ALL SELECT 'detalle_boleta', COUNT(*) FROM detalle_boleta;

SELECT p.id_producto, p.nombre_producto, c.nombre_categoria, p.precio, p.stock, p.activo
FROM producto p
JOIN categoria c ON c.id_categoria = p.id_categoria
ORDER BY c.nombre_categoria, p.id_producto;

-- Migración aditiva de la versión final: consultas de contacto.
USE techzone;
CREATE TABLE IF NOT EXISTS consulta (
 id_consulta INT AUTO_INCREMENT PRIMARY KEY,
 nombres VARCHAR(60) NOT NULL,
 primer_apellido VARCHAR(50) NOT NULL,
 segundo_apellido VARCHAR(50),
 correo VARCHAR(120) NOT NULL,
 asunto VARCHAR(60) NOT NULL,
 mensaje VARCHAR(500) NOT NULL,
 fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;
