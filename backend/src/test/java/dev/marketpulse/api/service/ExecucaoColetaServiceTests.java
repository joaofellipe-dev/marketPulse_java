package dev.marketpulse.api.service;

import dev.marketpulse.api.dominio.ExecucaoColeta;
import dev.marketpulse.api.dominio.Indicador;
import dev.marketpulse.api.dominio.Periodicidade;
import dev.marketpulse.api.dominio.StatusColeta;
import dev.marketpulse.api.dominio.TipoDisparo;
import dev.marketpulse.api.exception.ExecucaoColetaNaoEncontradaException;
import dev.marketpulse.api.exception.IndicadorInativoException;
import dev.marketpulse.api.exception.IndicadorNaoEncontradoException;
import dev.marketpulse.api.exception.TransicaoColetaInvalidaException;
import dev.marketpulse.api.repository.ExecucaoColetaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static dev.marketpulse.api.dominio.StatusColeta.*;
import static dev.marketpulse.api.dominio.TipoDisparo.MANUAL;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExecucaoColetaServiceTests {

    private static final Instant INICIO = Instant.parse("2026-01-05T12:00:00Z");
    private static final Instant FIM = INICIO.plusSeconds(10);

    @Mock
    private ExecucaoColetaRepository repositorio;

    @Mock
    private IndicadorService indicadorService;

    @InjectMocks
    private ExecucaoColetaService service;

    private void simularIndicador(boolean ativo) {
        var indicador = new Indicador(1L, "Taxa", null, "BCB", "123", "%", Periodicidade.DIARIA, ativo);
        when(indicadorService.buscarPorId(1L)).thenReturn(indicador);
    }

    private ExecucaoColeta execucao(StatusColeta status) {
        Instant inicio = status == PENDENTE ? null : INICIO;
        Instant fim = status == CONCLUIDA || status == FALHA ? FIM : null;
        return new ExecucaoColeta(7L, 1L, inicio, fim, status, MANUAL, 0, null);
    }

    private void simularStatus(StatusColeta status) {
        when(repositorio.buscarPorId(7L)).thenReturn(Optional.of(execucao(status)));
    }

    @ParameterizedTest
    @EnumSource(TipoDisparo.class)
    void criaPendenteParaIndicadorAtivo(TipoDisparo tipo) {
        simularIndicador(true);
        var pendente = new ExecucaoColeta(7L, 1L, null, null, PENDENTE, tipo, 0, null);
        when(repositorio.criarPendente(1L, tipo)).thenReturn(pendente);
        assertEquals(pendente, service.criarPendente(1L, tipo));
    }

    @Test
    void exigeTipoDisparo() {
        assertThrows(IllegalArgumentException.class, () -> service.criarPendente(1L, null));
        verifyNoInteractions(indicadorService, repositorio);
    }

    @Test
    void rejeitaIndicadorInexistente() {
        when(indicadorService.buscarPorId(1L)).thenThrow(new IndicadorNaoEncontradoException(1L));
        assertThrows(IndicadorNaoEncontradoException.class, () -> service.criarPendente(1L, MANUAL));
        assertThrows(IndicadorNaoEncontradoException.class, () -> service.listarPorIndicador(1L));
        verifyNoInteractions(repositorio);
    }

    @Test
    void impedeNovaColetaDeIndicadorInativo() {
        simularIndicador(false);
        assertThrows(IndicadorInativoException.class, () -> service.criarPendente(1L, MANUAL));
        verifyNoInteractions(repositorio);
    }

    @Test
    void permiteConsultarHistoricoDeIndicadorInativo() {
        simularIndicador(false);
        var historico = List.of(execucao(CONCLUIDA));
        when(repositorio.listarPorIndicador(1L)).thenReturn(historico);
        assertEquals(historico, service.listarPorIndicador(1L));
    }

    @Test
    void buscaExecucaoPorId() {
        simularStatus(EXECUTANDO);
        assertEquals(execucao(EXECUTANDO), service.buscarPorId(7L));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1})
    void rejeitaIdInvalido(Long id) {
        assertThrows(IllegalArgumentException.class, () -> service.buscarPorId(id));
        verifyNoInteractions(repositorio);
    }

    @Test
    void informaQuandoExecucaoNaoExiste() {
        assertThrows(ExecucaoColetaNaoEncontradaException.class, () -> service.buscarPorId(7L));
        assertThrows(ExecucaoColetaNaoEncontradaException.class, () -> service.iniciar(7L, INICIO));
        assertThrows(ExecucaoColetaNaoEncontradaException.class, () -> service.concluir(7L, FIM, 0));
        assertThrows(ExecucaoColetaNaoEncontradaException.class, () -> service.registrarFalha(7L, FIM, 0, null));
    }

    @Test
    void iniciaExecucaoPendente() {
        simularStatus(PENDENTE);
        simularIndicador(true);
        when(repositorio.iniciar(7L, INICIO)).thenReturn(true);
        service.iniciar(7L, INICIO);
        verify(repositorio).iniciar(7L, INICIO);
    }

    @Test
    void impedeInicioSeIndicadorFoiDesativadoDepoisDaCriacao() {
        simularStatus(PENDENTE);
        simularIndicador(false);
        assertThrows(IndicadorInativoException.class, () -> service.iniciar(7L, INICIO));
        verify(repositorio, never()).iniciar(anyLong(), any());
    }

    @ParameterizedTest
    @EnumSource(value = StatusColeta.class, names = "PENDENTE", mode = EnumSource.Mode.EXCLUDE)
    void naoReiniciaExecucao(StatusColeta status) {
        simularStatus(status);
        assertThrows(TransicaoColetaInvalidaException.class, () -> service.iniciar(7L, INICIO));
        verify(repositorio, never()).iniciar(anyLong(), any());
    }

    @ParameterizedTest
    @EnumSource(value = StatusColeta.class, names = "EXECUTANDO", mode = EnumSource.Mode.EXCLUDE)
    void exigeExecucaoEmAndamentoParaFinalizar(StatusColeta status) {
        simularStatus(status);
        assertThrows(TransicaoColetaInvalidaException.class, () -> service.concluir(7L, FIM, 2));
        assertThrows(TransicaoColetaInvalidaException.class, () -> service.registrarFalha(7L, FIM, 0, null));
        verify(repositorio, never()).concluir(anyLong(), any(), anyInt());
        verify(repositorio, never()).registrarFalha(anyLong(), any(), anyInt(), any());
    }

    @Test
    void permiteConclusaoImediataSemRegistros() {
        simularStatus(EXECUTANDO);
        when(repositorio.concluir(7L, INICIO, 0)).thenReturn(true);
        service.concluir(7L, INICIO, 0);
        verify(repositorio).concluir(7L, INICIO, 0);
        verifyNoInteractions(indicadorService);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "Tempo de espera esgotado")
    void registraFalhaComContagemParcialEMensagemOpcional(String erro) {
        simularStatus(EXECUTANDO);
        when(repositorio.registrarFalha(7L, FIM, 3, erro)).thenReturn(true);
        service.registrarFalha(7L, FIM, 3, erro);
        verify(repositorio).registrarFalha(7L, FIM, 3, erro);
    }

    @Test
    void rejeitaHorariosAusentesEContagemNegativa() {
        assertThrows(IllegalArgumentException.class, () -> service.iniciar(7L, null));
        assertThrows(IllegalArgumentException.class, () -> service.concluir(7L, null, 0));
        assertThrows(IllegalArgumentException.class, () -> service.registrarFalha(7L, null, 0, null));
        assertThrows(IllegalArgumentException.class, () -> service.concluir(7L, FIM, -1));
        assertThrows(IllegalArgumentException.class, () -> service.registrarFalha(7L, FIM, -1, null));
        verifyNoInteractions(repositorio);
    }

    @Test
    void rejeitaFimAnteriorAoInicio() {
        simularStatus(EXECUTANDO);
        Instant antes = INICIO.minusSeconds(1);
        assertThrows(IllegalArgumentException.class, () -> service.concluir(7L, antes, 0));
        assertThrows(IllegalArgumentException.class, () -> service.registrarFalha(7L, antes, 0, null));
        verify(repositorio, never()).concluir(anyLong(), any(), anyInt());
        verify(repositorio, never()).registrarFalha(anyLong(), any(), anyInt(), any());
    }

    @Test
    void detectaInicioConcorrente() {
        simularStatus(PENDENTE);
        simularIndicador(true);
        when(repositorio.iniciar(7L, INICIO)).thenReturn(false);
        assertThrows(TransicaoColetaInvalidaException.class, () -> service.iniciar(7L, INICIO));
    }

    @Test
    void detectaFinalizacaoConcorrente() {
        simularStatus(EXECUTANDO);
        when(repositorio.concluir(7L, FIM, 2)).thenReturn(false);
        when(repositorio.registrarFalha(7L, FIM, 1, null)).thenReturn(false);
        assertThrows(TransicaoColetaInvalidaException.class, () -> service.concluir(7L, FIM, 2));
        assertThrows(TransicaoColetaInvalidaException.class, () -> service.registrarFalha(7L, FIM, 1, null));
    }
}
