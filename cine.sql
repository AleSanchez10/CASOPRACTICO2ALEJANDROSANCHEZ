-- Caso Práctico 2 | Cine Luciérnaga | MySQL 8.0+
-- Ejecutar una vez sobre una instalación sin el esquema cine.
CREATE DATABASE cine CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE cine;

CREATE TABLE rol (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE usuario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    email VARCHAR(200) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    rol_id BIGINT NOT NULL,
    FOREIGN KEY (rol_id) REFERENCES rol(id)
);

CREATE TABLE pelicula (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(150) NOT NULL,
    genero VARCHAR(80) NOT NULL,
    duracion_min SMALLINT UNSIGNED NOT NULL CHECK (duracion_min > 0),
    sinopsis VARCHAR(1000) NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE funcion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pelicula_id BIGINT NOT NULL,
    sala VARCHAR(50) NOT NULL,
    fecha_hora DATETIME NOT NULL,
    precio DECIMAL(10,2) NOT NULL CHECK (precio >= 0),
    capacidad SMALLINT UNSIGNED NOT NULL CHECK (capacidad > 0),
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (pelicula_id) REFERENCES pelicula(id),
    UNIQUE (sala, fecha_hora)
);

CREATE TABLE reserva (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    funcion_id BIGINT NOT NULL,
    cantidad SMALLINT UNSIGNED NOT NULL CHECK (cantidad > 0),
    estado VARCHAR(12) NOT NULL DEFAULT 'CONFIRMADA',
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (estado IN ('CONFIRMADA', 'CANCELADA')),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (funcion_id) REFERENCES funcion(id),
    INDEX idx_reserva_funcion_estado (funcion_id, estado)
);

INSERT INTO rol (id, nombre) VALUES (1, 'ADMIN'), (2, 'USUARIO');

-- Contraseña local de prueba para ambas cuentas: Cine2026!
-- Hash compatible con BCryptPasswordEncoder de Spring Security.
INSERT INTO usuario (id, nombre, email, password, rol_id) VALUES
(1, 'Administración', 'admin@cine.example',
 '$2y$10$AzLlql1Gtsg8tP1jIwIwjOqyX8pVq0g8M0JOJPq4N/wKR0Xp5hUpy', 1),
(2, 'Cliente de prueba', 'usuario@cine.example',
 '$2y$10$AzLlql1Gtsg8tP1jIwIwjOqyX8pVq0g8M0JOJPq4N/wKR0Xp5hUpy', 2);

INSERT INTO pelicula (id, titulo, genero, duracion_min, sinopsis, activa)
VALUES
(1, 'El bosque de luz', 'Aventura', 104, 'Una guía explora un bosque luminoso.', TRUE),
(2, 'Última función', 'Comedia', 92, 'Un cine de barrio organiza su última función.',
TRUE),
(3, 'El reloj de papel', 'Drama', 110, 'Dos hermanas reconstruyen su historia.', FALSE);

INSERT INTO funcion
    (id, pelicula_id, sala, fecha_hora, precio, capacidad, activa)
VALUES
(1, 1, 'Sala 1', TIMESTAMP(CURDATE() + INTERVAL 7 DAY, '18:00:00'), 3500, 40, TRUE),
(2, 2, 'Sala 2', TIMESTAMP(CURDATE() + INTERVAL 8 DAY, '19:00:00'), 3200, 30, TRUE),
(3, 1, 'Sala 1', TIMESTAMP(CURDATE() + INTERVAL 9 DAY, '16:00:00'), 3000, 40, FALSE);

INSERT INTO reserva (usuario_id, funcion_id, cantidad, estado)
VALUES (2, 1, 2, 'CONFIRMADA'), (2, 1, 1, 'CANCELADA');
