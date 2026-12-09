
# Numera

Numera es una plataforma de finanzas personales que permite centralizar y organizar los ingresos, gastos, cuentas financieras, presupuestos y metas de ahorro de un usuario.

## Arquitectura

El sistema está construido utilizando una arquitectura de microservicios.

### Servicios

- Servicio de identidad: gestión de usuarios y autenticación.
- Servicio de finanzas: cuentas, ingresos, gastos, transferencias y movimientos.
- Servicio de planificación: presupuestos y metas de ahorro.
- Servicio de analítica: reportes e indicadores financieros.

### Infraestructura

- API Gateway: punto de entrada para las solicitudes del frontend.
- Eureka Server: descubrimiento de servicios.
- MySQL: persistencia de datos independiente por servicio.
- RabbitMQ: comunicación asíncrona mediante eventos.

## Tecnologías

- Java 21
- Spring Boot
- Spring Security
- Spring Cloud
- Spring Data JPA
- MySQL
- RabbitMQ

## Estado del proyecto

En desarrollo.