-- Inicializacion automatica
INSERT INTO citas_ms (id, nombre_paciente, tipo_consulta, fecha, hora_inicio, duracion_minutos, estado, paciente_id, medico_id)
VALUES
(1, 'Juan Pérez', 'Consulta general', '2026-12-14', '09:00:00', 30, 'pendiente', 1, 1),
(2, 'María González', 'Control', '2026-12-15', '10:30:00', 30, 'pendiente', 2, 2);

SELECT setval('citas_ms_id_seq', (SELECT COALESCE(MAX(id), 1) FROM citas_ms));
