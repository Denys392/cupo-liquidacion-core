# Alcance y roles

## Objetivo

Que San Telmo sepa en todo momento cuánto debe cada cliente, cuánto puede pedir todavía y de dónde sale cada sol.

## Qué entra en la primera versión

- Usuarios, roles y acceso con JWT.
- Clientes, cuentas y cupos.
- Catálogo de productos y precios.
- Registro y confirmación de despachos.
- Mermas y devoluciones con aprobación.
- Liquidaciones semanales, manuales y automáticas.
- Abonos parciales, cierre y anulación.
- Consultas, reportes, auditoría y monitoreo.

## Qué queda fuera

App móvil, interfaz gráfica, facturación electrónica, contabilidad completa, integración con bancos e inventario físico avanzado. Primero quiero que las cuentas cuadren.

## Conceptos

| Concepto | Significado |
|---|---|
| Cupo autorizado | Máximo que el cliente puede deber |
| Deuda pendiente | Lo que debe hoy |
| Cupo disponible | Cupo autorizado menos deuda pendiente |
| Despacho | Entrega que genera deuda al confirmarse |
| Merma / devolución | Ajuste por producto dañado o devuelto |
| Liquidación | Cuenta de los movimientos de una semana |
| Abono | Pago parcial o total de una liquidación |

## Roles

| Operación | ADMIN | SUPERVISOR | OPERADOR | LECTURA |
|---|:-:|:-:|:-:|:-:|
| Consultar cuentas | Sí | Sí | Sí | Sí |
| Crear cuentas y modificar cupos | Sí | Según permiso | No | No |
| Registrar despachos | Sí | Sí | Sí | No |
| Confirmar despachos | Sí | Sí | Según política | No |
| Solicitar mermas | Sí | Sí | Sí | No |
| Aprobar o rechazar mermas | Sí | Sí | No | No |
| Generar y revisar liquidaciones | Sí | Sí | No | No |
| Registrar abonos | Sí | Sí | Sí | No |
| Cerrar liquidaciones | Sí | Sí | No | No |
| Anular liquidaciones | Sí | Según política | No | No |
| Consultar auditoría | Sí | Según permiso | No | No |

Los procesos automáticos actúan como `SYSTEM`, indicando qué proceso fue.

## Decisiones pendientes

- [ ] Hora de la liquidación automática.
- [ ] Política de reversión de pagos y reintentos.
- [ ] Cancelación de despachos confirmados.
- [ ] Saldos a favor.
- [ ] Volver a generar una liquidación anulada.
- [ ] Permisos marcados como "según permiso" o "según política".
- [ ] Tecnología de mensajería.
- [ ] Herramientas de monitoreo.
- [ ] Tiempo de retención de la auditoría.
- [ ] Versionado de la API (`/api/v1`).

## Plan de implementación

1. Repositorio e infraestructura
2. identity-service
3. accounts-service y ledger
4. catalog-service
5. dispatch-service
6. adjustments-service
7. settlements-service
8. payments-service
9. Comunicación entre servicios
10. Auditoría y monitoreo
11. Pruebas de concurrencia y consistencia
12. Despliegue
