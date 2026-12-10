-- Inicializacion automatica
-- Pacientes (1 Juan, 2 María, 3 Pedro) y médicos (1 Cardiología, 3 Medicina General) de db/03 y db/02
INSERT INTO receta_medica (id, fecha_emision, fecha_firma, diagnostico, indicaciones_generales, codigo_validacion, firmada, id_paciente, id_medico)
VALUES
(1, '2026-12-01', '2026-12-01 10:15:00', 'Faringitis aguda', 'Reposo relativo, abundantes líquidos y control en 7 días.', 'SIGCLIN-REC-2026-BBE4C8E1C861', true, 1, 3),
(2, '2026-12-03', '2026-12-03 16:40:00', 'Hipertensión arterial esencial', 'Dieta baja en sodio y control de presión arterial en casa.', 'SIGCLIN-REC-2026-E0C46FAD05EB', true, 3, 1);

INSERT INTO detalle_receta (id, medicamento, dosis, frecuencia, duracion, indicaciones, id_receta)
VALUES
(1, 'Amoxicilina 500 mg', '1 cápsula', 'Cada 8 horas', '7 días', 'Tomar después de los alimentos', 1),
(2, 'Paracetamol 500 mg', '1 tableta', 'Cada 8 horas si hay fiebre', '3 días', NULL, 1),
(3, 'Losartán 50 mg', '1 tableta', 'Cada 24 horas', '30 días', 'Tomar por la mañana', 2);

INSERT INTO historia_clinica (id, fecha_atencion, anamnesis, diagnostico, tratamiento, id_paciente, id_medico)
VALUES
(1, '2026-12-01', 'Dolor de garganta y fiebre de 38.5 °C desde hace 2 días.', 'Faringitis aguda', 'Amoxicilina 500 mg cada 8 horas por 7 días.', 1, 3),
(2, '2026-12-03', 'Cefalea occipital matutina. Presión arterial de 150/95 mmHg en consulta.', 'Hipertensión arterial esencial', 'Losartán 50 mg cada 24 horas y control en 30 días.', 3, 1),
(3, '2026-12-04', 'Control anual sin molestias. Refiere actividad física regular.', 'Paciente sano', NULL, 2, 3);

SELECT setval('receta_medica_id_seq', (SELECT COALESCE(MAX(id), 1) FROM receta_medica));
SELECT setval('detalle_receta_id_seq', (SELECT COALESCE(MAX(id), 1) FROM detalle_receta));
SELECT setval('historia_clinica_id_seq', (SELECT COALESCE(MAX(id), 1) FROM historia_clinica));
