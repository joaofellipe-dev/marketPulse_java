package dev.marketpulse.api.exception;

public class IndicadorInativoException extends RuntimeException {

    public IndicadorInativoException(Long id) {
        super("O indicador " + id + " está inativo e não pode receber novas coletas.");
    }
}
