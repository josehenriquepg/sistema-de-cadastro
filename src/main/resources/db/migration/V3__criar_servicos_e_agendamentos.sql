CREATE TABLE petshop.servicos (
    id UUID PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    preco NUMERIC(10,2) NOT NULL CHECK (preco >= 0),
    duracao_minutos INTEGER NOT NULL CHECK (duracao_minutos BETWEEN 1 AND 1440),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    versao BIGINT NOT NULL DEFAULT 0
);
-- Todas as alterações da agenda bloqueiam esta linha na mesma transação.
CREATE TABLE petshop.controle_agenda (id INTEGER PRIMARY KEY CHECK (id = 1));
INSERT INTO petshop.controle_agenda(id) VALUES (1);
CREATE TABLE petshop.agendamentos (
    id UUID PRIMARY KEY,
    pet_id UUID NOT NULL REFERENCES petshop.pets(id) ON DELETE RESTRICT,
    servico_id UUID NOT NULL REFERENCES petshop.servicos(id) ON DELETE RESTRICT,
    inicio TIMESTAMP WITH TIME ZONE NOT NULL,
    fim TIMESTAMP WITH TIME ZONE NOT NULL,
    valor_cobrado NUMERIC(10,2) NOT NULL CHECK (valor_cobrado >= 0),
    duracao_minutos INTEGER NOT NULL CHECK (duracao_minutos BETWEEN 1 AND 1440),
    situacao VARCHAR(20) NOT NULL CHECK (situacao IN ('AGENDADO','CONCLUIDO','CANCELADO')),
    versao BIGINT NOT NULL DEFAULT 0,
    CHECK (fim = inicio + duracao_minutos * INTERVAL '1 minute')
);
CREATE INDEX idx_agendamentos_intervalo ON petshop.agendamentos(inicio, fim) WHERE situacao <> 'CANCELADO';
CREATE INDEX idx_agendamentos_pet ON petshop.agendamentos(pet_id, inicio);
CREATE INDEX idx_agendamentos_servico ON petshop.agendamentos(servico_id);
