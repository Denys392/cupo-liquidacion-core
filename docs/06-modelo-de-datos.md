# Modelo de datos

Se empezó de cómo San Telmo anota hoy un despacho y se fue normalizando hasta llegar a las tablas.

## 0. Sin normalizar

Una fila del Excel:

| despacho | fecha | bodega | cupo | operador | productos | total |
|---|---|---|---:|---|---|---:|
| D-A | 10/11/2026 | Doña Meche | 5000 | Rosa | Gaseosa (caja) x20 a 40; Arroz (saco) x10 a 30 | 1100 |

Problemas: varios productos en una celda, el cupo se repite en cada despacho y un cambio de nombre obliga a corregir muchas filas.

## 1. Primera forma normal (1FN)

Un valor por celda y una fila por producto. Clave: `(despacho, producto)`.

| despacho | producto | fecha | bodega | cupo | operador | cantidad | precio |
|---|---|---|---|---:|---|---:|---:|
| D-A | Gaseosa | 10/11/2026 | Doña Meche | 5000 | Rosa | 20 | 40 |
| D-A | Arroz | 10/11/2026 | Doña Meche | 5000 | Rosa | 10 | 30 |

## 2. Segunda forma normal (2FN)

Ningún dato debe depender de solo una parte de la clave. La fecha, la bodega y el operador dependen solo del despacho.

- **despacho** (<u>despacho</u>, fecha, bodega, cupo, operador)
- **detalle** (<u>despacho, producto</u>, cantidad, precio)
- **producto** (<u>producto</u>, precio_lista)

El `precio` se queda en el detalle porque es el que se cobró ese día.

## 3. Tercera forma normal (3FN)

Un dato no debe depender de otro que no es clave. El cupo depende de la bodega, no del despacho.

- **cuenta_cliente** (<u>id</u>, nombre_cliente, cupo)
- **usuario** (<u>id</u>, nombre)
- **producto** (<u>id</u>, nombre, precio_lista)
- **despacho** (<u>id</u>, cuenta_id, usuario_id, fecha)
- **detalle** (<u>despacho_id, producto_id</u>, cantidad, precio)

El mismo criterio se aplica a ajustes, liquidaciones y pagos.

Como cada cliente tiene una sola cuenta (RN-001), cliente y cuenta quedan en una misma tabla.

## 4. Tablas finales

Cada servicio tiene su base de datos. **FK** es una clave foránea real; **ref** es un identificador de otro servicio, sin clave foránea. Todas las `id` son UUID y PK.

### identity-service
| Tabla | Columnas |
|---|---|
| users | id, username (único), email (único), password_hash, enabled |
| roles | id, name (único), description |
| user_roles | user_id (FK), role_id (FK), assigned_by, assigned_at · PK (user_id, role_id) |

### accounts-service
| Tabla | Columnas |
|---|---|
| customer_accounts | id, customer_name, document_number (único), credit_limit, outstanding_debt, status, version |
| ledger_entries | id, account_id (FK), movement_type, direction, amount, source_service, source_entity_type, source_entity_id (ref), idempotency_key (único), original_movement_id (FK), occurred_at |

### catalog-service
| Tabla | Columnas |
|---|---|
| products | id, code (único), name, unit_price, active |

### dispatch-service
| Tabla | Columnas |
|---|---|
| dispatches | id, code (único), account_id (ref), responsible_user_id (ref), dispatch_date, status, total_amount, financial_movement_id (ref), confirmed_at |
| dispatch_items | id, dispatch_id (FK), product_id (ref), product_code_snapshot, product_name_snapshot, quantity, unit_price, subtotal |

### adjustments-service
| Tabla | Columnas |
|---|---|
| adjustment_requests | id, dispatch_id (ref), account_id (ref), adjustment_type, reason, status, requested_by (ref), requested_at, financial_movement_id (ref) |
| adjustment_items | id, adjustment_request_id (FK), dispatch_item_id (ref), product_id (ref), quantity, unit_amount, total_amount |
| adjustment_decisions | id, adjustment_request_id (FK), decision, decided_by (ref), reason, decided_at |

### settlements-service
| Tabla | Columnas |
|---|---|
| settlements | id, account_id (ref), period_start, period_end, generation_type, operational_status, payment_status, gross_amount, adjustments_amount, net_amount, paid_amount, outstanding_amount |
| settlement_items | id, settlement_id (FK), ledger_entry_id (ref), source_type, source_id (ref), amount |

### payments-service
| Tabla | Columnas |
|---|---|
| payments | id, settlement_id (ref), account_id (ref), amount, payment_date, payment_method, reference, registered_by (ref), status, ledger_entry_id (ref), idempotency_key (único) |
| payment_reversals | id, payment_id (FK), reason, requested_by (ref), status, ledger_entry_id (ref), reversed_at |

### Auditoría (en cada servicio)
| Tabla | Columnas |
|---|---|
| audit_records | audit_id (PK), correlation_id, actor_id, actor_type, username, role_snapshot, service_name, action, entity_type, entity_id, before_state, after_state, reason, result, occurred_at, source |

Es la misma estructura repetida en cada base, porque cada servicio registra sus propias operaciones.

## Comprobación con el caso

| Hecho en San Telmo | Tablas que lo guardan |
|---|---|
| Rosa, Julio, Carmen y Vargas con sus roles | users, roles, user_roles |
| Doña Meche, cupo S/ 5,000 y deuda | customer_accounts |
| Gaseosa y arroz | products |
| Despachos A, B y C | dispatches, dispatch_items |
| Cargos, abonos, merma y saldo inicial | ledger_entries |
| Merma de 5 sacos y aprobación de Carmen | adjustment_requests, adjustment_items, adjustment_decisions |
| Liquidación de S/ 1,550 | settlements, settlement_items |
| Abonos de S/ 1,000 y S/ 550 | payments |
| Corrección de un abono mal aplicado (RN-051) | payment_reversals |
| Quién hizo cada cosa | audit_records |

La liquidación anterior (S/ 3,200 tras el abono del lunes) también es una fila de `settlements`.

## 5. Dónde no se normalizó para mantener una buena estructura

| Dato repetido o calculado | Motivo |
|---|---|
| Código y nombre del producto en `dispatch_items` | Conservar lo que se vendió aunque cambie el catálogo |
| `subtotal`, `total_amount` e importes de la liquidación | Dejar fijo el resultado de la operación |
| `outstanding_debt` en la cuenta | Consultar rápido; se concilia contra el ledger. El disponible no se guarda, se calcula |
| `account_id` en ajustes y pagos | Evitar llamar a otro servicio solo para saber la cuenta |

## 6. Reglas de integridad

- El ledger no se borra ni se edita; se compensa.
- `amount` y `quantity` son mayores que cero.
- Dinero en `DECIMAL(19,2)`, cantidades en `DECIMAL(19,4)`.
- Una liquidación efectiva por `(account_id, period_start, period_end)`.
- Un movimiento solo puede estar en una liquidación activa.
- El esquema se maneja con migraciones versionadas.

## 7. Índices iniciales

- `ledger_entries(account_id, occurred_at)`
- `ledger_entries(source_service, source_entity_type, source_entity_id)`
- `dispatches(account_id, dispatch_date)`
- `adjustment_requests(dispatch_id, status)`
- `settlements(account_id, period_start, period_end)`
- `settlement_items(ledger_entry_id)`
- `payments(settlement_id, payment_date)`