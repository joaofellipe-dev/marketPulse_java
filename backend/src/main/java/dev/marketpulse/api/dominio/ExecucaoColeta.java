package dev.marketpulse.api.dominio;

import java.time.Instant;

public record ExecucaoColeta(
        Long id,
        Long indicadorId,
        Instant inicio,
        Instant fim,
        StatusColeta status,
        TipoDisparo tipoDisparo,
        int registrosProcessados,
        String mensagemErro
) {}
