package dev.marketpulse.api.service;

import dev.marketpulse.api.dominio.Indicador;
import dev.marketpulse.api.exception.IndicadorDuplicadoException;
import dev.marketpulse.api.exception.IndicadorNaoEncontradoException;
import dev.marketpulse.api.repository.IndicadorRepository;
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

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static dev.marketpulse.api.dominio.Periodicidade.DIARIA;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IndicadorServiceTests {

    @Mock
    private IndicadorRepository repositorio;

    @InjectMocks
    private IndicadorService service;

    private final Indicador novo = indicador(null, true);
    private final Indicador ativo = indicador(1L, true);
    private final Indicador inativo = indicador(2L, false);

    private static Indicador indicador(Long id, boolean ativo) {
        return new Indicador(id, "Taxa", null, "BCB", "123", "%", DIARIA, ativo);
    }

    @Test
    void cadastraSemDescricaoERetornaIdGerado() {
        when(repositorio.salvar(novo)).thenReturn(ativo);
        assertEquals(ativo, service.cadastrar(novo));
    }

    @Test
    void exigeIdSomenteNaAtualizacao() {
        assertThrows(IllegalArgumentException.class, () -> service.cadastrar(ativo));
        assertThrows(IllegalArgumentException.class, () -> service.atualizar(novo));
        verifyNoInteractions(repositorio);
    }

    static Stream<Indicador> indicadoresInvalidos() {
        String longo = "x".repeat(101);
        return Stream.of(
                new Indicador(null, " ", null, "BCB", "123", "%", DIARIA, true),
                new Indicador(null, longo, null, "BCB", "123", "%", DIARIA, true),
                new Indicador(null, "Taxa", "x".repeat(501), "BCB", "123", "%", DIARIA, true),
                new Indicador(null, "Taxa", null, null, "123", "%", DIARIA, true),
                new Indicador(null, "Taxa", null, longo, "123", "%", DIARIA, true),
                new Indicador(null, "Taxa", null, "BCB", "", "%", DIARIA, true),
                new Indicador(null, "Taxa", null, "BCB", longo, "%", DIARIA, true),
                new Indicador(null, "Taxa", null, "BCB", "123", " ", DIARIA, true),
                new Indicador(null, "Taxa", null, "BCB", "123", "x".repeat(31), DIARIA, true),
                new Indicador(null, "Taxa", null, "BCB", "123", "%", null, true));
    }

    @ParameterizedTest
    @NullSource
    @MethodSource("indicadoresInvalidos")
    void rejeitaCadastroInvalidoAntesDePersistir(Indicador indicador) {
        assertThrows(IllegalArgumentException.class, () -> service.cadastrar(indicador));
        verifyNoInteractions(repositorio);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1})
    void rejeitaIdInvalido(Long id) {
        assertThrows(IllegalArgumentException.class, () -> service.buscarPorId(id));
        assertThrows(IllegalArgumentException.class, () -> service.desativar(id));
        assertThrows(IllegalArgumentException.class, () -> service.atualizar(indicador(id, true)));
        verifyNoInteractions(repositorio);
    }

    @Test
    void traduzDuplicidadeNoCadastro() {
        var erro = new DuplicateKeyException("uq_indicador_fonte_codigo");
        when(repositorio.salvar(novo)).thenThrow(erro);
        var excecao = assertThrows(IndicadorDuplicadoException.class, () -> service.cadastrar(novo));
        assertSame(erro, excecao.getCause());
    }

    @Test
    void buscaPorId() {
        when(repositorio.buscarPorId(1L)).thenReturn(Optional.of(ativo));
        assertEquals(ativo, service.buscarPorId(1L));
    }

    @Test
    void distingueListagemCompletaDeAtivos() {
        when(repositorio.listarTodos()).thenReturn(List.of(ativo, inativo));
        when(repositorio.listarAtivos()).thenReturn(List.of(ativo));
        assertEquals(List.of(ativo, inativo), service.listarTodos());
        assertEquals(List.of(ativo), service.listarAtivos());
    }

    @Test
    void atualizaIndicadorExistente() {
        when(repositorio.atualizar(ativo)).thenReturn(true);
        assertEquals(ativo, service.atualizar(ativo));
    }

    @Test
    void traduzDuplicidadeNaAtualizacao() {
        when(repositorio.atualizar(ativo)).thenThrow(new DuplicateKeyException("uq_indicador_fonte_codigo"));
        assertThrows(IndicadorDuplicadoException.class, () -> service.atualizar(ativo));
    }

    @Test
    void informaQuandoIndicadorNaoExiste() {
        assertThrows(IndicadorNaoEncontradoException.class, () -> service.buscarPorId(1L));
        assertThrows(IndicadorNaoEncontradoException.class, () -> service.atualizar(ativo));
        assertThrows(IndicadorNaoEncontradoException.class, () -> service.desativar(1L));
    }

    @Test
    void desativaSemConsultaAdicional() {
        when(repositorio.desativar(1L)).thenReturn(true);
        service.desativar(1L);
        verify(repositorio).desativar(1L);
        verifyNoMoreInteractions(repositorio);
    }

    @Test
    void aceitaDesativacaoRepetida() {
        when(repositorio.buscarPorId(2L)).thenReturn(Optional.of(inativo));
        assertDoesNotThrow(() -> service.desativar(2L));
    }
}
