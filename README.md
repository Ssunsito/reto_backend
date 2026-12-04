# Plataforma Bancaria — Arquitectura de Microservicios (Java 21 + Spring Boot 3)

**Autor**: Santiago Pila

Solución backend basada en microservicios desacoplados para la gestión de **Clientes**, **Cuentas Bancarias**, **Movimientos Transaccionales** y **Reportes de Estado de Cuenta**, con comunicación asíncrona orientada a eventos, pruebas automatizadas y despliegue completo en contenedores Docker.

---

## 1. Arquitectura General

```text
                        ┌─────────────────────────────┐
  Cliente / Postman ──► │  Nginx API Gateway (:8080)  │
                        └──────┬───────────────┬──────┘
                               │               │
         /api/clientes         ▼               ▼  /api/cuentas, /api/movimientos, /api/reportes
                    ┌──────────────────┐ ┌──────────────────┐
                    │   ms-clientes    │ │    ms-cuentas    │
                    │  Spring Boot 3   │ │  Spring Boot 3   │
                    │     (:8081)      │ │     (:8082)      │
                    └────────┬─────────┘ └───────▲──────────┘
                             │                   │
             Evento Post-Commit          Consumo Idempotente + DLQ
                             │                   │
                             └──► RabbitMQ ──────┘
                                (Topic Exchange)
                                 │            │
                    ┌────────────▼──┐      ┌──▼─────────────┐
                    │  PostgreSQL   │      │  PostgreSQL    │
                    │ (db_clientes) │      │  (db_cuentas)  │
                    └───────────────┘      └────────────────┘

```
## 2. Stack Tecnológico

- **Lenguaje:** Java 21 LTS (con Virtual Threads habilitados).
- **Framework:** Spring Boot 3.4.2 (Web, Data JPA, Validation, AMQP, Actuator).
- **Base de Datos:** PostgreSQL 16 (patrón Database-per-Service: `db_clientes` y `db_cuentas`).
- **Mensajería Asíncrona:** RabbitMQ 3.13 (Topic Exchange, reintentos con backoff y Dead Letter Queue).
- **Mapeo y Seguridad:** MapStruct 1.6.3, Lombok, BCrypt (`spring-security-crypto`).
- **Documentación:** OpenAPI 3 / Swagger UI.
- **Pruebas:** JUnit 5, Mockito, MockMvc, Awaitility y Testcontainers.
- **Contenedores:** Docker (builds multi-stage con usuario no-root), Docker Compose y Nginx 1.27.

---

## 2. Decisiones de Diseño 

### Rendimiento
- **Java 21 Virtual Threads (`spring.threads.virtual.enabled=true`):** Permite manejar miles de operaciones I/O concurrentes (consultas PostgreSQL y mensajería AMQP) sin bloquear hilos del sistema operativo ni requerir programación reactiva compleja.
- **MapStruct en tiempo de compilación:** Elimina la reflexión en el mapeo Entidad ↔ DTO.
- **Índices y consultas optimizadas:** Índices en `movimiento(cuenta_id, fecha DESC)`, `cuenta(cliente_id)` y uso de `JOIN FETCH` / `@EntityGraph` para evitar el problema de consultas N+1 en listados y reportes.
- **HikariCP y `open-in-view: false`:** Libera las conexiones de base de datos antes de serializar las respuestas JSON.

### Escalabilidad
- **Desacoplamiento total (Database-per-Service + CQRS ligero):** `ms-cuentas` no realiza llamadas HTTP síncronas a `ms-clientes`. Mantiene una proyección local (`cliente_replica`) sincronizada por eventos, permitiendo que ambos servicios escalen horizontalmente de forma independiente.
- **Stateless APIs + API Gateway:** Ningún microservicio guarda estado de sesión en memoria; el enrutamiento tras Nginx permite añadir múltiples réplicas detrás del proxy sin configuración adicional.

### Resiliencia e Integridad Transaccional
- **Consistencia Transaccional Post-Commit (`@TransactionalEventListener(AFTER_COMMIT)`):** Un evento de creación/actualización/eliminación de cliente solo se publica en RabbitMQ después de que PostgreSQL confirma la transacción.
- **Idempotencia en Consumidores (`processed_event`):** Si RabbitMQ entrega un mensaje duplicado ante un fallo de red, `ms-cuentas` verifica el `eventId` y evita reprocesarlo.
- **Reintentos y Dead Letter Queue (DLQ):** Ante fallos transitorios al consumir mensajes, Spring AMQP reintenta 3 veces con backoff exponencial (`1s → 2s → 4s`) antes de derivar el mensaje a `banco.cuentas.clientes.dlq` para inspección.
- **Control de Concurrencia Financiera (`PESSIMISTIC_WRITE` + `@Version`):** Al registrar, editar o revertir movimientos, se bloquea la fila de la cuenta (`SELECT ... FOR UPDATE`) garantizando que dos retiros simultáneos nunca produzcan saldos negativos ni condiciones de carrera.
- **Precisión Monetaria:** Uso estricto de `BigDecimal` / `NUMERIC(15,2)`.
- **Manejo Global de Excepciones:** `@RestControllerAdvice` con respuestas estándar RFC 9457 (`ProblemDetail`), retornando `HTTP 422` con el mensaje `"Saldo no disponible"` cuando un retiro excede el saldo.

---

## 3. Despliegue y Ejecución con Docker

### Prerrequisitos
- Docker y Docker Compose v2.

### Pasos para levantar la solución completa
1. Clonar el repositorio y ubicarse en la raíz.
2. Copiar el archivo de variables de entorno:
   ```bash
   cp .env.example .env
   ```
   *(En Windows PowerShell: `Copy-Item .env.example .env`)*
3. Construir e iniciar todos los contenedores:
   ```bash
   docker compose up -d --build
   ```
4. Verificar que los 5 servicios estén saludables (`healthy`):
   ```bash
   docker compose ps
   ```

### Puntos de Acceso
- **API Gateway (Punto único):** `http://localhost:8080/api/...`
- **Swagger UI `ms-clientes`:** `http://localhost:8081/swagger-ui.html`
- **Swagger UI `ms-cuentas`:** `http://localhost:8082/swagger-ui.html`
- **RabbitMQ Management:** `http://localhost:15672` (usuario/clave en `.env`)

---

## 4. Endpoints Principales (vía Gateway `:8080`)

| Recurso | Métodos soportados | Descripción |
| :--- | :--- | :--- |
| `/api/clientes` | `GET`, `POST`, `PUT`, `PATCH`, `DELETE` | CRUD de Persona/Cliente (contraseñas con BCrypt) |
| `/api/cuentas` | `GET`, `POST`, `PUT`, `PATCH`, `DELETE` | CRUD de Cuentas Bancarias |
| `/api/movimientos` | `GET`, `POST`, `PUT`, `PATCH`, `DELETE` | Registro y ajuste transaccional de saldos |
| `/api/reportes?fecha=YYYY-MM-DD,YYYY-MM-DD&clienteId=CLI-002` | `GET` | Estado de cuenta en formato JSON |

---

## 5. Ejecución de Pruebas Automatizadas

Requiere JDK 21, Maven 3.9+ y Docker activo (para Testcontainers):

```bash
cd ms-clientes && mvn clean test
cd ../ms-cuentas && mvn clean test
```

- **`ms-clientes`:** Prueba unitaria de dominio `Cliente` (`ClienteTest`), pruebas de servicio con Mockito, pruebas `@WebMvcTest` y prueba de integración con PostgreSQL + RabbitMQ en Testcontainers.
- **`ms-cuentas`:** Pruebas unitarias de lógica financiera y `"Saldo no disponible"`, pruebas `@WebMvcTest` y prueba de integración E2E (RabbitMQ → Proyección → Cuenta → Movimientos → Reporte).

---

## 6. Validación con Postman

1. Importar el archivo `postman/Banco-Microservicios.postman_collection.json`.
2. Ejecutar la carpeta `01 - Flujo E2E Automatizado` (Runner) con un delay de `500 ms` para validar automáticamente todo el ciclo de vida sobre `http://localhost:8080`.

### Resultados
- Los resultados de la colección Postman exportados en formato JSON se encuentran en `/results/`.
- Consulta los archivos de esa carpeta para revisar los resultados obtenidos en cada ejecución.
