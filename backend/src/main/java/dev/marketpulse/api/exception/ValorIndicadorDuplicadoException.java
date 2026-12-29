package dev.marketpulse.api.exception;

import java.time.LocalDate;

public class ValorIndicadorDuplicadoException extends RuntimeException {

    public ValorIndicadorDuplicadoException(Long indicadorId, LocalDate data, Throwable causa) {
        super("Já existe um valor para o indicador " + indicadorId + " na data " + data + ".", causa);
    }
}
