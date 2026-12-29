package dev.marketpulse.api.exception;

public class IndicadorNaoEncontradoException extends RuntimeException {

    public IndicadorNaoEncontradoException(Long id) {
        super("Indicador de ID " + id + " não encontrado.");
    }
}
