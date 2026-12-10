-- Inicializacion automatica
INSERT INTO pacientes_ms (id, nombres, apellidos, num_documento)
VALUES
(1, 'Juan', 'Pérez', '71234561'),
(2, 'María', 'González', '71234562'),
(3, 'Pedro', 'Sánchez', '71234563');

SELECT setval('pacientes_ms_id_seq', (SELECT COALESCE(MAX(id), 1) FROM pacientes_ms));