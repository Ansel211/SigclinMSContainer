-- Inicializacion automatica
INSERT INTO pacientes_ms (id, nombres, apellido_paterno, apellido_materno, num_documento, telefono, direccion, fecha_nacimiento)
VALUES
(1, 'Juan', 'Pérez', 'Quispe', '71234561', '987654321', 'Av. Arequipa 123, Lima', '1985-04-12'),
(2, 'María', 'González', 'Rojas', '71234562', '987654322', 'Jr. Junín 456, Lima', '1992-09-03'),
(3, 'Pedro', 'Sánchez', 'Flores', '71234563', '987654323', 'Av. Brasil 789, Lima', '1978-01-25');

SELECT setval('pacientes_ms_id_seq', (SELECT COALESCE(MAX(id), 1) FROM pacientes_ms));
