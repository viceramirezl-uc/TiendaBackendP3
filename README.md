# TiendaBackendP3 · Norbert Makeup API

Backend REST de la tienda de maquillaje **Norbert Makeup** (Evaluación Parcial 3 – Fullstack II). Autenticación JWT stateless, autorización por roles, documentación Swagger y base de datos PostgreSQL.

| Recurso | URL |
|---|---|
| API en producción (Render) | https://tiendabackendp3.onrender.com |
| Swagger UI | https://tiendabackendp3.onrender.com/swagger-ui/index.html |
| OpenAPI JSON | https://tiendabackendp3.onrender.com/v3/api-docs |

> El plan gratuito de Render se duerme por inactividad: la primera petición puede tardar ~50 segundos.

## Tecnologías

- Java 21 · Spring Boot 3.5.15 (Web, Security, Data JPA, Validation)
- JWT con JJWT 0.12.6 · contraseñas con BCrypt
- PostgreSQL (Supabase) · H2 en memoria para los tests
- springdoc-openapi 2.8.6 (Swagger UI)
- Lombok · Maven · Docker (despliegue en Render)

## Arquitectura

Arquitectura en capas bajo el paquete `com.norbert.tienda`:

```
Cliente (frontend / Swagger)
        │  HTTP + JWT (Authorization: Bearer ...)
        ▼
 security/    JwtAuthenticationFilter → SecurityConfig (rutas y roles, CORS)
        ▼
 controller/  Endpoints REST, validación (@Valid) y anotaciones Swagger
        ▼
 service/     Lógica de negocio (stock, estados de boleta, reglas de roles, métricas)
        ▼
 repository/  Spring Data JPA
        ▼
 model/       Entidades JPA  ──►  PostgreSQL
```

| Paquete | Responsabilidad |
|---|---|
| `config` | `OpenApiConfig` (Swagger + esquema Bearer) y `DataSeeder` (datos demo idempotentes) |
| `controller` | `AuthController`, `UsuarioController`, `CategoriaController`, `ProductoController`, `BoletaController`, `DashboardController` |
| `dto` | Records y DTOs de request/response por módulo (`auth`, `usuario`, `categoria`, `producto`, `boleta`, `dashboard` con `DashboardResumenDto`) |
| `exception` | Excepciones de negocio y `GlobalExceptionHandler` que devuelve siempre un `ErrorResponse` JSON |
| `model` | Entidades y enums (`Rol`, `EstadoBoleta`) |
| `repository` | Repositorios JPA (incluye consultas agregadas `COUNT`/`SUM` para el módulo Dashboard) |
| `security` | Filtro JWT, `JwtService`, `SecurityConfig`, manejadores de 401 y 403 |
| `service` | Servicios de cada módulo (`AuthService`, `UsuarioService`, `CategoriaService`, `ProductoService`, `BoletaService`, `DashboardService`) |

### Formato de error (todas las respuestas 4xx/5xx)

```json
{
  "timestamp": "2026-11-28T15:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Error de validacion en los datos enviados",
  "path": "/api/v1/productos",
  "validationErrors": { "nombre": "El nombre del producto es obligatorio" }
}
```

`validationErrors` solo aparece en errores de validación (400).

## Modelo de datos (5 tablas)

```
usuario 1───* boleta 1───* detalle_boleta *───1 producto *───1 categoria
```

### `usuario`
| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK, autoincremental |
| run | VARCHAR(20) | único, opcional |
| nombre | VARCHAR(100) | obligatorio |
| apellido | VARCHAR(100) | obligatorio |
| correo | VARCHAR(150) | único, obligatorio |
| contrasena | VARCHAR(255) | obligatorio (BCrypt) |
| direccion | VARCHAR(255) | opcional |
| rol | VARCHAR(30) | `ADMINISTRADOR`, `VENDEDOR`, `CLIENTE` |
| activo | BOOLEAN | por defecto `true` |
| fecha_creacion | TIMESTAMP | automática |

### `categoria`
| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| nombre | VARCHAR(100) | único, obligatorio |
| descripcion | VARCHAR(255) | opcional |
| activa | BOOLEAN | por defecto `true` |

### `producto`
| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| nombre | VARCHAR(150) | obligatorio |
| marca | VARCHAR(100) | obligatorio |
| descripcion | VARCHAR(500) | opcional |
| precio | DECIMAL(12,2) | obligatorio, ≥ 0.01 |
| stock | INTEGER | por defecto 0, no negativo |
| imagen_url | VARCHAR(500) | opcional |
| activo | BOOLEAN | por defecto `true` |
| categoria_id | BIGINT | FK → `categoria.id`, obligatorio |

### `boleta`
| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| numero_boleta | VARCHAR(40) | único (`BOL-AAAAMMDD-XXXXXXXX`) |
| usuario_id | BIGINT | FK → `usuario.id`, obligatorio |
| fecha_emision | TIMESTAMP | automática |
| total | DECIMAL(12,2) | obligatorio |
| estado | VARCHAR(30) | `PENDIENTE`, `PAGADA`, `ENVIADA`, `ENTREGADA`, `CANCELADA` |
| nombre_cliente, apellidos_cliente, correo_cliente | VARCHAR | datos del comprador |
| calle, departamento, region, comuna, indicaciones | VARCHAR | datos de despacho |

### `detalle_boleta`
| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| boleta_id | BIGINT | FK → `boleta.id`, obligatorio |
| producto_id | BIGINT | FK → `producto.id`, obligatorio |
| cantidad | INTEGER | obligatorio, ≥ 1 |
| precio_unitario | DECIMAL(12,2) | precio del producto al momento de la compra |
| subtotal | DECIMAL(12,2) | `precio_unitario × cantidad` |

## Credenciales demo

El `DataSeeder` crea estos usuarios al iniciar (solo si no existen):

| Rol | Correo | Contraseña |
|---|---|---|
| ADMINISTRADOR | `admin@norbert.cl` | `Admin123!` |
| VENDEDOR | `vendedor@norbert.cl` | `Vendedor123!` |
| CLIENTE | `cliente@norbert.cl` | `Cliente123!` |

También carga 5 categorías (Rostro, Labios, Ojos, Accesorios, Cejas) y 12 productos de ejemplo.
> Solo para demostración. No usar estas credenciales en un entorno real.

### Cómo probar en Swagger
1. Abrir `POST /api/v1/auth/login` → *Try it out* → usar uno de los usuarios demo.
2. Copiar el valor de `token` de la respuesta.
3. Botón **Authorize** (arriba a la derecha) → pegar el token → *Authorize*.

## Roles y permisos

| Endpoint | Público | CLIENTE | VENDEDOR | ADMINISTRADOR |
|---|:-:|:-:|:-:|:-:|
| Registro, login, ver productos y categorías | ✅ | ✅ | ✅ | ✅ |
| Perfil, refresh, crear boleta, ver mis boletas | | ✅ | ✅ | ✅ |
| Ver una boleta por id | | solo las suyas | ✅ | ✅ |
| Listar todas las boletas | | | ✅ | ✅ |
| Cambiar estado / eliminar boleta | | | | ✅ |
| CRUD de productos y categorías | | | | ✅ |
| CRUD de usuarios | | | | ✅ |
| Resumen de métricas del dashboard | | | | ✅ |

## Endpoints (26)

| # | Método | Ruta | Acceso |
|---|---|---|---|
| 1 | POST | `/api/v1/auth/register` | Público |
| 2 | POST | `/api/v1/auth/login` | Público |
| 3 | GET | `/api/v1/auth/me` | Autenticado |
| 4 | POST | `/api/v1/auth/refresh` | Autenticado |
| 5 | GET | `/api/v1/categorias` | Público |
| 6 | GET | `/api/v1/categorias/{id}` | Público |
| 7 | POST | `/api/v1/categorias` | ADMINISTRADOR |
| 8 | PUT | `/api/v1/categorias/{id}` | ADMINISTRADOR |
| 9 | DELETE | `/api/v1/categorias/{id}` | ADMINISTRADOR |
| 10 | GET | `/api/v1/productos` | Público |
| 11 | GET | `/api/v1/productos/{id}` | Público |
| 12 | POST | `/api/v1/productos` | ADMINISTRADOR |
| 13 | PUT | `/api/v1/productos/{id}` | ADMINISTRADOR |
| 14 | DELETE | `/api/v1/productos/{id}` | ADMINISTRADOR |
| 15 | POST | `/api/v1/boletas` | Autenticado |
| 16 | GET | `/api/v1/boletas/mis-boletas` | Autenticado |
| 17 | GET | `/api/v1/boletas` | ADMINISTRADOR, VENDEDOR |
| 18 | GET | `/api/v1/boletas/{id}` | Autenticado (CLIENTE solo las suyas) |
| 19 | PATCH | `/api/v1/boletas/{id}/estado` | ADMINISTRADOR |
| 20 | DELETE | `/api/v1/boletas/{id}` | ADMINISTRADOR |
| 21 | GET | `/api/v1/usuarios` | ADMINISTRADOR |
| 22 | GET | `/api/v1/usuarios/{id}` | ADMINISTRADOR |
| 23 | POST | `/api/v1/usuarios` | ADMINISTRADOR |
| 24 | PUT | `/api/v1/usuarios/{id}` | ADMINISTRADOR |
| 25 | DELETE | `/api/v1/usuarios/{id}` | ADMINISTRADOR |
| 26 | GET | `/api/v1/dashboard/resumen` | ADMINISTRADOR |

Filtros opcionales: `GET /api/v1/productos?categoriaId=&buscar=&soloActivos=`, `GET /api/v1/categorias?soloActivas=`, `GET /api/v1/boletas?estado=`.

### Códigos de respuesta

| Código | Significado |
|---|---|
| 200 | OK |
| 201 | Recurso creado |
| 204 | Eliminado (sin contenido) |
| 400 | Datos inválidos, stock insuficiente o regla de negocio incumplida |
| 401 | Sin token, token inválido/expirado o credenciales incorrectas |
| 403 | El rol del usuario no tiene permiso |
| 404 | Recurso no encontrado |
| 409 | Conflicto (correo/RUN/nombre duplicado, categoría con productos) |

## Variables de entorno

Ver `.env.example`.

| Variable | Descripción | Valor por defecto |
|---|---|---|
| `PORT` | Puerto HTTP (Render lo asigna) | `8080` |
| `DB_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/tienda_db?prepareThreshold=0` |
| `DB_USERNAME` / `DB_PASSWORD` | Credenciales de la base de datos | `postgres` / `postgres` |
| `JPA_DDL_AUTO` | Estrategia DDL de Hibernate | `update` |
| `JWT_SECRET` | Secreto de firma JWT (mínimo 32 caracteres) | solo desarrollo |
| `JWT_EXPIRATION_MS` | Duración del token | `86400000` (24 h) |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos, separados por coma | `http://localhost:3000,http://127.0.0.1:3000` |
| `SEED_ENABLED` | Cargar usuarios y catálogo demo al iniciar | `true` |

## Ejecución local

```bash
git clone https://github.com/viceramirezl-uc/TiendaBackendP3.git
cd TiendaBackendP3
cp .env.example .env        # completar con tus datos (o usar una base PostgreSQL local)
./mvnw spring-boot:run
```

Swagger local: http://localhost:8080/swagger-ui/index.html

### Con Docker

```bash
docker build -t tienda-backend .
docker run -p 8080:8080 --env-file .env tienda-backend
```

### Tests

```bash
./mvnw test
```

Los tests usan H2 en memoria (`application-test.yml`) y cubren persistencia, seguridad/JWT, CRUD de catálogo, administración de usuarios, flujo de boletas y métricas del dashboard con permisos por rol.

## Autores

Evaluación Parcial 3 – Fullstack II.
