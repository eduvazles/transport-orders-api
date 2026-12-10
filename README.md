# Gestion de Ordenes API

API REST en Java 17 y Spring Boot para la gestion de ordenes de transporte, conductores y archivos adjuntos

# Stack Tecnologico

Java 17 / Spring Boot
Spring Web, JPA, JWT
PostgreSQL
OpenAPI / Swagger UI
Logback
JUnit 5 y Mockito
Docker

# Levatar con Docker

```bash
docker compose up --build
```

La API responde en `http://localhost:8080` y la documentacion OpenAPI en `http://localhost:8080/swagger-ui.html`.

# Ejecucion local

Requiere Java 17, Maven y PostgreSQL con la base de datos `transport_db`.

```bash
mvn spring-boot:run
```

Variables de entorno configurables:

- `SERVER_PORT` (`8080`)
- `DB_URL` (`jdbc:postgresql://localhost:5432/transport_db`)
- `DB_USERNAME` (`postgres`)
- `DB_PASSWORD` (`postgres`)
- `JWT_SECRET`
- `JWT_EXPIRATION_MS` (`3600000`)
- `APP_USERNAME` (`admin`)
- `APP_PASSWORD` (`admin123`)
- `UPLOAD_DIR` (`./uploads`)

# Pruebas

```bash
mvn test
```

# Endpoints

En primer lugar obtener token en  `POST /api/auth/login` con `{"username": "admin", "password": "admin123"}` y enviarlo despues en el header `Authorization: Bearer <token>`.

## Conductores
- `POST /api/drivers` - Registrar conductor
- `GET /api/drivers/active` - conductores activos

# Ordenes y asignaciones
- `POST /api/orders` - Crear orden
- `GET /api/orders/{id}` - Consultar orden por ID
- `GET /api/orders` - Listar ordenes (Opcionales: `status`, `date`, `origin`, `destination`)
- `PATCH /api/orders/{id}/status` - Cambiar estado (`CREATED` -> `IN_TRANSIT` | `CANCELLED`, `IN_TRANSIT` -> `DELIVERED` | `CANCELLED`)
- `POST /api/orders/{id}/assign` - Asignar conductor activo a una orden en `CREATED`
- `POST /api/orders/{id}/assignment/document` - Subir archivo PDF (`multipart/form-data`, campo `file`)
- `POST /api/orders/{id}/assignment/image` - Subir imagen `.png` o `.jpg` (`multipart/form-data`, campo `file`)
