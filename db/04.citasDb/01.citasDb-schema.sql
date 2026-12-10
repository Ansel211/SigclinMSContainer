-- Inicializacion automatica
DROP TABLE IF EXISTS citas_ms;

CREATE TABLE IF NOT EXISTS citas_ms (
    id BIGINT NOT NULL DEFAULT nextval('citas_ms_id_seq'),
    fecha DATE,
    hora_inicio TIME,
    estado VARCHAR(255),
    paciente_id BIGINT,
    medico_id BIGINT,
    CONSTRAINT citas_ms_pkey PRIMARY KEY (id)
);