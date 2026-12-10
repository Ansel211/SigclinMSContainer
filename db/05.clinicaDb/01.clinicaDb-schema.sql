-- Inicializacion automatica
-- Las secuencias y el esquema auditoria se crean en postgres-init/Clinica/00-init.sql
DROP TABLE IF EXISTS detalle_receta;
DROP TABLE IF EXISTS receta_medica;
DROP TABLE IF EXISTS historia_clinica;
DROP TABLE IF EXISTS auditoria.cambio;
DROP TABLE IF EXISTS auditoria.evento;

-- id_paciente / id_medico referencian a pacientes_db y medicos_db (otros microservicios): sin FK
CREATE TABLE IF NOT EXISTS receta_medica (
    id BIGINT NOT NULL DEFAULT nextval('receta_medica_id_seq'),
    fecha_emision DATE NOT NULL,
    fecha_firma TIMESTAMP NOT NULL,
    diagnostico TEXT NOT NULL,
    indicaciones_generales TEXT,
    codigo_validacion VARCHAR(255) NOT NULL,
    firmada BOOLEAN NOT NULL DEFAULT TRUE,
    id_paciente BIGINT NOT NULL,
    id_medico BIGINT NOT NULL,
    CONSTRAINT receta_medica_pkey PRIMARY KEY (id),
    CONSTRAINT receta_medica_codigo_validacion_key UNIQUE (codigo_validacion)
);

CREATE TABLE IF NOT EXISTS detalle_receta (
    id BIGINT NOT NULL DEFAULT nextval('detalle_receta_id_seq'),
    medicamento VARCHAR(255) NOT NULL,
    dosis VARCHAR(255) NOT NULL,
    frecuencia VARCHAR(255) NOT NULL,
    duracion VARCHAR(255) NOT NULL,
    indicaciones VARCHAR(255),
    id_receta BIGINT NOT NULL,
    CONSTRAINT detalle_receta_pkey PRIMARY KEY (id),
    CONSTRAINT fk_detalle_receta_receta FOREIGN KEY (id_receta) REFERENCES receta_medica (id)
);

CREATE TABLE IF NOT EXISTS historia_clinica (
    id BIGINT NOT NULL DEFAULT nextval('historia_clinica_id_seq'),
    fecha_atencion DATE NOT NULL,
    anamnesis TEXT NOT NULL,
    diagnostico TEXT NOT NULL,
    tratamiento TEXT,
    id_paciente BIGINT NOT NULL,
    id_medico BIGINT NOT NULL,
    CONSTRAINT historia_clinica_pkey PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_receta_medica_paciente ON receta_medica (id_paciente);
CREATE INDEX IF NOT EXISTS idx_detalle_receta_receta ON detalle_receta (id_receta);
CREATE INDEX IF NOT EXISTS idx_historia_clinica_paciente ON historia_clinica (id_paciente);

-- Auditoria (migrada del monolito). email_usuario guarda la cabecera X-User-Email del Gateway.
CREATE TABLE IF NOT EXISTS auditoria.evento (
    id_evento BIGINT NOT NULL DEFAULT nextval('auditoria.evento_id_evento_seq'),
    nombre_esquema VARCHAR(100) NOT NULL,
    nombre_tabla VARCHAR(100) NOT NULL,
    id_registro VARCHAR(150) NOT NULL,
    id_usuario BIGINT NOT NULL,
    email_usuario VARCHAR(255),
    modulo VARCHAR(100),
    operacion VARCHAR(30) NOT NULL,
    fecha_evento TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ip_origen INET,
    metodo_http VARCHAR(10),
    endpoint VARCHAR(500),
    codigo_http INTEGER,
    resultado VARCHAR(30) NOT NULL,
    motivo VARCHAR(500),
    id_interaccion UUID,
    version_aplicacion VARCHAR(50),
    CONSTRAINT evento_pkey PRIMARY KEY (id_evento)
);

CREATE TABLE IF NOT EXISTS auditoria.cambio (
    id_cambio BIGINT NOT NULL DEFAULT nextval('auditoria.cambio_id_cambio_seq'),
    id_evento BIGINT NOT NULL,
    nombre_campo VARCHAR(150) NOT NULL,
    valor_anterior TEXT,
    valor_nuevo TEXT,
    CONSTRAINT cambio_pkey PRIMARY KEY (id_cambio),
    CONSTRAINT fk_cambio_evento FOREIGN KEY (id_evento) REFERENCES auditoria.evento (id_evento)
);

CREATE INDEX IF NOT EXISTS idx_cambio_evento ON auditoria.cambio (id_evento);
