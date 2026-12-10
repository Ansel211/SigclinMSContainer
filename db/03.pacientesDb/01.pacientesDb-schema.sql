-- Inicializacion automatica
DROP TABLE IF EXISTS pacientes_ms;

CREATE TABLE IF NOT EXISTS pacientes_ms (
    id BIGINT NOT NULL DEFAULT nextval('pacientes_ms_id_seq'),
    nombres VARCHAR(255),
    apellidos VARCHAR(255),
    num_documento VARCHAR(255),
    CONSTRAINT pacientes_ms_pkey PRIMARY KEY (id)
);