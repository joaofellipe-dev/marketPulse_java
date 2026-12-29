package dev.marketpulse.api.service;

import dev.marketpulse.api.dominio.Indicador;
import dev.marketpulse.api.dominio.Periodicidade;
import dev.marketpulse.api.dominio.ValorIndicador;
import dev.marketpulse.api.exception.IndicadorNaoEncontradoException;
import dev.marketpulse.api.exception.ValorIndicadorDuplicadoException;
import dev.marketpulse.api.exception.ValorIndicadorNaoEncontradoException;
import dev.marketpulse.api.repository.ValorIndicadorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ValorIndicadorServiceTests {

    private static final LocalDate DATA = LocalDate.of(2026, 1, 5);
    private static final Instant COLETA = Instant.parse("2026-01-06T12:00:00Z");

    @Mock
    private ValorIndicadorRepository repositorio;

    @Mock
    private IndicadorService indicadorService;

    @InjectMocks
    private ValorIndicadorService service;

    private final ValorIndicador novo = new ValorIndicador(null, 1L, DATA, BigDecimal.ONE, COLETA);
    private final ValorIndicador salvo = new ValorIndicador(7L, 1L, DATA, BigDecimal.ONE, COLETA);

    @ParameterizedTest
    @ValueSource(strings = {"0", "-0.00000001", "1.234567890", "999999999999.99999999", "-999999999999.99999999"})
    void cadastraValoresRepresentaveisSemArredondar(String numero) {
        var valor = new BigDecimal(numero);
        var entrada = new ValorIndicador(null, 1L, DATA, valor, COLETA);
        var esperado = new ValorIndicador(7L, 1L, DATA, valor, COLETA);
        when(repositorio.salvar(entrada)).thenReturn(esperado);

        assertEquals(esperado, service.cadastrar(entrada));
        verify(indicadorService).buscarPorId(1L);
    }

    static Stream<ValorIndicador> valoresInvalidos() {
        return Stream.of(
                new ValorIndicador(7L, 1L, DATA, BigDecimal.ONE, COLETA),
                new ValorIndicador(null, 1L, null, BigDecimal.ONE, COLETA),
                new ValorIndicador(null, 1L, DATA, null, COLETA),
                new ValorIndicador(null, 1L, DATA, BigDecimal.ONE, null),
                new ValorIndicador(null, 1L, DATA, new BigDecimal("0.000000001"), COLETA),
                new ValorIndicador(null, 1L, DATA, new BigDecimal("-1000000000000"), COLETA));
    }

    @ParameterizedTest
    @NullSource
    @MethodSource("valoresInvalidos")
    void rejeitaCadastroInvalidoAntesDePersistir(ValorIndicador valor) {
        assertThrows(IllegalArgumentException.class, () -> service.cadastrar(valor));
        verifyNoInteractions(repositorio, indicadorService);
    }

    @Test
    void traduzDuplicidadeDeIndicadorEDataPreservandoACausa() {
        var erro = new DuplicateKeyException("uq_valor_indicador_data");
        when(repositorio.salvar(novo)).thenThrow(erro);
        var excecao = assertThrows(ValorIndicadorDuplicadoException.class, () -> service.cadastrar(novo));
        assertSame(erro, excecao.getCause());
    }

    @Test
    void impedeCadastroEConsultasParaIndicadorInexistente() {
        when(indicadorService.buscarPorId(1L)).thenThrow(new IndicadorNaoEncontradoException(1L));
        assertThrows(IndicadorNaoEncontradoException.class, () -> service.cadastrar(novo));
        assertThrows(IndicadorNaoEncontradoException.class, () -> service.buscarPorIndicadorEData(1L, DATA));
        assertThrows(IndicadorNaoEncontradoException.class, () -> service.listarPorPeriodo(1L, DATA, DATA));
        verifyNoInteractions(repositorio);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1})
    void rejeitaIdDeValorInvalido(Long id) {
        assertThrows(IllegalArgumentException.class, () -> service.buscarPorId(id));
        verifyNoInteractions(repositorio);
    }

    @Test
    void buscaPorIdDoValor() {
        when(repositorio.buscarPorId(7L)).thenReturn(Optional.of(salvo));
        assertEquals(salvo, service.buscarPorId(7L));
    }

    @Test
    void consultaHistoricoDeIndicadorInativo() {
        var inativo = new Indicador(1L, "Taxa", null, "BCB", "123", "%", Periodicidade.DIARIA, false);
        when(indicadorService.buscarPorId(1L)).thenReturn(inativo);
        when(repositorio.buscarPorIndicadorEData(1L, DATA)).thenReturn(Optional.of(salvo));
        assertEquals(salvo, service.buscarPorIndicadorEData(1L, DATA));
    }

    @Test
    void informaQuandoValorNaoExiste() {
        assertThrows(ValorIndicadorNaoEncontradoException.class, () -> service.buscarPorId(7L));
        assertThrows(ValorIndicadorNaoEncontradoException.class, () -> service.buscarPorIndicadorEData(1L, DATA));
    }

    @Test
    void aceitaPeriodoDeUmDia() {
        when(repositorio.listarPorPeriodo(1L, DATA, DATA)).thenReturn(List.of(salvo));
        assertEquals(List.of(salvo), service.listarPorPeriodo(1L, DATA, DATA));
    }

    @Test
    void retornaListaVaziaParaPeriodoSemValores() {
        assertTrue(service.listarPorPeriodo(1L, DATA, DATA.plusDays(1)).isEmpty());
        verify(repositorio).listarPorPeriodo(1L, DATA, DATA.plusDays(1));
    }

    @Test
    void rejeitaDatasAusentesOuPeriodoInvertido() {
        assertThrows(IllegalArgumentException.class, () -> service.buscarPorIndicadorEData(1L, null));
        assertThrows(IllegalArgumentException.class, () -> service.listarPorPeriodo(1L, null, DATA));
        assertThrows(IllegalArgumentException.class, () -> service.listarPorPeriodo(1L, DATA, null));
        assertThrows(IllegalArgumentException.class, () -> service.listarPorPeriodo(1L, DATA, DATA.minusDays(1)));
        verifyNoInteractions(repositorio, indicadorService);
    }
}
