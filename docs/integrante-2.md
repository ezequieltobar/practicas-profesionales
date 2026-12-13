# Integrante 2 · Perfil estudiante, acceso y validaciones

Evaluación Unidad 3 de Desarrollo de Software Web II.

## Flujo del estudiante

1. Ingresar con una cuenta de estudiante. **Mis prácticas** muestra los registros de la persona vinculada a esa cuenta.
2. Abrir **Registrar práctica**. El formulario muestra el nombre y RUT del estudiante autenticado. Se selecciona un profesor supervisor y se ingresan las fechas, actividades y datos de la empresa y del jefe directo.
3. Guardar. El controlador identifica al estudiante por el usuario de la sesión y excluye `estudianteId` del enlace de datos del formulario. El servicio registra la práctica con esa identidad. El identificador de una práctica tampoco es un campo del formulario.
4. Abrir el detalle desde el listado. Si se solicita un ID ajeno o inexistente, el sistema responde 404.

El formulario comparte el diseño Thymeleaf con el profesor. Conserva los valores ingresados y muestra los errores junto a sus campos. Si una restricción de integridad de la base impide guardar, el formulario vuelve con un mensaje general.

## Seguridad

`UsuarioDetailsService` carga de la base el usuario, su hash BCrypt, su rol y su estado activo. Spring Security compara la contraseña con el hash. Tras iniciar sesión, la ruta `/` redirige a la pantalla de `ESTUDIANTE` o `PROFESOR`.

Las rutas `/estudiante/**` y `/profesor/**` exigen su rol respectivo. El controlador de estudiante ofrece únicamente creación, listado y detalle. Los métodos del servicio que actualizan y eliminan requieren el rol profesor. Thymeleaf incluye el token CSRF en los formularios POST. El cierre de sesión válido invalida la sesión y redirige al login.

## Validaciones e integridad

- `PracticaForm` verifica campos obligatorios, longitudes, formato del correo y teléfonos de 8 a 12 dígitos con prefijo `+` opcional. El teléfono del jefe y el rubro son opcionales.
- `@Rut` valida el dígito verificador por módulo 11. Para buscar por RUT se usa el formato sin puntos, con guion y con K mayúscula.
- `@FechasPractica` exige que el término sea posterior al inicio y limita la duración a 12 meses. El servicio rechaza rangos con días en común para el mismo estudiante, incluidos los extremos. Durante el registro se bloquea la fila del estudiante en la transacción antes de verificar cruces para ordenar altas concurrentes del mismo estudiante.
- Si la empresa o el jefe directo ya existen por RUT, el registro del estudiante reutiliza sus datos guardados. Si el jefe pertenece a otra empresa, el formulario indica el conflicto en su RUT. También se conservan los controles de RUT perteneciente a un estudiante o profesor y de correo asignado a otra persona.
- Si una regla falla después de insertar una empresa, la transacción revierte esa inserción. Esto evita dejar una empresa huérfana por un registro rechazado.

El servicio compartido separa los permisos de alta y el tratamiento de referencias existentes por perfil. El repositorio agrega la consulta con bloqueo para el alta y la plantilla compartida muestra las instrucciones de cada perfil. Estos cambios permiten reutilizar la lógica existente de persistencia y conservar el flujo de edición y auditoría del profesor.

## Cómo ejecutar

Con Java 21 y MySQL en marcha, ejecutar desde la raíz del proyecto en PowerShell. Si tu conexión MySQL requiere contraseña, define primero `$env:DB_PASSWORD`. Puedes usar también `DB_USERNAME` y `DB_URL` para la configuración indicada en el README.

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Si el wrapper falla con «No se puede indizar en una matriz nula» y ya tienes Maven instalado, usa `mvn test` y `mvn spring-boot:run`. También se puede ejecutar directamente el `bin\mvn.cmd` de la distribución Maven configurada en `.mvn/wrapper/maven-wrapper.properties`.

Abre `http://localhost:8080`. En una base con los datos de ejemplo, entra con `estudiante3` / `estudiante123` para registrar una práctica. Usa `estudiante1` / `estudiante123` para comprobar el listado inicial y el rechazo de un rango superpuesto.

## Resultados de las pruebas

| Ejecución | Pruebas | Fallos | Errores | Omitidas |
| --- | ---: | ---: | ---: | ---: |
| Suite original | 7 | 0 | 0 | 0 |
| Suite final con H2 en memoria | 12 | 0 | 0 | 0 |
| Misma suite con MySQL 8.0.46 | 12 | 0 | 0 | 0 |

Las ejecuciones terminaron con `BUILD SUCCESS` el 12 de diciembre de 2026. Se usó Java 21.0.7, Maven 3.10.0 y MockMvc. Como el wrapper de Windows falló en este entorno, se ejecutó directamente el binario de la distribución configurada, con una copia temporal de la caché de dependencias y en modo sin conexión.

Las 12 pruebas cubren autenticación BCrypt, rol y redirección, CSRF, cierre de sesión, alta a nombre de la cuenta autenticada, listado y detalle propios, rechazo de lecturas ajenas y de operaciones de edición o borrado, validaciones del formulario, reutilización de datos compartidos y rollback. También pasó la prueba de CRUD y auditoría del profesor.

### Verificación con MySQL

La suite usó `practicas_integrante2_verificacion` en una instancia temporal de MySQL 8.0.46 con InnoDB, aislamiento `REPEATABLE READ` y su propio directorio de datos. Los parámetros de conexión se pasaron por variables de entorno y se usó `ddl-auto=update` para conservar las filas después de Maven. La base de uso habitual quedó intacta.

| Caso | Resultado observado |
| --- | --- |
| Registro y permisos | El POST válido redirigió al listado y el alta quedó asignada a `estudiante3` pese al ID de estudiante enviado en el formulario. El detalle ajeno devolvió 404, las rutas del profesor devolvieron 403 para el estudiante y los métodos de edición y borrado en su ruta de detalle devolvieron 405. |
| Validaciones | Los datos inválidos y las fechas superpuestas se rechazaron con errores en el formulario y se conservaron los demás valores. Los recuentos de prácticas, empresas y personas quedaron iguales. |
| Persistencia | Tras cerrar la JVM de Maven, una consulta SQL confirmó la práctica de `estudiante3`, sus fechas y sus referencias a empresa, jefe directo y profesor supervisor. Una nueva instancia de Spring Boot mostró por HTTP el registro en el listado y detalle de su dueño (200 en el detalle) y devolvió 404 para `estudiante1` al consultar el mismo ID. |
| Reutilización y rollback | Se reutilizaron la empresa y el jefe existentes sin cambiar sus datos. El alta con un jefe de otra empresa fue rechazada. Una consulta SQL posterior confirmó cero filas para el RUT de la empresa que se intentó crear en esa transacción. |
| Concurrencia | Dos sesiones del mismo estudiante enviaron altas para el mismo rango. Una recibió la redirección de éxito y la otra volvió al formulario con el error de superposición. La consulta SQL posterior confirmó una sola fila para ese rango. |

La verificación no requirió cambios en el código. La instancia temporal de MySQL se apagó al terminar. Queda la toma de capturas para el informe.

## Capturas para el informe

1. Pantalla de login y listado de **Mis prácticas** tras entrar como estudiante.
2. Formulario de alta con la identidad del estudiante, el profesor supervisor y los datos de la práctica.
3. Formulario rechazado con el mensaje junto al campo y los demás valores conservados. Para demostrar solapamiento, usa `estudiante1` y el rango del 1 de marzo al 30 de junio de 2026.
4. Confirmación del registro y detalle de la práctica propia desde el listado.
5. Respuestas 404 y 403. Copia la URL de un detalle mientras estás autenticado como su dueño y ábrela con otra cuenta de estudiante. Después visita `/profesor/practicas` con esa segunda cuenta.
6. Resumen final de Maven con el número de pruebas y el resultado de la compilación.
