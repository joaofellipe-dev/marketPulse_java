package dev.marketpulse.api.dominio;

public record Indicador(
        Long id,
        String nome,
        String descricao,
        String fonte,
        String codigoExterno,
        String unidadeMedida,
        Periodicidade periodicidade,
        boolean ativo
) {}
