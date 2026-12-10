-- Inicializacion automatica
INSERT INTO medicos (id, nombre, especialidad, disponibilidad)
VALUES
(1, 'Dr. Carlos Mendoza', 'Cardiología', 'DISPONIBLE'),
(2, 'Dra. Ana Torres', 'Pediatría', 'DISPONIBLE'),
(3, 'Dr. Luis Ramírez', 'Medicina General', 'DISPONIBLE');

INSERT INTO horario_medico (id, id_medico, dia_semana, hora_inicio, hora_fin)
VALUES
(1, 1, 1, '08:00:00', '14:00:00'),
(2, 1, 3, '08:00:00', '14:00:00'),
(3, 2, 2, '09:00:00', '15:00:00'),
(4, 3, 4, '10:00:00', '16:00:00');

SELECT setval('medicos_id_seq', (SELECT COALESCE(MAX(id), 1) FROM medicos));
SELECT setval('horario_medico_id_seq', (SELECT COALESCE(MAX(id), 1) FROM horario_medico));