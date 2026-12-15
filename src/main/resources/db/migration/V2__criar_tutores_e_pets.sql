CREATE TABLE petshop.tutores (
    id UUID PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    telefone VARCHAR(30) NOT NULL,
    email VARCHAR(254) NOT NULL,
    endereco VARCHAR(500) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    versao BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE petshop.pets (
    id UUID PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    especie VARCHAR(60) NOT NULL,
    raca VARCHAR(120),
    data_nascimento DATE,
    peso NUMERIC(8,3) CHECK (peso > 0),
    observacoes VARCHAR(2000),
    tutor_id UUID NOT NULL REFERENCES petshop.tutores(id) ON DELETE RESTRICT,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    versao BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_pets_tutor ON petshop.pets(tutor_id);
CREATE INDEX idx_tutores_ativo_id ON petshop.tutores(ativo, id);
CREATE INDEX idx_pets_ativo_id ON petshop.pets(ativo, id);
