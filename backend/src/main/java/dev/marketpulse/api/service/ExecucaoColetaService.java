package dev.marketpulse.api.service;

import dev.marketpulse.api.dominio.ExecucaoColeta;
import dev.marketpulse.api.dominio.StatusColeta;
import dev.marketpulse.api.dominio.TipoDisparo;
import dev.marketpulse.api.exception.ExecucaoColetaNaoEncontradaException;
import dev.marketpulse.api.exception.IndicadorInativoException;
import dev.marketpulse.api.exception.TransicaoColetaInvalidaException;
import dev.marketpulse.api.repository.ExecucaoColetaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.time.Instant;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ExecucaoColetaService {

    private final ExecucaoColetaRepository repositorio;
    private final IndicadorService indicadorService;

    public ExecucaoColetaService(ExecucaoColetaRepository repositorio, IndicadorService indicadorService) {
        this.repositorio = repositorio;
        this.indicadorService = indicadorService;
    }

    @Transactional
    public ExecucaoColeta criarPendente(Long indicadorId, TipoDisparo tipoDisparo) {
        Assert.notNull(tipoDisparo, "O tipo de disparo é obrigatório.");
        exigirIndicadorAtivo(indicadorId);
        return repositorio.criarPendente(indicadorId, tipoDisparo);
    }

    public ExecucaoColeta buscarPorId(Long id) {
        Assert.isTrue(id != null && id > 0, "O ID da execução deve ser positivo.");
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new ExecucaoColetaNaoEncontradaException(id));
    }

    public List<ExecucaoColeta> listarPorIndicador(Long indicadorId) {
        indicadorService.buscarPorId(indicadorId);
        return repositorio.listarPorIndicador(indicadorId);
    }

    @Transactional
    public void iniciar(Long id, Instant inicio) {
        Assert.notNull(inicio, "O início da execução é obrigatório.");
        ExecucaoColeta execucao = exigirStatus(id, StatusColeta.PENDENTE);
        exigirIndicadorAtivo(execucao.indicadorId());
        if (!repositorio.iniciar(id, inicio)) {
            throw new TransicaoColetaInvalidaException(id, StatusColeta.PENDENTE);
        }
    }

    @Transactional
    public void concluir(Long id, Instant fim, int registrosProcessados) {
        validarFinalizacao(id, fim, registrosProcessados);
        if (!repositorio.concluir(id, fim, registrosProcessados)) {
            throw new TransicaoColetaInvalidaException(id, StatusColeta.EXECUTANDO);
        }
    }

    @Transactional
    public void registrarFalha(Long id, Instant fim, int registrosProcessados, String mensagemErro) {
        validarFinalizacao(id, fim, registrosProcessados);
        if (!repositorio.registrarFalha(id, fim, registrosProcessados, mensagemErro)) {
            throw new TransicaoColetaInvalidaException(id, StatusColeta.EXECUTANDO);
        }
    }

    private void exigirIndicadorAtivo(Long indicadorId) {
        if (!indicadorService.buscarPorId(indicadorId).ativo()) {
            throw new IndicadorInativoException(indicadorId);
        }
    }

    private ExecucaoColeta exigirStatus(Long id, StatusColeta esperado) {
        ExecucaoColeta execucao = buscarPorId(id);
        if (execucao.status() != esperado) {
            throw new TransicaoColetaInvalidaException(id, esperado);
        }
        return execucao;
    }

    private void validarFinalizacao(Long id, Instant fim, int registrosProcessados) {
        Assert.notNull(fim, "O fim da execução é obrigatório.");
        Assert.isTrue(registrosProcessados >= 0, "A quantidade de registros não pode ser negativa.");
        ExecucaoColeta execucao = exigirStatus(id, StatusColeta.EXECUTANDO);
        Assert.isTrue(!fim.isBefore(execucao.inicio()), "O fim não pode ser anterior ao início da execução.");
    }
}
