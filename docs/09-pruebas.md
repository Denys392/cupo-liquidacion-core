# Pruebas

Unitarias para el dominio, de integración para persistencia y REST, de contrato entre servicios, de concurrencia y de punta a punta. La semana de "Doña Meche" sirve como prueba completa.

| # | Caso | Resultado esperado |
|---|---|---|
| 1 | Login incorrecto | Rechazado y registrado |
| 2 | Sin token / sin permiso | 401 / 403 |
| 3 | Despacho sin productos | Rechazado |
| 4 | Despacho que supera el cupo | Rechazado |
| 5 | Dos despachos simultáneos | No se pasa el cupo |
| 6 | Confirmación repetida | No duplica deuda |
| 7 | Merma pedida o rechazada | Deuda igual |
| 8 | Merma aprobada | Compensa una sola vez |
| 9 | Liquidación generada dos veces | Existe una |
| 10 | Abono parcial | Baja el saldo |
| 11 | Abono mayor al saldo, o dos a la vez | No se paga de más |
| 12 | Cierre con saldo pendiente | Rechazado |
| 13 | Editar una liquidación cerrada | Rechazado |
| 14 | Anular con pagos | Exige resolverlos antes |
| 15 | Error en transacción | Rollback |
| 16 | Evento duplicado | Un solo efecto |
| 17 | Tarea automática fallida | Queda registrada |
| 18 | Saldos distintos al ledger | La conciliación lo detecta |
