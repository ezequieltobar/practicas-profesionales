# Prácticas Profesionales – Spring Boot + JPA + MySQL

Evaluación Unidad 3 – Desarrollo de Software Web II (Grupo 03).

Este sistema web permite a un colegio técnico profesional registrar las prácticas profesionales de sus egresados. Tiene dos perfiles:

| Perfil | Agregar | Leer | Actualizar | Eliminar | Historial de auditoría |
|---|---|---|---|---|---|
| **Estudiante** | Sus prácticas | Solo las suyas | – | – | – |
| **Profesor** | En nombre de cualquier estudiante | Todas | ✓ | ✓ | ✓ |

**Tecnologías:** Java 21, Spring Boot 3.5.7, Spring Data JPA (Hibernate), MySQL, Thymeleaf, Spring Security, Hibernate Envers y Lombok.

## Requisitos
- JDK 21, con `JAVA_HOME` apuntando a ella.
- MySQL 8 en marcha (instalación propia, XAMPP o Docker).
- Maven Wrapper: copiar `mvnw`, `mvnw.cmd` y la carpeta `.mvn` desde el proyecto `sabor-gourmet` o `smartphone`.

## Cómo ejecutar
1. **Base de datos.** Por defecto, la aplicación se conecta como `root` sin contraseña y crea la base `practicas_db` sola (`createDatabaseIfNotExist=true`). Si tu MySQL tiene contraseña, defínela antes de ejecutar:
   ```powershell
   $env:DB_PASSWORD = "tu_clave"
   ```
   Opcional y recomendado: ejecutar `sql/01_crear_base.sql` para crear un usuario propio con permisos limitados.
2. **Iniciar la aplicación:**
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   Hibernate crea las tablas automáticamente y se cargan datos de ejemplo.
3. Abrir **http://localhost:8080** e ingresar con uno de estos usuarios:

| Usuario | Contraseña | Perfil |
|---|---|---|
| `profesor1` | `profesor123` | Profesor (Patricia Muñoz) |
| `profesor2` | `profesor123` | Profesor (Andrés Vidal) |
| `estudiante1` | `estudiante123` | Estudiante (Camila Rojas) |
| `estudiante2` | `estudiante123` | Estudiante (Matías Fuentes) |
| `estudiante3` | `estudiante123` | Estudiante (Valentina Soto, sin prácticas) |

### Opcional: MongoDB (base no relacional) para la bitácora de accesos
El sistema usa **dos bases de datos**, cada una para el tipo de dato que mejor maneja:
- **MySQL** (relacional) guarda las prácticas, las personas y las empresas, que tienen relaciones, integridad y transacciones.
- **MongoDB** (no relacional) guarda la **bitácora de inicios de sesión**: muchos registros de solo escritura, sin relaciones.

MongoDB está **desactivado por defecto**, así que no es necesario instalarlo para trabajar. Para activarlo:
1. Tener MongoDB disponible, de cualquiera de estas formas:
   - [MongoDB Community Server](https://www.mongodb.com/try/download/community), instalado localmente.
   - Docker: `docker run -d -p 27017:27017 --name mongo mongo:7`.
   - MongoDB Atlas, gratis en la nube: definir `$env:MONGO_URI = "mongodb+srv://usuario:clave@cluster.../practicas_bitacora"`.
2. Iniciar con el perfil `mongo`:
   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mongo"
   ```
3. Iniciar sesión como profesor: en el menú aparece **Bitácora (MongoDB)**.

La configuración está en `application-mongo.properties`: pool de conexiones, tiempos de espera y la URI por variable de entorno. El documento `RegistroAcceso` tiene un índice TTL que borra solo los registros con más de 180 días.

**Pruebas automáticas:** `.\mvnw.cmd test`. Usan H2 en memoria, así que no necesitan MySQL y no modifican los datos reales.

## Modelo de datos
- **Herencia JOINED:** `Persona` (tabla `personas`) es la clase padre de `Estudiante`, `Profesor` y `JefeDirecto`. Cada subclase tiene su propia tabla, unida a `personas` por la misma clave primaria.
- **Herencia `@MappedSuperclass`:** `EntidadAuditable` agrega a todas las entidades las columnas `creado_por`, `fecha_creacion`, `modificado_por` y `fecha_modificacion`.
- **Relaciones:**
  - `Practica` → `Estudiante`, `Empresa`, `JefeDirecto` y `Profesor` (muchos a uno).
  - `JefeDirecto` → `Empresa` (muchos a uno).
  - `Usuario` → `Persona` (uno a uno).
- **Auditoría:**
  - Spring Data JPA Auditing registra quién y cuándo creó o modificó cada registro.
  - Hibernate Envers guarda cada versión de una práctica en `practicas_historial` y `revisiones`, incluidas las eliminadas.

## Estructura
```
src/main/java/cl/ipss/practicas
├── config/       Seguridad, auditoría y datos de ejemplo
├── model/        Entidades JPA (Persona, Estudiante, Profesor, JefeDirecto, Empresa, Practica, Usuario)
├── auditoria/    Revisión de Envers (guarda el usuario de cada cambio)
├── bitacora/     MongoDB: bitácora de inicios de sesión (solo con el perfil "mongo")
├── repository/   Repositorios Spring Data JPA
├── service/      Lógica de negocio y transacciones (@Transactional)
├── controller/   Controladores de cada perfil (estudiante / profesor)
├── dto/          Formulario de práctica e historial
├── validacion/   Validaciones propias: @Rut y @FechasPractica
└── exception/    Errores 404 y reglas de negocio
src/main/resources/templates   Vistas Thymeleaf
sql/01_crear_base.sql          Script opcional de MySQL
```

---

## Guía para el equipo
> Esta sección es solo para el trabajo del grupo. Se puede borrar antes de la entrega.

### Reparto
| | Integrante 1: Base de datos y modelo | Integrante 2: Perfil estudiante y acceso | Integrante 3: Perfil profesor y auditoría |
|---|---|---|---|
| **Archivos** | `pom.xml`, `application.properties`, `application-mongo.properties`, `sql/`, `model/*`, `repository/*`, `bitacora/*` (MongoDB), `config/DatosIniciales`, `config/DatosGlobalesVista` | `config/SeguridadConfig`, `service/UsuarioDetailsService`, `service/PersonaService`, `controller/EstudiantePracticaController`, `validacion/*`, `dto/PracticaForm`, plantillas `login`, `estudiante/*`, `practicas/formulario` | `service/PracticaService`, `service/AuditoriaService`, `controller/ProfesorPracticaController`, `auditoria/*`, `config/AuditoriaConfig`, `model/EntidadAuditable`, plantillas `profesor/*`, `practicas/detalle` |
| **Debe saber explicar** | Por qué MySQL para las prácticas y MongoDB para la bitácora, cómo se activa MongoDB con el perfil `mongo`, el índice TTL, la configuración del pool y de las variables de entorno, la herencia JOINED frente a SINGLE_TABLE y TABLE_PER_CLASS, las relaciones y `@EntityGraph` | Login con roles, BCrypt, CSRF, por qué el estudiante no puede ver prácticas ajenas, `@Rut` (módulo 11) y `@FechasPractica` | `@Transactional` y rollback, `@PreAuthorize`, la diferencia entre Spring Data Auditing y Envers, y el historial |
| **Informe** | Análisis de bases de datos, configuración y diagrama de la BD | Perfil estudiante, validaciones y sus capturas | Perfil profesor, transacciones, auditoría, sus capturas y la conclusión |

### Problemas frecuentes
| Problema | Solución |
|---|---|
| `Access denied for user 'root'@'localhost'` | Tu MySQL tiene contraseña: `$env:DB_PASSWORD = "..."` antes de ejecutar. |
| `Communications link failure` | MySQL no está encendido (inícialo desde XAMPP o desde Servicios de Windows). |
| `JAVA_HOME is not defined correctly` | `$env:JAVA_HOME = "C:\Program Files\Java\jdk-21..."` o configúrala de forma permanente. |
| `Port 8080 was already in use` | Otra aplicación está usando el puerto: detenla con `Ctrl + C` o cierra esa terminal. |
| Quiero volver a los datos de ejemplo | En MySQL: `DROP DATABASE practicas_db;` y reinicia la aplicación. |
