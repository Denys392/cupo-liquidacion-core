# API y Convenciones REST

REST sobre HTTP con JSON en `camelCase` (prefijo `/api`), autenticación JWT (`Authorization: Bearer`) y documentación OpenAPI. Las operaciones críticas exigen `Idempotency-Key` y propagan `X-Correlation-ID`; las operaciones financieras no usan `DELETE` y cambian de estado mediante acciones explícitas.

## Endpoints por servicio

| Servicio | Endpoints principales |
|---|---|
| **Identity** | `POST /api/auth/login`, `/refresh`, `/logout` |
| **Accounts** | `POST, GET /api/accounts` · `GET /api/accounts/{id}` · `PATCH .../credit-limit` · `GET .../balance`, `.../ledger` |
| **Catalog** | `POST, GET /api/products` · `GET, PATCH /api/products/{id}` |
| **Dispatch** | `POST, GET /api/dispatches` · `GET /api/dispatches/{id}` · `POST .../confirm` |
| **Adjustments** | `POST, GET /api/adjustments` · `GET /api/adjustments/{id}` · `POST .../approve`, `.../reject` |
| **Settlements** | `POST /api/settlements/generate` · `GET /api/settlements`, `/{id}` · `POST .../submit-review`, `.../close`, `.../cancel` |
| **Payments** | `POST, GET /api/settlements/{id}/payments` · `POST /api/payments/{id}/reverse` |
| **Auditoría** | `GET /api/audit-records`, `/{id}` |

## Envío de solicitudes (`POST`, `PATCH`, `GET`)

Las peticiones envían encabezados estándar y cuerpos JSON planos o anidados en `camelCase` (sin enviar precios ni totales calculados desde el cliente):

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
X-Correlation-ID: {correlationId}
Idempotency-Key: {uniqueKey} # Obligatorio en operaciones críticas/financieras
```

### Ejemplo `POST` — Registrar despacho (`POST /api/dispatches`)

```json
{
  "accountId": "uuid",
  "dispatchDate": "2026-12-05",
  "items": [
    { "productId": "uuid", "quantity": 10 },
    { "productId": "uuid", "quantity": 5 }
  ]
}
```

*(Las acciones de transición como `/approve`, `/close`, `/cancel` o `/reverse` envían `{"reason": "Motivo obligatorio"}`).*

### Ejemplo `PATCH` — Modificar cupo autorizado (`PATCH /api/accounts/{accountId}/credit-limit`)

```json
{
  "newCreditLimit": 7000.00,
  "reason": "Actualización autorizada del límite de crédito"
}
```

### Ejemplo `GET` — Consulta filtrada y paginada

```http
GET /api/accounts/{accountId}/ledger?page=0&size=20&movementType=DISPATCH_CHARGE&from=2026-12-01&to=2026-12-31
```

## Estructura de respuestas y paginación

Todas las respuestas envuelven la salida en `success`, `data` y `meta`. Los listados soportan filtros de dominio y paginación con `page` (desde `0`), `size` (con tope por servicio) y `sort` (ej. `GET /api/accounts?page=0&size=20&sort=createdAt,desc`).

### Respuesta individual

```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "status": "CONFIRMADO"
  },
  "meta": {
    "correlationId": "uuid",
    "timestamp": "2026-12-05T10:30:00-05:00"
  }
}
```

### Respuesta paginada (colecciones)

```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "customerName": "Doña Meche",
      "creditLimit": 5000.00
    }
  ],
  "meta": {
    "page": 0,
    "size": 20,
    "totalElements": 125,
    "totalPages": 7,
    "correlationId": "uuid",
    "timestamp": "2026-12-05T10:30:00-05:00"
  }
}
```

## Estructura de errores y códigos HTTP

Los errores devuelven un código de negocio y el identificador de correlación, sin exponer detalles internos.

```json
{
  "timestamp": "2026-12-05T10:30:00-05:00",
  "status": 409,
  "code": "INSUFFICIENT_CREDIT_LIMIT",
  "message": "El despacho supera el cupo disponible.",
  "correlationId": "..."
}
```

| Código | Uso |
|---|---|
| `200` / `201` | OK / Recurso creado |
| `202` / `204` | Aceptado (asíncrono) / Sin contenido |
| `400` | Solicitud malformada o parámetros inválidos |
| `401` / `403` | No autenticado / Sin permisos según rol (`ADMIN`, `SUPERVISOR`, `OPERADOR`, `LECTURA`) |
| `404` | Recurso inexistente |
| `409` | Conflicto de estado, duplicidad o concurrencia |
| `422` | Regla de negocio no satisfecha (ej. datos válidos que no cumplen una regla) |
| `429` | Límite de solicitudes excedido |
| `500` / `503` | Error interno no controlado / Servicio temporalmente no disponible |

## Reglas transversales

* **DTOs y precisión:** Separar DTOs de entrada, salida, filtros y errores; nunca exponer entidades JPA ni usar punto flotante para dinero.
* **Idempotencia y correlación:** Validar `Idempotency-Key` en operaciones financieras (rechazando reutilización con distinto cuerpo) y propagar `X-Correlation-ID` en logs, eventos y llamadas internas.
* **Integración y auditoría:** Combinar REST síncrono y eventos asíncronos (tolerantes a duplicados) con registro auditable por microservicio.

Los DTOs están en [11-dtos.md](11-dtos.md).
