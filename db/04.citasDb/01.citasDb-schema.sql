-- Inicializacion automatica
DROP TABLE IF EXISTS citas_ms;

CREATE TABLE IF NOT EXISTS citas_ms (
    id BIGINT NOT NULL DEFAULT nextval('citas_ms_id_seq'),
    nombre_paciente VARCHAR(255),
    tipo_consulta VARCHAR(255),
    fecha DATE,
    hora_inicio TIME,
    duracion_minutos INT DEFAULT 30,
    estado VARCHAR(255),
    paciente_id BIGINT,
    medico_id BIGINT,
    CONSTRAINT citas_ms_pkey PRIMARY KEY (id)
);
