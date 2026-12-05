# Seguridad y auditoría

## Seguridad
- Spring Security con JWT de corta duración y renovación controlada.
- Contraseñas con hash seguro.
- Cada servicio valida permisos, también en llamadas internas.
- Validación de entradas, protección contra asignación masiva, CORS restrictivo, TLS y secretos fuera del repositorio.

## Auditoría
La auditoría responde *quién hizo qué*. Los logs responden *qué pasó técnicamente*. Van separados.

Campos: `audit_id`, `correlation_id`, `actor_id`, `actor_type` (USER/SYSTEM), `username`, `role_snapshot`, `service_name`, `action`, `entity_type`, `entity_id`, `before_state`, `after_state`, `reason`, `result` (SUCCESS/REJECTED/FAILED), `occurred_at`, `source`.

Se audita: accesos relevantes, usuarios y roles, cupos, despachos, ajustes, liquidaciones, abonos, reversiones y tareas automáticas.

- El registro de éxito se guarda en la misma transacción que el cambio.
- Rechazos y fallos se guardan aparte, para que no se pierdan con el rollback.
- Nunca se guardan contraseñas ni tokens.
