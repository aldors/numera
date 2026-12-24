# Numera

Numera es una plataforma de finanzas personales basada en microservicios que permite centralizar y organizar cuentas, ingresos, gastos, transferencias, categorías, presupuestos y metas de ahorro de cada usuario.

## Arquitectura

Cada servicio es una aplicación Spring Boot independiente con su propia base de datos MySQL y su propio ciclo de despliegue. La identidad se gestiona de forma centralizada en `auth-service` mediante tokens JWT asimétricos (RS256): ese servicio firma los tokens con la clave privada y el resto de servicios los validan únicamente con la clave pública.

### Servicios

| Servicio | Módulo | Estado | Responsabilidades |
| --- | --- | --- | --- |
| Identidad | `servicios/servicio-identidad/auth-service/auth-service` | Implementado | Registro, login, refresh/logout, perfil y emisión de JWT |
| Finanzas | `servicios/servicio-finanzas/finance-service/finance-service` | Implementado | Cuentas, categorías, movimientos e historial de cambios |
| Planificación | `servicios/servicio-planificacion` | Planificado | Presupuestos y metas de ahorro |
| Analítica | `servicios/servicio-analitica` | Planificado | Reportes e indicadores financieros |

Los README de [`auth-service`](servicios/servicio-identidad/auth-service/auth-service/README.md) y [`finance-service`](servicios/servicio-finanzas/finance-service/finance-service/README.md) documentan en detalle sus endpoints, reglas de negocio y configuración.

### Infraestructura

| Componente | Directorio | Estado | Función prevista |
| --- | --- | --- | --- |
| API Gateway | `gateway/api-gateway` | Planificado | Punto de entrada único para el frontend y enrutamiento a servicios |
| Eureka Server | `discovery/eureka-server` | Planificado | Descubrimiento de servicios |
| MySQL | — | En uso | Persistencia independiente por servicio |
| RabbitMQ | — | Planificado | Comunicación asíncrona mediante eventos |

Actualmente los servicios se ejecutan de forma autónoma; los componentes marcados como planificados aún no tienen implementación en el repositorio.

## Estructura del repositorio

```text
numera/
├── README.md
├── servicios/
│   ├── servicio-identidad/auth-service/auth-service/   # Maven (Spring Boot)
│   ├── servicio-finanzas/finance-service/finance-service/
│   ├── servicio-planificacion/                         # Planificado
│   └── servicio-analitica/                             # Planificado
├── gateway/api-gateway/                                # Planificado
├── discovery/eureka-server/                            # Planificado
├── docs/                                               # Arquitectura, contratos-api y eventos
└── infrastructure/                                     # Planificado
```

## Tecnologías

- Java 21 y Maven Wrapper (`mvnw`)
- Spring Boot 4.2
- Spring Web MVC, Spring Security, Spring Data JPA y Bean Validation
- MySQL (MySQL Connector/J) y Hibernate
- JJWT 0.12.6 (firma y validación RS256) y Lombok

Previsto para la infraestructura: Spring Cloud Gateway, Eureka y RabbitMQ.

## Convenciones

- Paquete base `com.aldo.<servicio>` con capas `controller`, `dto`/`dtos`, `entity`, `enums`, `exception`, `mapper`, `repository`, `security`, `service` y `configuracion`.
- Nomenclatura de DTOs, excepciones, enums, mensajes y rutas en español.
- Respuestas de error uniformes mediante `ApiError` (`status`, `message`, `timestamp`, `errors`) y `GlobalExceptionHandler`.
- Cada servicio incluye `application-example.properties` como plantilla; `application.properties` se ignora en Git y debe crearse localmente.
- El esquema de datos lo genera Hibernate a partir de las entidades; aún no hay migraciones Flyway/Liquibase.

## Puesta en marcha

Requisitos: Java 21, MySQL y un par de claves RSA en formato PEM.

1. Crear las bases de datos indicadas en la configuración de cada servicio.
2. Generar las claves si no existen y ubicarlas en las rutas configuradas con `jwt.private-key-path` y `jwt.public-key-path`:

   ```bash
   openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out privada.pem
   openssl rsa -in privada.pem -pubout -out publica.pem
   ```

3. En cada servicio, copiar `src/main/resources/application-example.properties` a `application.properties` y completar puerto, conexión de MySQL, rutas de claves e issuer de JWT según tu entorno.
4. Arrancar primero `auth-service` y después `finance-service`:

   ```bash
   ./mvnw spring-boot:run
   ```

   En Windows: `.\mvnw.cmd spring-boot:run`.

## Estado del proyecto

En desarrollo: identidad y finanzas están implementados; planificación, analítica, gateway, descubrimiento y mensajería asíncrona están pendientes.
