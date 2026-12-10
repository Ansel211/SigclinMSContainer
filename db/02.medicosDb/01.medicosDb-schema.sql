-- Inicializacion automatica
DROP TABLE IF EXISTS horario_medico;
DROP TABLE IF EXISTS medicos;

CREATE TABLE IF NOT EXISTS medicos (
    id BIGINT NOT NULL DEFAULT nextval('medicos_id_seq'),
    nombre VARCHAR(255) NOT NULL,
    especialidad VARCHAR(255) NOT NULL,
    disponibilidad VARCHAR(255) NOT NULL,
    CONSTRAINT medicos_pkey PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS horario_medico (
    id BIGINT NOT NULL DEFAULT nextval('horario_medico_id_seq'),
    id_medico BIGINT NOT NULL,
    dia_semana INT NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    CONSTRAINT horario_medico_pkey PRIMARY KEY (id),
    CONSTRAINT fk_horario_medico FOREIGN KEY (id_medico) REFERENCES medicos(id)
);