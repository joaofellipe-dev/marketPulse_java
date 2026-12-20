package dev.marketpulse.api.dominio;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ValorIndicador(
        Long id,
        Long indicadorId,
        LocalDate dataReferencia,
        BigDecimal valor,
        Instant dataColeta
) {}
