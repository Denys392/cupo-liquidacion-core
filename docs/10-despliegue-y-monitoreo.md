# Despliegue y monitoreo

## Despliegue
- Cada servicio se construye y versiona por separado, con Docker como propuesta.
- Entornos: local, integración, pruebas y producción.
- La configuración y los secretos van por entorno.
- Antes de desplegar: pruebas, migraciones revisadas y respaldo.
- Después: salud de los servicios y revisión de saldos.
- Volver a una versión anterior no deshace operaciones financieras; esas se compensan.

## Monitoreo
- **Logs:** fecha, nivel, servicio, correlation ID, trace ID, usuario, operación, resultado y duración.
- **Técnico:** disponibilidad, latencia, errores, CPU, memoria, conexiones, eventos pendientes.
- **Negocio:** deuda total, despachos rechazados, mermas pendientes, liquidaciones, pagos, diferencias de conciliación.
- **Alertas:** fallo de la liquidación automática, pagos con errores repetidos, saldos inconsistentes, eventos atascados, servicio caído.
