# El caso: Distribuidora San Telmo

> La empresa, las personas y las cifras son ficticias. La problemática se creó con ayuda de IA para poder analizarla y resolverla en este proyecto.

## La empresa

San Telmo reparte bebidas y abarrotes a bodegas de Lima. Vende al crédito: cada bodega tiene un **cupo** (lo máximo que puede deber), recibe mercadería durante la semana y va pagando con abonos.

En la operación participan:

- **Rosa y Julio**, operadores. Registran despachos y abonos.
- **Carmen**, supervisora. Revisa las cuentas de la semana.
- **El señor Vargas**, administrador. Decide los cupos.

## Cómo trabajan hoy

Los cupos están en una hoja de cálculo compartida. El repartidor anota las entregas en un cuaderno y los pagos se confirman por mensajes. El domingo, Carmen junta todo y arma a mano la cuenta de cada bodega.

## La semana en que todo falló

La bodega "Doña Meche" tiene un cupo de S/ 5,000 y arrastra S/ 4,200 de la semana anterior.

| Día | Qué pasó | Consecuencia |
|---|---|---|
| Lunes | Abona S/ 1,000. Rosa y Julio lo anotan, cada uno por su lado. | La hoja muestra S/ 2,200 de deuda cuando son S/ 3,200. |
| Martes | Con S/ 1,800 libres reales, salen dos pedidos: S/ 1,100 y S/ 900. | Se supera el cupo y nadie lo nota. |
| Miércoles | Llegan 5 sacos de arroz dañados (S/ 150). El repartidor los descuenta de palabra. | No queda quién lo autorizó ni por qué. |
| Viernes | Sale otro pedido de S/ 600. | Se despacha mirando un saldo equivocado. |
| Domingo | Carmen arma la cuenta. | No cuadra. La bodega reclama y no hay cómo demostrar nada. |

## El problema de fondo

No es la hoja de cálculo en sí. Es que:

1. El saldo es un número que cualquiera sobrescribe, sin historial.
2. Nada impide pasarse del cupo.
3. Dos personas pueden trabajar sobre la misma cuenta sin enterarse.
4. Los descuentos no pasan por ninguna aprobación.
5. Una cuenta ya revisada se puede volver a editar.
6. No se sabe quién hizo cada cosa.

## Lo que pide la empresa

El señor Vargas lo resume así: *saber cuánto debe cada bodega y poder demostrarlo.*

| Necesidad | Respuesta del sistema | Reglas |
|---|---|---|
| No pasarse del cupo | Se valida al confirmar cada despacho | RN-009, RN-014 |
| Saldos con historial | Cada cambio es un movimiento que no se edita | RN-005 a RN-008 |
| Mermas controladas | Solicitud, motivo y aprobación | RN-018 a RN-025 |
| Cuentas semanales | Liquidación manual o automática | RN-026 a RN-036 |
| Abonos sin duplicar | Idempotencia y límite al saldo | RN-044 a RN-052 |
| Saber quién hizo qué | Roles y auditoría | RN-053 a RN-059 |

## La misma semana, con el sistema

La semana va del lunes 9 al domingo 15 de noviembre de 2026. La deuda de S/ 4,200 corresponde a la liquidación anterior.

| Día | Operación | Deuda | Disponible |
|---|---|---:|---:|
| Inicio | Saldo de la semana anterior | 4,200 | 800 |
| Lunes | Abono de S/ 1,000. El segundo registro, con la misma clave, no se aplica. | 3,200 | 1,800 |
| Martes | Se confirma el despacho A (S/ 1,100) | 4,300 | 700 |
| Martes | Se intenta confirmar el B (S/ 900): rechazado, queda pendiente | 4,300 | 700 |
| Miércoles | Rosa pide la merma de 5 sacos (S/ 150). Aún no descuenta. | 4,300 | 700 |
| Jueves | Carmen la aprueba con su justificación | 4,150 | 850 |
| Viernes | Se confirma el despacho C (S/ 600) | 4,750 | 250 |

**Detalle del despacho A:** 20 cajas de gaseosa a S/ 40 (S/ 800) y 10 sacos de arroz a S/ 30 (S/ 300).

### El cierre

La liquidación de la semana reúne solo sus movimientos:

`S/ 1,100 + S/ 600 - S/ 150 = S/ 1,550`

La deuda total sigue siendo S/ 4,750: S/ 1,550 de esta semana y S/ 3,200 de la anterior. Liquidar no crea deuda.

La semana siguiente la bodega abona S/ 1,000 (estado de pago: parcial) y luego S/ 550 (pagada). Carmen la revisa y la cierra. Desde ese momento ya no se modifica.

Si la bodega reclama, se puede mostrar cada movimiento, quién lo registró, quién aprobó la merma y cuándo.
