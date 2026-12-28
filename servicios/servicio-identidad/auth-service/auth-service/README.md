# auth-service

Servicio de identidad de Numera. Es el único responsable del registro de usuarios, la autenticación, la emisión y renovación de tokens JWT y la consulta del perfil autenticado. Los demás microservicios confían en los tokens emitidos aquí y los validan con la clave pública.

- **Módulo Maven:** `com.aldo:auth-service`
- **Configuración:** puerto, conexión de MySQL, claves JWT y vigencias de tokens se definen en `application.properties` a partir de `application-example.properties`.

## Responsabilidades

- Registro de usuarios con validación de campos, email único sin distinción de mayúsculas/minúsculas y contraseña cifrada con BCrypt.
- Login con `AuthenticationManager` y emisión de un par de tokens JWT firmados con RS256.
- Renovación del access token a partir de un refresh token válido, con revocación automática si expira o la cuenta está desactivada.
- Cierre de sesión mediante revocación del refresh token.
- Limpieza programada de refresh tokens revocados y expirados (borrado físico tras un periodo de retención).
- Consulta de los datos del usuario autenticado (`/auth/me`).
- Gestión del estado de la cuenta (`ACTIVO`, `DESACTIVADO`) y del rol (`USER`).

## Modelo de datos

El esquema se genera con Hibernate a partir de las entidades:

| Tabla | Descripción |
| --- | --- |
| `usuarios` | `id` (UUID), `nombre`, `apellido`, `email` único, `password` (BCrypt), `rol`, `estado`, `fecha_creacion`, `fecha_actualizacion` |
| `refresh_tokens` | `id` (UUID), `usuario_id`, `token_hash` (SHA-256 único), `fecha_expiracion`, `fecha_revocacion`, `fecha_creacion` |

Solo se almacena el hash SHA-256 del refresh token, nunca el token en claro. Un refresh token está activo mientras `fecha_revocacion` sea nula y no haya expirado. `RefreshTokenLimpiezaScheduler` elimina físicamente las filas revocadas o expiradas cuyas fechas sean anteriores al corte configurado (por defecto, 7 días de retención, diario a las 03:00), conservando los hashes durante la vigencia del token.

## Seguridad y tokens

- Algoritmo **RS256**: `jwt.private-key-path` (PKCS#8, `privada.pem`) firma los tokens y `jwt.public-key-path` (X.509, `publica.pem`) se expone como bean `RSAPublicKey` para validarlos.
- Claims: `iss` (configurable en `jwt.issuer`), `sub=id` del usuario, `roles` (`ROLE_USER`), `type` (`access` o `refresh`), `iat` y `exp`.
- La vigencia de los tokens se configura mediante `jwt.expiration-access-token` y `jwt.expiration-refresh-token` (en milisegundos).
- Las rutas protegidas exigen `Authorization: Bearer <accessToken>` con `type=access`, usuario activo y autoridad `ROLE_USER`; la sesión es stateless y CSRF está deshabilitado.
- `/auth/refresh-token` valida el refresh token y devuelve un **nuevo access token junto al mismo refresh token** (sin rotación). El refresh se revoca al hacer logout, al expirar durante una renovación o al detectar una cuenta desactivada.

## Endpoints

| Método | Ruta | Acceso | Descripción | Respuesta |
| --- | --- | --- | --- | --- |
| `POST` | `/auth/registro` | Público | Crea un usuario con rol `USER` y estado `ACTIVO` | `201` `RegistroResponse` |
| `POST` | `/auth/login` | Público | Autentica y devuelve access + refresh token | `200` `LoginResponse` |
| `POST` | `/auth/refresh-token` | Público | Genera un nuevo access token | `200` `LoginResponse` |
| `POST` | `/auth/logout` | Access token | Revoca el refresh token del usuario | `200` mensaje |
| `GET` | `/auth/me` | Access token | Devuelve el perfil del usuario autenticado | `200` `MeResponse` |

**Cuerpos de solicitud**

- `/auth/registro`: `nombre`, `apellido`, `email`, `password` (entre 6 y 255 caracteres).
- `/auth/login`: `email`, `password`.
- `/auth/refresh-token` y `/auth/logout`: `refreshToken`.

**Respuestas**

- `RegistroResponse`: `nombre`, `apellido`, `email`, `rol`.
- `LoginResponse`: `accessToken`, `refreshToken`.
- `MeResponse`: `id`, `nombre`, `email`, `estado`, `rol`.

## Manejo de errores

Todas las respuestas de error usan `ApiError` (`status`, `message`, `timestamp`, `errors`) generado por `GlobalExceptionHandler`, `CustomAuthenticationEntryPoint` y `CustomAccessDeniedHandler`:

| Código | Situación |
| --- | --- |
| `400` | Error de validación de campos |
| `401` | Credenciales incorrectas, refresh token no encontrado/expirado/no válido o falta de autenticación |
| `403` | Cuenta desactivada o acceso denegado |
| `409` | Email ya registrado o conflicto de integridad de datos |
| `500` | Error interno no controlado |

## Configuración

`src/main/resources/application.properties` no se versiona; usar `application-example.properties` como plantilla. Los valores pueden sobrescribirse con variables de entorno de Spring Boot (`SPRING_DATASOURCE_URL`, `JWT_ISSUER`, ...).

| Propiedad | Descripción |
| --- | --- |
| `server.port` | Puerto HTTP |
| `spring.datasource.url` | JDBC de MySQL |
| `spring.datasource.username` / `password` | Credenciales MySQL |
| `spring.jpa.hibernate.ddl-auto` | Generación de esquema |
| `jwt.private-key-path` | Ruta de la clave privada PKCS#8 (solo este servicio) |
| `jwt.public-key-path` | Ruta de la clave pública X.509 |
| `jwt.issuer` | Issuer esperado de los JWT |
| `jwt.expiration-access-token` | Vigencia del access token (ms) |
| `jwt.expiration-refresh-token` | Vigencia del refresh token (ms) |
| `refresh-token.limpieza.cron` | Cron de limpieza de refresh tokens revocados y expirados (`0 0 3 * * *`) |
| `refresh-token.limpieza.retencion-dias` | Días de retención antes de eliminar físicamente los tokens (`7`) |

## Ejecución

1. Crear en MySQL la base de datos indicada en `spring.datasource.url`.
2. Generar las claves RSA si no existen:

   ```bash
   openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out privada.pem
   openssl rsa -in privada.pem -pubout -out publica.pem
   ```

3. Copiar `application-example.properties` a `application.properties` y configurar la conexión y las rutas de las claves.
4. Ejecutar `./mvnw spring-boot:run` (o `.\mvnw.cmd spring-boot:run` en Windows).

## Estado

Implementado. No incluye migraciones de esquema. Incluye pruebas unitarias de servicio y de controlador (MockMvc) con happy/error paths (`AuthServiceImplTest`, `AuthControllerTest`).
