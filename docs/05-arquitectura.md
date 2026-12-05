# Arquitectura

Separé el sistema en servicios según quién es dueño de cada dato. Cada uno tiene su base de datos y nadie lee las tablas de otro.

| Servicio | Se encarga de |
|---|---|
| identity-service | Usuarios, roles, JWT |
| accounts-service | Cuentas, cupos, deuda y ledger |
| catalog-service | Productos y precios |
| dispatch-service | Despachos |
| adjustments-service | Mermas y devoluciones |
| settlements-service | Liquidaciones |
| payments-service | Abonos y reversiones |

`accounts-service` es el único que cambia la deuda. Así el cupo se controla en un solo lugar.

## Hexagonal en cada servicio

```
domain/          modelo y reglas, sin Spring
application/
  port/input     casos de uso
  port/output    lo que se necesita de fuera
  usecase/
infrastructure/  REST, persistencia, seguridad, configuración
```

Los controladores no llevan reglas de negocio. Los modelos de dominio, persistencia y API son distintos.

## Comunicación
- **REST** cuando se necesita respuesta al momento, como validar el cupo.
- **Eventos** para avisar hechos: `DispatchConfirmed`, `AdjustmentApproved`, `PaymentApplied`, `SettlementGenerated`, `SettlementClosed`.

## Consistencia
`@Transactional` solo cubre la base de un servicio. Entre servicios usaré:

- Claves de idempotencia.
- Outbox al publicar e Inbox al consumir.
- Reintentos con límite.
- Estados de procesamiento y compensaciones (saga).
- Correlation ID para seguir una operación.

## Concurrencia
El cupo y los saldos se protegen con bloqueo optimista o pesimista y restricciones únicas. Para las liquidaciones hay que reservar los movimientos, porque una restricción local no basta.
