# Reglas de negocio

Los códigos permiten citarlas en el código y en las pruebas.

## Cupo
- **RN-001** Cada cliente tiene una cuenta.
- **RN-002** Cada cuenta tiene un cupo autorizado.
- **RN-003** El cupo se consume con la deuda total pendiente del cliente; el límite es el cupo autorizado.
- **RN-004** Disponible = cupo autorizado - deuda pendiente.
- **RN-005** Un despacho confirmado aumenta la deuda.
- **RN-006** Un despacho pendiente no consume cupo.
- **RN-007** Un pago aplicado reduce la deuda.
- **RN-008** Un ajuste aprobado reduce la deuda con un movimiento compensatorio.
- **RN-009** No se confirma un despacho que supere el disponible.

## Despachos
- **RN-010** Lleva al menos un producto.
- **RN-011** Cantidades y precios mayores que cero.
- **RN-012** El total lo calcula el backend.
- **RN-013** La confirmación genera el movimiento de deuda.
- **RN-014** El cupo se valida al confirmar.
- **RN-015** Un despacho confirmado no se edita.
- **RN-016** Se corrige con un movimiento compensatorio autorizado.
- **RN-017** Confirmar dos veces no duplica la deuda.

## Mermas y devoluciones
- **RN-018** Pedir un ajuste no cambia la deuda.
- **RN-019** Solo ADMIN y SUPERVISOR aprueban o rechazan.
- **RN-020** Toda solicitud lleva motivo.
- **RN-021** Toda decisión registra usuario, fecha y justificación.
- **RN-022** Al aprobar se genera el movimiento compensatorio.
- **RN-023** Un rechazo no cambia la deuda.
- **RN-024** No se devuelve más de lo que queda del despacho, contando ajustes previos.
- **RN-025** Una solicitud se aprueba una sola vez.

## Liquidaciones
- **RN-026** Son semanales.
- **RN-027** Se generan de forma manual o automática.
- **RN-028** La automática corre como tarea programada.
- **RN-029** La manual es solo para ADMIN y SUPERVISOR.
- **RN-030** Cada una pertenece a una cuenta y un periodo.
- **RN-031** Reúne los movimientos pendientes que correspondan.
- **RN-032** Un movimiento no está en dos liquidaciones activas.
- **RN-033** Generarla no crea deuda.
- **RN-034** La generación es idempotente.
- **RN-035** Conserva el detalle de sus movimientos.
- **RN-036** Las operaciones automáticas se auditan, con errores, reintentos y omitidos.

La semana va de lunes a domingo, zona `America/Lima`.

## Estados y cierre

Estados: ABIERTA, EN_REVISION, CERRADA, ANULADA.

- **RN-037** Una liquidación cerrada no se modifica.
- **RN-038** Solo ADMIN y SUPERVISOR cierran.
- **RN-039** Se cierra únicamente con saldo cero.
- **RN-040** No se cierra con ajustes pendientes que la afecten.
- **RN-041** El cierre registra quién y cuándo.
- **RN-042** Anular exige motivo.
- **RN-043** Con pagos aplicados, primero se revierten o compensan.

## Abonos
- **RN-044** Se permiten pagos parciales.
- **RN-045** Una liquidación puede tener varios.
- **RN-046** Cada abono va a una liquidación específica.
- **RN-047** El importe es mayor que cero.
- **RN-048** No supera el saldo pendiente.
- **RN-049** Registra al responsable.
- **RN-050** Un pago aplicado no se borra.
- **RN-051** La reversión es un movimiento compensatorio que apunta al original.
- **RN-052** Los saldos se actualizan de forma consistente.

## Auditoría
- **RN-053** Toda operación crítica se audita.
- **RN-054** Toda aprobación y rechazo queda registrado.
- **RN-055** Lo automático identifica el proceso.
- **RN-056** Un cambio de estado guarda el anterior y el nuevo.
- **RN-057** La auditoría no se edita.
- **RN-058** Los intentos rechazados dejan evidencia.
- **RN-059** Los fallos técnicos se relacionan con su petición o proceso.

## Concurrencia e idempotencia
- Dos despachos simultáneos no pueden pasar el cupo.
- Dos abonos simultáneos no pueden pagar de más.
- Solo una generación efectiva por cuenta y periodo.
- Un evento repetido no repite su efecto.

## Cálculos
- Total del despacho = suma de cantidad × precio.
- Importe neto = total despachado - ajustes aprobados.
- Saldo de liquidación = neto - pagos aplicados + reversiones.
- La deuda sale de los movimientos registrados (ledger).
- Disponible = cupo autorizado - deuda pendiente.
- Dinero en `BigDecimal` y `DECIMAL(19,2)`.
