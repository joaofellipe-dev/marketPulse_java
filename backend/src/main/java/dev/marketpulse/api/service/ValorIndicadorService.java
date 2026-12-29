package dev.marketpulse.api.service;

import dev.marketpulse.api.dominio.ValorIndicador;
import dev.marketpulse.api.exception.ValorIndicadorDuplicadoException;
import dev.marketpulse.api.exception.ValorIndicadorNaoEncontradoException;
import dev.marketpulse.api.repository.ValorIndicadorRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ValorIndicadorService {

    private final ValorIndicadorRepository repositorio;
    private final IndicadorService indicadorService;

    public ValorIndicadorService(ValorIndicadorRepository repositorio, IndicadorService indicadorService) {
        this.repositorio = repositorio;
        this.indicadorService = indicadorService;
    }

    @Transactional
    public ValorIndicador cadastrar(ValorIndicador valor) {
        Assert.notNull(valor, "O valor do indicador é obrigatório.");
        Assert.isNull(valor.id(), "O ID é gerado automaticamente no cadastro.");
        Assert.notNull(valor.dataReferencia(), "A data de referência é obrigatória.");
        Assert.notNull(valor.dataColeta(), "A data de coleta é obrigatória.");
        validarValor(valor.valor());
        indicadorService.buscarPorId(valor.indicadorId());

        try {
            return repositorio.salvar(valor);
        } catch (DuplicateKeyException erro) {
            throw new ValorIndicadorDuplicadoException(valor.indicadorId(), valor.dataReferencia(), erro);
        }
    }

    public ValorIndicador buscarPorId(Long id) {
        Assert.isTrue(id != null && id > 0, "O ID do valor deve ser positivo.");
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new ValorIndicadorNaoEncontradoException(id));
    }

    public ValorIndicador buscarPorIndicadorEData(Long indicadorId, LocalDate data) {
        Assert.notNull(data, "A data de referência é obrigatória.");
        indicadorService.buscarPorId(indicadorId);
        return repositorio.buscarPorIndicadorEData(indicadorId, data)
                .orElseThrow(() -> new ValorIndicadorNaoEncontradoException(indicadorId, data));
    }

    public List<ValorIndicador> listarPorPeriodo(Long indicadorId, LocalDate inicio, LocalDate fim) {
        Assert.notNull(inicio, "A data inicial é obrigatória.");
        Assert.notNull(fim, "A data final é obrigatória.");
        Assert.isTrue(!inicio.isAfter(fim), "A data inicial não pode ser posterior à data final.");
        indicadorService.buscarPorId(indicadorId);
        return repositorio.listarPorPeriodo(indicadorId, inicio, fim);
    }

    private static void validarValor(BigDecimal valor) {
        Assert.notNull(valor, "O valor numérico é obrigatório.");
        // DECIMAL(20,8) comporta 12 dígitos inteiros e 8 decimais, sem arredondamento.
        BigDecimal numero = valor.stripTrailingZeros();
        Assert.isTrue(numero.scale() <= 8 && (long) numero.precision() - numero.scale() <= 12,
                "O valor deve ter no máximo 12 dígitos inteiros e 8 casas decimais.");
    }
}
