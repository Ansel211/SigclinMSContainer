-- Inicializacion automatica
INSERT INTO rol (id_rol, codigo, descripcion, activo)
VALUES
(1, 'ADMIN', 'Administrador del sistema', true),
(2, 'MEDICO', 'Personal médico', true),
(3, 'PACIENTE', 'Paciente registrado', true);

INSERT INTO modulo (id_mod, descripcion, url, activo, orden_opcion)
VALUES
(1, 'Gestión de Médicos', '/medico', true, 1),
(2, 'Gestión de Pacientes', '/paciente', true, 2),
(3, 'Gestión de Citas', '/cita', true, 3);

INSERT INTO rol_modulo (rol_id, modulo_id)
VALUES
(1, 1), (1, 2), (1, 3),
(2, 1), (2, 3),
(3, 3);

INSERT INTO persona (id, nombre, apellido, numero_documento, correo)
VALUES
(1, 'Admin', 'Sigclin', '70000001', 'admin@sigclin.com');

-- Contraseña BCrypt correspondiente a "123456"
INSERT INTO usuario (id, email, username, password, estado, persona_id, rol_id)
VALUES
(1, 'admin@sigclin.com', 'admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', true, 1, 1);

SELECT setval('rol_id_rol_seq', (SELECT COALESCE(MAX(id_rol), 1) FROM rol));
SELECT setval('modulo_id_mod_seq', (SELECT COALESCE(MAX(id_mod), 1) FROM modulo));
SELECT setval('persona_id_seq', (SELECT COALESCE(MAX(id), 1) FROM persona));
SELECT setval('usuario_id_seq', (SELECT COALESCE(MAX(id), 1) FROM usuario));