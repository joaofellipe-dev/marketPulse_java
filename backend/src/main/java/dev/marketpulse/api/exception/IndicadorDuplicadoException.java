package dev.marketpulse.api.exception;

public class IndicadorDuplicadoException extends RuntimeException {

    public IndicadorDuplicadoException(String fonte, String codigoExterno, Throwable causa) {
        super("Já existe um indicador da fonte " + fonte + " com o código " + codigoExterno + ".", causa);
    }
}
