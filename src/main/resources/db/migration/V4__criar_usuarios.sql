CREATE TABLE petshop.usuarios (
    id UUID PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(20) NOT NULL CHECK (perfil IN ('ADMIN', 'ATENDENTE')),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    versao_token BIGINT NOT NULL DEFAULT 0,
    versao BIGINT NOT NULL DEFAULT 0,
    CHECK (email = lower(email))
);
CREATE TABLE petshop.controle_usuarios (id INTEGER PRIMARY KEY CHECK (id = 1));
INSERT INTO petshop.controle_usuarios(id) VALUES (1);
