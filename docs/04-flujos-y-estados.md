# Flujos y estados

## Confirmar un despacho

```mermaid
sequenceDiagram
    actor U as Usuario
    participant D as dispatch-service
    participant A as accounts-service
    U->>D: Confirmar
    D->>A: Cargar importe (clave idempotente)
    alt Hay cupo
        A-->>D: Movimiento registrado
        D-->>U: CONFIRMADO
    else No hay cupo
        A-->>D: Rechazo
        D-->>U: Sigue PENDIENTE
    end
```

Si la respuesta se pierde, se reintenta con la misma clave: no se carga dos veces.

## Mermas y devoluciones
El operador registra la solicitud con motivo. Un supervisor o admin decide y justifica. Solo si aprueba se pide a `accounts-service` el movimiento compensatorio.

Estados: `PENDIENTE` → `APROBADA` o `RECHAZADA`. `ANULADA` queda prevista, pero falta definir su procedimiento.

## Liquidación

```mermaid
stateDiagram-v2
    [*] --> ABIERTA
    ABIERTA --> EN_REVISION
    EN_REVISION --> ABIERTA: corregir
    EN_REVISION --> CERRADA: saldo cero
    ABIERTA --> ANULADA
    EN_REVISION --> ANULADA
```

El estado de pago va aparte: `PENDIENTE`, `PARCIAL` o `PAGADA`, y se calcula a partir de los movimientos.

La generación automática recorre las cuentas con movimientos, omite las que ya tienen liquidación y registra generadas, omitidas (con motivo) y errores.

## Abonos
Se valida el importe contra el saldo, se registra el pago y se aplica en `accounts-service`.

Estados del pago: `PENDIENTE` → `APLICADO` o `FALLIDO`. Un fallido puede reintentarse.

## Despachos
`PENDIENTE` → `CONFIRMADO`. La cancelación aún no está definida.

## Anulación
Se pide con motivo. Si hay pagos, primero se resuelven. Nunca se borra el historial.
