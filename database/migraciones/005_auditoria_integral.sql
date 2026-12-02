-- =====================================================================
-- Migración 005: auditoría integral (Fase 10).
-- Idempotente. No borra ni modifica eventos existentes.
-- =====================================================================

-- Rol del responsable en el momento del evento. Los eventos anteriores quedan
-- en NULL ("No registrado"): no se rellenan con el rol actual del usuario.
ALTER TABLE bitacora ADD COLUMN IF NOT EXISTS rol_responsable VARCHAR(30);

-- Índices para los filtros de la interfaz de bitácora
-- (fecha_hora, usuario_id y accion ya tenían índice desde la migración 001).
CREATE INDEX IF NOT EXISTS ix_bitacora_rol_responsable ON bitacora (rol_responsable);
CREATE INDEX IF NOT EXISTS ix_bitacora_ip_cliente ON bitacora (ip_cliente);
