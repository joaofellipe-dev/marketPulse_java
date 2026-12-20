CREATE TABLE execucao_coleta (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    indicador_id BIGINT NOT NULL REFERENCES indicador (id) ON DELETE RESTRICT,
    inicio TIMESTAMPTZ,
    fim TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    tipo_disparo VARCHAR(20) NOT NULL,
    registros_processados INTEGER NOT NULL DEFAULT 0,
    mensagem_erro TEXT,

    CONSTRAINT ck_execucao_tipo_disparo CHECK (tipo_disparo IN ('MANUAL', 'AUTOMATICO')),
    CONSTRAINT ck_execucao_registros CHECK (registros_processados >= 0),
    CONSTRAINT ck_execucao_status_datas CHECK (
        (status = 'PENDENTE' AND fim IS NULL)
        OR (status = 'EXECUTANDO' AND inicio IS NOT NULL AND fim IS NULL)
        OR (status IN ('CONCLUIDA', 'FALHA') AND inicio IS NOT NULL AND fim IS NOT NULL)
    )
);
