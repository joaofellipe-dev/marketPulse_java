CREATE TABLE indicador (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    descricao VARCHAR(500),
    fonte VARCHAR(100) NOT NULL,
    codigo_externo VARCHAR(100) NOT NULL,
    unidade_medida VARCHAR(30) NOT NULL,
    periodicidade VARCHAR(20) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT uq_indicador_fonte_codigo UNIQUE (fonte, codigo_externo),
    CONSTRAINT ck_indicador_periodicidade CHECK (
        periodicidade IN ('DIARIA', 'SEMANAL', 'MENSAL', 'ANUAL')
    )
);
