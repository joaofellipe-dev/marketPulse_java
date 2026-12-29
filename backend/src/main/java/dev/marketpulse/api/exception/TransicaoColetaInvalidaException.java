package dev.marketpulse.api.exception;

import dev.marketpulse.api.dominio.StatusColeta;

public class TransicaoColetaInvalidaException extends RuntimeException {

    public TransicaoColetaInvalidaException(Long id, StatusColeta esperado) {
        super("A execução " + id + " precisa estar no estado " + esperado + " para esta operação.");
    }
}
