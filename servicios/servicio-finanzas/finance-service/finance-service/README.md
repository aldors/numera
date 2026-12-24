# finance-service

Servicio de finanzas de Numera. Gestiona las cuentas, categorías, movimientos e historial de cambios de cada usuario, aplicando las reglas de negocio sobre saldos, deudas y límites de crédito.

- **Módulo Maven:** `com.aldo:finance-service`
- **Configuración:** puerto, conexión de MySQL y clave pública JWT se definen en `application.properties` a partir de `application-example.properties`.
- **Dependencia de identidad:** no emite tokens; valida los JWT RS256 emitidos por `auth-service` con la clave pública configurada en `jwt.public-key-path` y el issuer definido en `jwt.issuer`.

## Responsabilidades

- **Cuentas:** CRUD de cuentas de efectivo, débito, ahorro y crédito, con eliminación lógica (`fecha_eliminacion`).
- **Categorías:** categorías predeterminadas (compartidas, `usuario_id=NULL`, solo lectura) y categorías personalizadas por usuario.
- **Movimientos:** creación, consulta, edición y eliminación lógica de ingresos, gastos y transferencias, recalculando el saldo o la deuda de las cuentas implicadas y revirtiendo el efecto al editar o eliminar.
- **Historial de cambios:** auditoría automática de creación, edición y eliminación de cuentas, categorías y movimientos con instantáneas JSON de los datos anteriores y nuevos.
- **Aislamiento por usuario:** todas las consultas y operaciones se acotan al `usuario_id` extraído del JWT (`CurrentUserService`).

## Modelo de datos

El esquema se genera con Hibernate a partir de las entidades:

| Tabla | Descripción |
| --- | --- |
| `cuentas` | `id`, `usuario_id`, `nombre`, `tipo`, `saldo_inicial`, `saldo_actual`, `limite_credito`, `deuda_actual`, `fecha_creacion`, `fecha_actualizacion`, `fecha_eliminacion` |
| `categorias` | `id`, `usuario_id` (nulo en predeterminadas), `nombre`, `tipo`, `predeterminada` |
| `movimientos` | `id`, `cuenta_id`, `cuenta_destino_id`, `categoria_id`, `tipo`, `monto`, `descripcion`, `fecha_movimiento`, `fecha_creacion`, `fecha_actualizacion`, `fecha_eliminacion` |
| `historial_cambios` | `id`, `usuario_id`, `entidad`, `entidad_id`, `operacion`, `datos_anteriores` (JSON), `datos_nuevos` (JSON), `fecha_cambio` |

Enums: `TipoCuenta` (`EFECTIVO`, `DEBITO`, `AHORRO`, `CREDITO`), `TipoCategoria` (`INGRESO`, `GASTO`), `TipoMovimiento` (`INGRESO`, `GASTO`, `TRANSFERENCIA`), `TipoEntidadHistorial` (`CUENTA`, `MOVIMIENTO`, `CATEGORIA`) y `TipoOperacionHistorial` (`CREACION`, `EDICION`, `ELIMINACION`).

## Reglas de negocio

**Cuentas**

- Los importes no pueden ser negativos ni tener más de dos decimales.
- Cuentas `CREDITO`: requieren `limiteCredito > 0`, `0 <= deudaActual <= limiteCredito` y saldo inicial/actual en `0`; `disponible = limiteCredito - deudaActual`.
- Resto de tipos: `saldoInicial >= 0` y no admiten `limiteCredito` ni `deudaActual`; `disponible = saldoActual`.
- No se puede eliminar una cuenta que tenga movimientos asociados; la eliminación es lógica.

**Categorías**

- El nombre es único sin distinción de mayúsculas/minúsculas entre las categorías disponibles para el usuario (predeterminadas + propias).
- Las categorías predeterminadas no se pueden editar ni eliminar.
- No se puede eliminar una categoría con movimientos asociados.

**Movimientos**

- `INGRESO` / `GASTO`: requieren `categoriaId` coherente con `TipoCategoria` y no permiten `cuentaDestinoId`.
- `TRANSFERENCIA`: requiere `cuentaDestinoId` distinta de la cuenta origen, no permite `categoriaId` y la cuenta origen no puede ser `CREDITO`.
- `monto > 0` con un máximo de dos decimales.
- Ingreso: suma a `saldoActual` o reduce `deudaActual` en cuentas de crédito (si el monto supera la deuda, `DeudaInsuficienteException`).
- Gasto: descuenta `saldoActual` (sin permitir saldo negativo, `SaldoInsuficienteException`) o incrementa `deudaActual` en cuentas de crédito (sin superar `limiteCredito`, `LimiteCreditoExcedidoException`).
- Transferencia: descuenta el monto del origen y, en el destino, abona el saldo o reduce la deuda si es una cuenta de crédito.
- Al editar o eliminar un movimiento se revierte primero su efecto anterior sobre las cuentas.

**Historial**

- Se registra automáticamente un `HistorialCambio` en cada creación, edición o eliminación de cuentas, categorías y movimientos, con los datos anteriores y nuevos serializados a JSON y ordenado por `fecha_cambio` descendente.

## Seguridad

Todas las rutas requieren `Authorization: Bearer <accessToken>` con firma RS256, `iss` configurable en `jwt.issuer`, `type=access` y autoridad `ROLE_USER`. La sesión es stateless y CSRF está deshabilitado. El `sub` del token se usa como `usuario_id` para acotar datos y operaciones.

## Endpoints

| Método | Ruta | Descripción | Respuesta |
| --- | --- | --- | --- |
| `POST` | `/cuentas` | Crear cuenta | `201` `CuentaResponse` |
| `GET` | `/cuentas` | Listar cuentas del usuario | `200` `List<CuentaResponse>` |
| `GET` | `/cuentas/{cuentaId}` | Obtener cuenta | `200` `CuentaResponse` |
| `PUT` | `/cuentas/{cuentaId}` | Actualizar cuenta | `200` `CuentaResponse` |
| `DELETE` | `/cuentas/{cuentaId}` | Eliminar cuenta (lógica) | `204` |
| `POST` | `/categorias` | Crear categoría personalizada | `201` `CategoriaResponse` |
| `GET` | `/categorias` | Listar categorías disponibles | `200` `List<CategoriaResponse>` |
| `GET` | `/categorias/{categoriaId}` | Obtener categoría | `200` `CategoriaResponse` |
| `PUT` | `/categorias/{categoriaId}` | Actualizar categoría personalizada | `200` `CategoriaResponse` |
| `DELETE` | `/categorias/{categoriaId}` | Eliminar categoría personalizada | `204` |
| `POST` | `/movimientos` | Crear movimiento y aplicar efecto | `201` `MovimientoResponse` |
| `GET` | `/movimientos` | Listar movimientos del usuario | `200` `List<MovimientoResponse>` |
| `GET` | `/movimientos/{movimientoId}` | Obtener movimiento | `200` `MovimientoResponse` |
| `PUT` | `/movimientos/{movimientoId}` | Actualizar movimiento (revierte y reaplica) | `200` `MovimientoResponse` |
| `DELETE` | `/movimientos/{movimientoId}` | Eliminar movimiento (revierte y borra lógicamente) | `204` |
| `GET` | `/historial` | Listar todo el historial del usuario | `200` `List<HistorialCambioResponse>` |
| `GET` | `/historial/{entidad}/{entidadId}` | Listar historial de una entidad (`CUENTA`, `MOVIMIENTO`, `CATEGORIA`) | `200` `List<HistorialCambioResponse>` |

## Manejo de errores

Respuestas uniformes `ApiError` (`status`, `message`, `timestamp`, `errors`) gestionadas por `GlobalExceptionHandler` y los handlers de seguridad:

| Código | Situación |
| --- | --- |
| `400` | Validación de campos o datos de cuenta/movimiento inválidos |
| `401` / `403` | Falta de autenticación, token inválido o permisos insuficientes (incluye modificar categorías predeterminadas) |
| `404` | Cuenta o categoría no encontrada |
| `409` | Saldo insuficiente, deuda insuficiente, límite de crédito excedido, categoría duplicada o recurso con movimientos asociados |
| `500` | Error interno no controlado |

## Configuración

Copiar `src/main/resources/application-example.properties` a `application.properties` (ignorada por Git); admite sobreescritura mediante variables de entorno (`SPRING_DATASOURCE_URL`, `JWT_PUBLIC_KEY_PATH`, ...).

| Propiedad | Descripción |
| --- | --- |
| `server.port` | Puerto HTTP |
| `spring.datasource.url` | JDBC de MySQL |
| `spring.datasource.username` / `password` | Credenciales MySQL |
| `spring.jpa.hibernate.ddl-auto` | Generación de esquema |
| `jwt.public-key-path` | Ruta de la clave pública X.509 de `auth-service` |
| `jwt.issuer` | Issuer esperado de los JWT |

## Ejecución

1. Crear en MySQL la base de datos indicada en `spring.datasource.url` y disponer de la clave pública configurada en `jwt.public-key-path` (generada por `auth-service`).
2. Copiar `application-example.properties` a `application.properties` y configurar la conexión y la clave pública.
3. Arrancar `auth-service` primero y luego ejecutar `./mvnw spring-boot:run` (o `.\mvnw.cmd spring-boot:run` en Windows).

## Estado

Implementado. No incluye migraciones de esquema ni pruebas unitarias/de integración más allá del `contextLoads` generado por Spring Initializr; las categorías predeterminadas deben precargarse externamente.
