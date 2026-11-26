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
