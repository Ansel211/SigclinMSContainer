-- Inicializacion automatica
DROP TABLE IF EXISTS usuario;
DROP TABLE IF EXISTS rol_modulo;
DROP TABLE IF EXISTS modulo;
DROP TABLE IF EXISTS rol;
DROP TABLE IF EXISTS persona;

CREATE TABLE IF NOT EXISTS persona (
    id BIGINT NOT NULL DEFAULT nextval('persona_id_seq'),
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    numero_documento VARCHAR(20) UNIQUE,
    correo VARCHAR(150) UNIQUE,
    CONSTRAINT persona_pkey PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS rol (
    id_rol INT NOT NULL DEFAULT nextval('rol_id_rol_seq'),
    codigo VARCHAR(255) NOT NULL UNIQUE,
    descripcion VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL,
    CONSTRAINT rol_pkey PRIMARY KEY (id_rol)
);

CREATE TABLE IF NOT EXISTS modulo (
    id_mod INT NOT NULL DEFAULT nextval('modulo_id_mod_seq'),
    descripcion VARCHAR(255) NOT NULL UNIQUE,
    url VARCHAR(255) NOT NULL UNIQUE,
    activo BOOLEAN NOT NULL,
    orden_opcion INT,
    CONSTRAINT modulo_pkey PRIMARY KEY (id_mod)
);

CREATE TABLE IF NOT EXISTS rol_modulo (
    rol_id INT NOT NULL,
    modulo_id INT NOT NULL,
    CONSTRAINT rol_modulo_pkey PRIMARY KEY (rol_id, modulo_id),
    CONSTRAINT fk_rol_modulo_rol FOREIGN KEY (rol_id) REFERENCES rol(id_rol),
    CONSTRAINT fk_rol_modulo_modulo FOREIGN KEY (modulo_id) REFERENCES modulo(id_mod)
);

CREATE TABLE IF NOT EXISTS usuario (
    id BIGINT NOT NULL DEFAULT nextval('usuario_id_seq'),
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    estado BOOLEAN DEFAULT TRUE,
    persona_id BIGINT UNIQUE,
    rol_id INT,
    CONSTRAINT usuario_pkey PRIMARY KEY (id),
    CONSTRAINT fk_usuario_persona FOREIGN KEY (persona_id) REFERENCES persona(id),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id) REFERENCES rol(id_rol)
);