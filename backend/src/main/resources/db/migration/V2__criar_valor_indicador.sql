CREATE TABLE valor_indicador (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    indicador_id BIGINT NOT NULL REFERENCES indicador (id) ON DELETE RESTRICT,
    data_referencia DATE NOT NULL,
    valor DECIMAL(20, 8) NOT NULL,
    data_coleta TIMESTAMPTZ NOT NULL,

    CONSTRAINT uq_valor_indicador_data UNIQUE (indicador_id, data_referencia)
);
