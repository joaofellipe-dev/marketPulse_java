package dev.marketpulse.api.exception;

import java.time.LocalDate;

public class ValorIndicadorNaoEncontradoException extends RuntimeException {

    public ValorIndicadorNaoEncontradoException(Long id) {
        super("Valor de indicador de ID " + id + " não encontrado.");
    }

    public ValorIndicadorNaoEncontradoException(Long indicadorId, LocalDate data) {
        super("Nenhum valor encontrado para o indicador " + indicadorId + " na data " + data + ".");
    }
}
