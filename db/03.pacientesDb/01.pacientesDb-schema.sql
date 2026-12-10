-- Inicializacion automatica
DROP TABLE IF EXISTS pacientes_ms;

CREATE TABLE IF NOT EXISTS pacientes_ms (
    id BIGINT NOT NULL DEFAULT nextval('pacientes_ms_id_seq'),
    nombres VARCHAR(255),
    apellido_paterno VARCHAR(255),
    apellido_materno VARCHAR(255),
    num_documento VARCHAR(255),
    telefono VARCHAR(255),
    direccion VARCHAR(255),
    fecha_nacimiento DATE,
    CONSTRAINT pacientes_ms_pkey PRIMARY KEY (id)
);
