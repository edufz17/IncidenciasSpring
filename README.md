# IncidenciasSpring

API REST y aplicación web para registrar y gestionar incidencias de un centro educativo. Permite comunicar averías, consultar su estado y administrar la visibilidad y las operaciones según el rol del usuario.

El backend está desarrollado con Java y Spring Boot. La interfaz está hecha con HTML, CSS y JavaScript, y se sirve desde la propia aplicación Spring Boot.

## Funcionalidades

- Registro público de usuarios y autenticación mediante JWT.
- Creación de incidencias con título, descripción, autor, fecha y estado.
- Consulta de incidencias propias para usuarios básicos.
- Consulta global, gestión de estados y administración de usuarios según el rol.
- Interfaz web que adapta la navegación y los controles al rol autenticado y muestra los errores de la API.

Los estados de una incidencia son `ABIERTA`, `EN_PROCESO` y `RESUELTA`. Los roles disponibles son `USER`, `TECNICO` y `ADMIN`.

## Tecnologías

- Java 21
- Spring Boot 4
- Spring MVC y Spring Security
- Spring Data JPA e Hibernate
- MySQL
- Jakarta Validation
- BCrypt para las contraseñas
- JJWT para emitir tokens y OAuth2 Resource Server para validarlos
- Maven Wrapper
- HTML, CSS y JavaScript

## Requisitos previos

- JDK 21.
- MySQL accesible desde la aplicación.
- Git para clonar el proyecto.
- En Linux o macOS, permisos de ejecución para `mvnw`. En Windows se puede usar `mvnw.cmd`.

## Instalación y configuración

1. Clona el repositorio y entra en su directorio:

   ```bash
   git clone https://github.com/edufz17/IncidenciasSpring.git
   cd IncidenciasSpring
   ```

2. Crea una base de datos MySQL para la aplicación. La configuración de desarrollo predeterminada usa la base `incidencias` en `localhost:3306`. El usuario configurado debe tener permisos para conectarse y crear o modificar tablas.

3. Configura la clave JWT. Debe ser una clave aleatoria de **32 bytes**, codificada en Base64, y debe permanecer igual entre reinicios para que los tokens ya emitidos sigan siendo válidos.

   Para generar una clave:

   ```bash
   openssl rand -base64 32
   ```

   Puedes proporcionar `JWT_SECRET` como variable de entorno o crear `jwt-local.properties` en la raíz del proyecto:

   ```properties
   JWT_SECRET=REEMPLAZAR_POR_LA_CLAVE_BASE64_GENERADA
   ```

   `jwt-local.properties` está excluido de Git. No publiques la clave ni la guardes en el repositorio.

4. Configura la conexión a MySQL. La configuración base está en `src/main/resources/application.properties`. Si tu instalación no usa los valores locales predeterminados, ajusta la URL, el usuario y la contraseña mediante la configuración local o las variables de entorno correspondientes (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD`). No publiques credenciales.

La configuración de desarrollo usa `spring.jpa.hibernate.ddl-auto=update`, por lo que Hibernate actualiza el esquema al arrancar y conserva los datos existentes. Es una comodidad de desarrollo, no una estrategia de migraciones para producción.

## Ejecución

Ejecuta la aplicación desde la raíz del proyecto, donde Spring puede encontrar `jwt-local.properties`:

```bash
./mvnw spring-boot:run
```

En Windows:

```bat
mvnw.cmd spring-boot:run
```

La aplicación y la interfaz quedan disponibles en:

- Aplicación web: `http://localhost:8080/`
- API: `http://localhost:8080/`

No hay un proceso independiente de Node.js ni una compilación aparte del frontend: sus archivos están en `src/main/resources/static/` y Spring los sirve.

## Uso básico

1. Abre `http://localhost:8080/`.
2. Registra una cuenta. El servidor asigna el rol `USER`; el cliente no puede seleccionar un rol privilegiado en el registro.
3. Inicia sesión. La API devuelve un JWT, que el frontend envía en el encabezado `Authorization: Bearer <TOKEN>`.
4. Usa la interfaz para registrar incidencias y consultar las operaciones disponibles para tu rol.

Las contraseñas se almacenan con BCrypt. La identidad del autor de una incidencia se toma de la autenticación, no de un identificador enviado por el cliente.

## Roles y permisos

| Operación | USER | TECNICO | ADMIN |
|---|---:|---:|---:|
| Crear una incidencia | Sí | Sí | Sí |
| Consultar sus propias incidencias | Sí | Sí | Sí |
| Consultar cualquier incidencia | No | Sí | Sí |
| Cambiar el estado de una incidencia | No | Sí | Sí |
| Eliminar cualquier incidencia | No | No | Sí |
| Consultar usuarios | No | No | Sí |
| Cambiar roles | No | No | Sí |

La API aplica estos permisos en el backend. Ocultar controles en la interfaz no sustituye la autorización del servidor. Si un `USER` solicita una incidencia ajena por su identificador, la API la trata como no encontrada (`404`).

## Endpoints principales

Las rutas protegidas requieren el encabezado:

```http
Authorization: Bearer <TOKEN>
```

| Método | Ruta | Permiso | Descripción |
|---|---|---|---|
| `POST` | `/auth/register` | Público | Registrar una cuenta con rol inicial `USER`. |
| `POST` | `/auth/login` | Público | Validar credenciales y devolver un JWT. |
| `GET` | `/incidencias` | Autenticado | Listado propio para `USER`; listado global para `TECNICO` y `ADMIN`. |
| `GET` | `/incidencias/{id}` | Autenticado | Consultar una incidencia propia; `TECNICO` y `ADMIN` pueden consultar cualquiera. |
| `POST` | `/incidencias` | Autenticado | Crear una incidencia. El autor se obtiene de la identidad autenticada y el estado inicial es `ABIERTA`. |
| `PATCH` | `/incidencias/{id}/estado` | `TECNICO`, `ADMIN` | Cambiar el estado de una incidencia. |
| `DELETE` | `/incidencias/{id}` | `ADMIN` | Eliminar una incidencia. |
| `GET` | `/usuarios` | `ADMIN` | Consultar usuarios. |
| `PATCH` | `/usuarios/{id}/rol?rol={rol}` | `ADMIN` | Cambiar el rol de un usuario. El rol debe ser uno de `USER`, `TECNICO` o `ADMIN`. |

### Ejemplos de peticiones

Registro:

```http
POST /auth/register
Content-Type: application/json
```

```json
{
  "nombreUsuario": "ana",
  "password": "una-clave-segura",
  "fechaNacimiento": "2000-05-12"
}
```

Login:

```http
POST /auth/login
Content-Type: application/json
```

```json
{
  "nombreUsuario": "ana",
  "password": "una-clave-segura"
}
```

La respuesta contiene un objeto con el token:

```json
{
  "token": "<JWT>"
}
```

Creación de incidencia:

```http
POST /incidencias
Authorization: Bearer <TOKEN>
Content-Type: application/json
```

```json
{
  "titulo": "Proyector sin señal",
  "descripcion": "El proyector del aula no recibe señal."
}
```

Cambio de estado: el cuerpo es una cadena JSON que representa el estado, no un objeto con propiedades.

```http
PATCH /incidencias/15/estado
Authorization: Bearer <TOKEN_DE_TECNICO_O_ADMIN>
Content-Type: application/json
```

```json
"EN_PROCESO"
```

Cambio de rol:

```http
PATCH /usuarios/ID_DEL_USUARIO/rol?rol=TECNICO
Authorization: Bearer <TOKEN_DE_ADMIN>
```

## JWT y seguridad

- El token se firma con HS256 usando `JWT_SECRET`.
- El identificador del usuario se incluye como `sub`; los roles se incluyen en el claim `roles`.
- El token incluye fecha de emisión, fecha de expiración (24 horas) y el claim adicional `appVersion`.
- La fecha de nacimiento y la contraseña no se incluyen en el token ni en las respuestas públicas.
- La API es stateless: cada petición protegida debe incluir su token.
- Las rutas públicas son el registro, el login y los recursos estáticos de la interfaz. Las demás requieren autenticación.
- Los errores de autenticación y autorización habituales son `401` (sin credenciales válidas) y `403` (rol insuficiente). Un recurso inexistente o no visible puede responder `404`.

## Cambio de rol con un token vigente

### Situación actual

La aplicación es *stateless*: al iniciar sesión, `JwtService` incluye en el claim `roles` los roles que el usuario tiene en ese momento. Después, `SecurityConfig` configura `JwtAuthenticationConverter` para convertir ese claim en autoridades de Spring Security, y tanto las anotaciones `@PreAuthorize` como `IncidenciaService.puedeConsultarTodas()` trabajan con esas autoridades. El backend no vuelve a consultar la base de datos en cada petición.

Por tanto, si un administrador cambia el rol de un usuario que ya tiene un token válido, ese usuario conserva los permisos antiguos hasta que el token caduque (24 horas) o vuelva a iniciar sesión. Por ejemplo:

- Si Ana era `USER` y se le asciende a `TECNICO`, su token actual sigue conteniendo `ROLE_USER`; podrá crear y consultar sus incidencias, pero no consultar las ajenas ni cambiar estados.
- Si a un administrador se le retira el rol `ADMIN`, su token actual sigue conteniendo `ROLE_ADMIN`; hasta que caduque podrá seguir consultando usuarios, cambiando roles y eliminando incidencias.

El cambio en la base de datos es inmediato, pero el JWT es una fotografía de los permisos del momento del login. El frontend solo usa los roles del token para adaptar la interfaz; la decisión real la toma el backend con las autoridades del token.

### Alternativas para aplicar el cambio inmediatamente

| Solución | Cómo funciona | Ventajas | Inconvenientes |
|---|---|---|---|
| **Token de corta duración + refresh token** | El access token dura, por ejemplo, 5–15 minutos. Cuando caduca, se pide uno nuevo con un refresh token y en ese momento se consultan los roles actuales. | Sencilla, mantiene el backend *stateless* y limita el tiempo de permisos obsoletos. | Durante la vida del access token el usuario conserva los permisos antiguos. Obliga a implementar el endpoint de refresco y a proteger el refresh token. |
| **Consultar el rol actual en cada petición** | Un filtro o un `JwtAuthenticationConverter` personalizado carga el usuario de la base de datos y usa su rol actual, ignorando el rol del token. | El cambio se aplica en la siguiente petición. Es fácil de entender. | Una consulta a base de datos por petición; aumenta la latencia y la carga. Si la base de datos no está disponible, fallan todas las peticiones. Se puede paliar con una caché corta. |
| **Versión de token o *security stamp*** | Se añade al usuario un campo `tokenVersion`. El JWT incluye ese valor. Al cambiar el rol se incrementa la versión. Un validador comprueba que la versión del token coincide con la de la base de datos o la caché. | El cambio se aplica inmediatamente. Solo hay que comprobar un valor; se puede cachear. No hay que revocar tokens uno a uno. | Añade un campo, lógica de validación y gestión de caché. Si se cachea, hay que invalidar la caché al cambiar el rol. |
| **Lista de revocación por `jti`** | Cada token tiene un identificador `jti`. Al cambiar el rol se añade a una lista de revocación (Redis, base de datos, etc.). | Permite revocar tokens concretos de forma inmediata y selectiva. | Introduce estado en el servidor, infraestructura adicional, limpieza de tokens caducados y una consulta por petición. |
| **Tokens opacos o sesión en servidor** | El cliente recibe un identificador opaco; el servidor guarda la sesión y consulta los permisos actuales. | El cambio es inmediato y la revocación es trivial. | Se pierde la principal ventaja del JWT *stateless*; hay que almacenar y limpiar sesiones. |

### Solución propuesta

Para este proyecto utilizaría la **versión de token por usuario**. Es un punto intermedio entre la sencillez del JWT y la necesidad de aplicar los cambios de permisos sin esperar 24 horas:

1. Añadir a `Usuario` un campo `tokenVersion` (o `rolesVersion`).
2. Incluirlo en el JWT al generarlo en `JwtService`, por ejemplo con `.claim("tokenVersion", usuario.getTokenVersion())`.
3. Incrementarlo en `UsuarioService.cambiarRol()` cada vez que se modifique el rol.
4. Validar en `SecurityConfig` que la versión del token coincide con la del usuario actual. Si no coincide, rechazar la petición con `401` y obligar a iniciar sesión de nuevo.
5. Si se quiere evitar una consulta a base de datos por petición, guardar la versión en una caché de corta duración e invalidarla al cambiar el rol.

La ventaja principal es que el cambio se aplica en la siguiente petición sin revocar tokens individualmente. El inconveniente es que sigue siendo necesario consultar la versión en base de datos o en caché, y que hay que mantener ese dato actualizado.

Como alternativa más sencilla para una primera versión, se podría consultar el rol actual en cada petición con una caché de uno a cinco minutos. El cambio se aplicaría casi inmediatamente, a costa de una pequeña ventana de inconsistencia y de una consulta adicional.

## Pruebas

Ejecuta todas las pruebas con:

```bash
./mvnw test
```

Para ejecutar las pruebas del controlador de autenticación y permisos:

```bash
./mvnw -Dtest=AuthControllerTests test
```

La prueba de contexto (`IncidenciasSpringApplicationTests`) inicia Spring Boot y necesita una base de datos de pruebas configurada. Evita ejecutar las pruebas contra una base con datos que no deban modificarse.

Las pruebas de seguridad cubren registro y asignación del rol inicial, BCrypt, emisión y validación del JWT, rutas sin token, tokens inválidos o caducados, propiedad de incidencias y operaciones restringidas por rol.

## Estructura del proyecto

```text
src/
├── main/
│   ├── java/es/iesjuanbosco/incidenciasspring/
│   │   ├── config/       # Configuración de Spring Security
│   │   ├── controller/   # Contrato HTTP y endpoints
│   │   ├── dto/          # Peticiones y respuestas de la API
│   │   ├── entity/       # Entidades JPA y enums
│   │   ├── exception/    # Excepciones de la aplicación
│   │   ├── repository/   # Acceso a datos con Spring Data JPA
│   │   └── service/      # Reglas de negocio, usuarios y JWT
│   └── resources/
│       ├── application.properties
│       └── static/       # HTML, CSS y JavaScript del frontend
└── test/
    └── java/             # Pruebas de API, seguridad y contexto
```

## Decisiones técnicas y problemas resueltos

- **Sin DTO para cambiar el rol:** el endpoint recibe el enum `Usuario.RolUsuario` como parámetro `rol`. Spring convierte y valida el valor, y rechaza valores no admitidos; el controlador completo está protegido para `ADMIN`.
- **Autoría de incidencias:** el cliente no proporciona el autor. El servicio busca al usuario a partir de la identidad autenticada, evitando suplantar a otro usuario mediante el cuerpo de la petición.
- **Acceso a incidencias propias:** las consultas de `USER` usan consultas del repositorio filtradas por el identificador autenticado, tanto para el listado como para la consulta por ID. No se confía en filtros del navegador.
- **Formato del cambio de estado:** el controlador recibe directamente el enum, por lo que el frontend envía `"RESUELTA"` como cadena JSON. Enviar un objeto JSON no coincide con ese contrato.
- **Cambio de rol:** el frontend envía el rol como parámetro de consulta (`?rol=TECNICO`), de acuerdo con el contrato del controlador.
- **Clave JWT persistente:** la firma usa una clave configurada externamente y estable entre reinicios; cambiarla invalida los tokens emitidos con la anterior.
- **Persistencia local:** `ddl-auto=update` facilita el desarrollo conservando datos, pero no sustituye migraciones de esquema en producción.
- **Inicialización de perfiles de prueba:** el registro crea únicamente usuarios `USER`. Para preparar un primer administrador de desarrollo puede asignarse el rol en la base local; después, el administrador puede promover otras cuentas mediante `/usuarios/{id}/rol`. No se debe exponer esta inicialización manual en un entorno público.

## Uso de inteligencia artificial

El proyecto contó con la ayuda de dos asistentes de desarrollo basados en inteligencia artificial generativa.

- **GitHub Copilot**, integrado en el entorno de desarrollo, para analizar el proyecto, proponer e implementar cambios y ayudar a verificar la API y el frontend.
- **OpenAI Codex**, utilizado desde su aplicación de escritorio, para revisar el enunciado y el código, explicar e implementar el registro, el login y la configuración de JWT, diagnosticar un fallo de arranque y generar el frontend.

Las decisiones y los cambios se revisaron con el código y las pruebas del proyecto.

### Principales prompts reales utilizados

Estos prompts reproducen las solicitudes tal como se escribieron durante el proyecto.

#### GitHub Copilot

> Cómo podemos implementar la gestión de usuarios y roles solo por admin sin crear ninguna clase ni DTO?

> He aplicado el cambio en el controlador, modifica tu el frontend

> Ahora, cómo podemos volver consistente el cambio de estado de una incidencia?

> Aplica los cambios necesarios dentro del frontend

> ```text
> Crea al menos dos usuarios básicos, un técnico y un administrador. Para preparar los perfiles iniciales, asigna el primer ROLE_ADMIN directamente en la base de datos de desarrollo y usa después la funcionalidad de administración para asignar el rol de técnico. Comprueba que:
> Sin token, no se puede acceder a rutas protegidas.
> Un usuario puede crear y consultar sus incidencias.
> Ese mismo usuario no ve las incidencias ajenas en su listado ni puede consultarlas cambiando la URL.
> Un técnico puede consultar incidencias de ambos usuarios y cambiar su estado.
> Un usuario básico no puede cambiar el estado.
> Solo un administrador puede eliminar una incidencia.
> Solo un administrador puede consultar usuarios y cambiar sus roles, incluso si otro usuario llama directamente a la API.
> Un token inválido o caducado es rechazado.
> Un token válido sigue funcionando tras reiniciar la aplicación si se mantiene la misma clave de firma.
> El frontend permite realizar las operaciones correspondientes a cada rol y muestra los errores cuando una operación es rechazada.
> ```

#### OpenAI Codex

> Tengo que realizar esta tarea (PDF adjunto) en Spring Boot. Actualmente, estamos aprendiendo a implementar seguridad JWT y sistemas de logins para APIs básicas, por lo que no debo realizar una tarea excesivamente compleja. Quiero que analices el progreso que he realizado de momento en mi proyecto y que me ayudes a definir la estructura y las bases de las funcionalidades que debo implementar antes de comenzar a programar nada más. No quiero que me autogeneres todo el código, quiero entenderlo y que lo vayamos completando juntos.

> Vuelve a analizar el proyecto y dime cómo he de implementar el registro y el login en código

> Tengo que implementar las funcionalidades pedidas dentro de la tarea adjuntada, dentro de mi proyecto IncidenciasSpring. Además, te he adjuntado los apuntes del tema para que me expliques qué debemos hacer y por qué en cada momento. Analiza lo que ya llevo creado dentro del proyecto y explícame todos los procesos que aún debemos implementar. No modifiques código aún, solo adjunta las soluciones y explícalas.

> Vayamos por partes; ya he modificado AuthController y register y login están implementados. Además, he añadido un campo fechaNacimiento tanto a los datos necesarios para el registro como a la entidad Usuario, para poder diferenciar entre LoginRequest y RegisterRequest. Revisa las modificaciones y corrige los errores si los hay, además, crea el agents.md. Una vez hayamos comprobado que todo esté bien, pasemos al apartado referente al JWT.

> El programa no compila; se ha generado este error:

Este prompt iba acompañado de una traza de arranque de Spring que indicaba que faltaba configurar `JWT_SECRET`.

> Explícame todos los cambios que has realizado y por qué

> Genera el frontend del proyecto
