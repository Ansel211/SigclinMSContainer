-- Inicializacion automatica
INSERT INTO rol (id_rol, codigo, descripcion, activo)
VALUES
(1, 'ADMIN', 'Administrador del sistema', true),
(2, 'MEDICO', 'Personal médico', true),
(3, 'PACIENTE', 'Paciente registrado', true);

-- url = ruta de Angular (menú y moduloGuard del frontend), no la del Gateway
INSERT INTO modulo (id_mod, descripcion, url, activo, orden_opcion)
VALUES
(1, 'Inicio', '/principal/Inicio', true, 1),
(2, 'Gestión de Médicos', '/principal/medicos', true, 2),
(3, 'Gestión de Pacientes', '/principal/pacientes', true, 3),
(4, 'Gestión de Citas', '/principal/citas', true, 4),
(5, 'Calendario de Citas', '/principal/calendario', true, 5),
(6, 'Historia Clínica', '/principal/historia-clinica', true, 6),
(7, 'Recetas Médicas', '/principal/recetas', true, 7),
(8, 'Registrar Rol', '/principal/registrar-rol', true, 8),
(9, 'Registrar Módulo', '/principal/registrar-modulo', true, 9),
(10, 'Registrar Usuario', '/principal/registrar-usuario', true, 10);

-- ADMIN: todo. MEDICO: atención clínica. PACIENTE: sus citas.
INSERT INTO rol_modulo (rol_id, modulo_id)
VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9), (1, 10),
(2, 1), (2, 2), (2, 4), (2, 5), (2, 6), (2, 7),
(3, 4);

INSERT INTO persona (id, nombre, apellido, numero_documento, correo)
VALUES
(1, 'Admin', 'Sigclin', '70000001', 'admin@sigclin.com');

-- Contraseña BCrypt correspondiente a "123456"
INSERT INTO usuario (id, email, username, password, estado, persona_id, rol_id)
VALUES
(1, 'admin@sigclin.com', 'admin', '$2a$10$CfC8Ztz/.ceOj0ukUs5shecaQa3wgvt1/BZyBkcYTE6nILT7.6zcm', true, 1, 1);

SELECT setval('rol_id_rol_seq', (SELECT COALESCE(MAX(id_rol), 1) FROM rol));
SELECT setval('modulo_id_mod_seq', (SELECT COALESCE(MAX(id_mod), 1) FROM modulo));
SELECT setval('persona_id_seq', (SELECT COALESCE(MAX(id), 1) FROM persona));
SELECT setval('usuario_id_seq', (SELECT COALESCE(MAX(id), 1) FROM usuario));