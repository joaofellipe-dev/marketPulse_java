package dev.marketpulse.api.repository;

import dev.marketpulse.api.dominio.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RepositoriosTests {

    @Autowired IndicadorRepository indicadores;
    @Autowired ValorIndicadorRepository valores;
    @Autowired ExecucaoColetaRepository execucoes;

    private Indicador cadastrar() {
        return indicadores.salvar(new Indicador(null, "Teste", null, "Teste", UUID.randomUUID().toString(),
                "%", Periodicidade.DIARIA, true));
    }

    @Test
    void atualizaEDesativaSemExcluir() {
        var i = cadastrar();
        assertEquals(i, indicadores.buscarPorFonteECodigoExterno(i.fonte(), i.codigoExterno()).orElseThrow());
        assertTrue(indicadores.listarAtivos().contains(i));
        var alterado = new Indicador(i.id(), "Novo", "Descrição", i.fonte(), i.codigoExterno(),
                "%", Periodicidade.MENSAL, true);
        assertTrue(indicadores.atualizar(alterado));
        assertTrue(indicadores.listarTodos().contains(alterado));
        assertTrue(indicadores.desativar(i.id()));
        assertFalse(indicadores.buscarPorId(i.id()).orElseThrow().ativo());
        assertTrue(indicadores.listarAtivos().stream().noneMatch(a -> a.id().equals(i.id())));
    }

    @Test
    void consultaHistoricoSemDuplicarDatas() {
        var id = cadastrar().id();
        var data = LocalDate.of(2026, 1, 1);
        var instante = Instant.parse("2026-01-02T12:00:00Z");
        var valor = new ValorIndicador(null, id, data, new BigDecimal("-0.12345678"), instante);
        var salvo = valores.salvar(valor);
        assertEquals(instante, salvo.dataColeta());
        assertEquals(valor.valor(), salvo.valor());
        assertEquals(salvo, valores.buscarPorId(salvo.id()).orElseThrow());
        assertEquals(salvo, valores.buscarPorIndicadorEData(id, data).orElseThrow());
        assertEquals(java.util.List.of(salvo), valores.listarPorPeriodo(id, data, data));
        assertThrows(DuplicateKeyException.class, () -> valores.salvar(valor));
    }

    @Test
    void registraConclusaoEFalhaSemSobrescreverExecucoesFinalizadas() {
        var id = cadastrar().id();
        var inicio = Instant.parse("2026-01-01T12:00:00Z");
        var fim = inicio.plusSeconds(5);
        var a = execucoes.criarPendente(id, TipoDisparo.MANUAL);
        assertEquals(StatusColeta.PENDENTE, a.status());
        assertFalse(execucoes.concluir(a.id(), fim, 1));
        assertTrue(execucoes.iniciar(a.id(), inicio));
        assertFalse(execucoes.iniciar(a.id(), inicio));
        assertTrue(execucoes.concluir(a.id(), fim, 1));
        assertFalse(execucoes.registrarFalha(a.id(), fim, 0, "Erro"));
        assertEquals(new ExecucaoColeta(a.id(), id, inicio, fim, StatusColeta.CONCLUIDA,
                TipoDisparo.MANUAL, 1, null), execucoes.buscarPorId(a.id()).orElseThrow());
        var b = execucoes.criarPendente(id, TipoDisparo.AUTOMATICO);
        assertTrue(execucoes.iniciar(b.id(), inicio));
        assertTrue(execucoes.registrarFalha(b.id(), fim, 0, "Erro"));
        var falha = execucoes.listarPorIndicador(id).getFirst();
        assertEquals(StatusColeta.FALHA, falha.status());
        assertEquals("Erro", falha.mensagemErro());
    }
}
