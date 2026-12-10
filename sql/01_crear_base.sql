-- ============================================================
-- Preparación de MySQL para el sistema de prácticas profesionales
-- Ejecutar una sola vez (MySQL Workbench, phpMyAdmin o la consola de MySQL).
-- Las TABLAS no se crean aquí: las crea Hibernate a partir de las entidades
-- (spring.jpa.hibernate.ddl-auto=update) al iniciar la aplicación.
-- ============================================================

-- 1. Base de datos con codificación UTF-8 completa (tildes, ñ y emojis).
CREATE DATABASE IF NOT EXISTS practicas_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- 2. (Recomendado) Usuario propio para la aplicación, con solo los permisos que necesita,
--    en vez de usar root. Cambie la contraseña y úsela en la variable de entorno DB_PASSWORD.
CREATE USER IF NOT EXISTS 'practicas_app'@'localhost' IDENTIFIED BY 'Cambiar_Esta_Clave_2026';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON practicas_db.* TO 'practicas_app'@'localhost';
FLUSH PRIVILEGES;

-- Para usar este usuario, inicie la aplicación con:
--   DB_USERNAME=practicas_app  y  DB_PASSWORD=<la clave definida arriba>
