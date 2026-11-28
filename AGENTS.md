# IncidenciasSpring

API REST de incidencias de un centro educativo. El proyecto usa Java 21, Maven Wrapper, Spring Boot, Spring MVC, Spring Data JPA, MySQL, Jakarta Validation y Lombok. La seguridad usa Spring Security, BCrypt, JJWT para emitir tokens y OAuth2 Resource Server para validarlos. El frontend de la tarea se desarrolla con HTML y JavaScript.

## Convenciones

- Conserva la organización en `controller`, `service`, `repository`, `entity`, `dto`, `config` y `exception` dentro de `es.iesjuanbosco.incidenciasspring`.
- Usa los controladores para el contrato HTTP, los servicios para las reglas de negocio y los repositorios para el acceso a datos. Usa DTO para las peticiones y respuestas y aplica `@Valid` a los cuerpos validados.
- Sigue las tecnologías y técnicas vistas en clase. Si un requisito necesita una técnica nueva, explica brevemente qué hace, cómo se usa y por qué se eligió. Prioriza código que el alumno pueda explicar en el vídeo.

## Seguridad

- El registro asigna `USER` en el servidor y guarda la contraseña con BCrypt. Mantén hashes, fechas de nacimiento y secretos fuera de las respuestas públicas y de los JWT.
- Aplica permisos y comprobaciones de propietario en el backend. Obtén la identidad del autor de la autenticación. Los controles de la interfaz solo orientan al usuario.
- Configura los secretos con variables de entorno. `JWT_SECRET` debe contener una clave aleatoria de 32 bytes en Base64 y conservarse entre reinicios. Para el desarrollo local también puedes definir `JWT_SECRET` en `jwt-local.properties`, en la raíz del proyecto. Git ignora ese archivo y Spring lo carga al arrancar desde esa carpeta.

## Verificación y entrega

- Usa `./mvnw` para compilar y ejecutar pruebas. Usa una base de datos de pruebas al ejecutar la prueba de contexto. La configuración de desarrollo usa `ddl-auto=update` para conservar los datos al reiniciar.
- Verifica los códigos HTTP y la visibilidad de las incidencias con dos cuentas básicas, una técnica y una administradora.
- Documenta en el README las decisiones, la herramienta de IA utilizada y los prompts reales copiados literalmente.
