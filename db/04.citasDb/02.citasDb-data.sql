-- Inicializacion automatica
INSERT INTO citas_ms (id, fecha, hora_inicio, estado, paciente_id, medico_id)
VALUES
(1, '2026-12-14', '09:00:00', 'PROGRAMADA', 1, 1),
(2, '2026-12-15', '10:30:00', 'PROGRAMADA', 2, 2);

SELECT setval('citas_ms_id_seq', (SELECT COALESCE(MAX(id), 1) FROM citas_ms));