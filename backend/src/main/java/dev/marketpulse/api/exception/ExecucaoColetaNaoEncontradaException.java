package dev.marketpulse.api.exception;

public class ExecucaoColetaNaoEncontradaException extends RuntimeException {

    public ExecucaoColetaNaoEncontradaException(Long id) {
        super("Execução de coleta de ID " + id + " não encontrada.");
    }
}
