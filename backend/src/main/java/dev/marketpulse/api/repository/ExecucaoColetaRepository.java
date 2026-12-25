package dev.marketpulse.api.repository;

import dev.marketpulse.api.dominio.ExecucaoColeta;
import dev.marketpulse.api.dominio.StatusColeta;
import dev.marketpulse.api.dominio.TipoDisparo;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class ExecucaoColetaRepository {

    private final JdbcClient jdbc;

    public ExecucaoColetaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public ExecucaoColeta criarPendente(Long indicadorId, TipoDisparo tipoDisparo) {
        return jdbc.sql("""
                INSERT INTO execucao_coleta (indicador_id, tipo_disparo)
                VALUES (:indicadorId, :tipoDisparo)
                RETURNING *
                """)
                .param("indicadorId", indicadorId)
                .param("tipoDisparo", tipoDisparo.name())
                .query(ExecucaoColeta.class).single();
    }

    public Optional<ExecucaoColeta> buscarPorId(Long id) {
        return jdbc.sql("SELECT * FROM execucao_coleta WHERE id = :id")
                .param("id", id)
                .query(ExecucaoColeta.class).optional();
    }

    public List<ExecucaoColeta> listarPorIndicador(Long indicadorId) {
        return jdbc.sql("SELECT * FROM execucao_coleta WHERE indicador_id = :indicadorId ORDER BY id DESC")
                .param("indicadorId", indicadorId)
                .query(ExecucaoColeta.class).list();
    }

    public boolean iniciar(Long id, Instant inicio) {
        return jdbc.sql("""
                UPDATE execucao_coleta SET inicio = :inicio, status = 'EXECUTANDO'
                WHERE id = :id AND status = 'PENDENTE'
                """)
                .param("id", id)
                .param("inicio", Timestamp.from(inicio))
                .update() == 1;
    }

    public boolean concluir(Long id, Instant fim, int registrosProcessados) {
        return finalizar(id, fim, registrosProcessados, StatusColeta.CONCLUIDA, null);
    }

    public boolean registrarFalha(Long id, Instant fim, int registrosProcessados, String mensagemErro) {
        return finalizar(id, fim, registrosProcessados, StatusColeta.FALHA, mensagemErro);
    }

    private boolean finalizar(Long id, Instant fim, int registrosProcessados, StatusColeta status, String erro) {
        return jdbc.sql("""
                UPDATE execucao_coleta
                SET fim = :fim, status = :status, registros_processados = :registros, mensagem_erro = :erro
                WHERE id = :id AND status = 'EXECUTANDO' AND inicio <= :fim
                """)
                .param("id", id)
                .param("fim", Timestamp.from(fim))
                .param("status", status.name())
                .param("registros", registrosProcessados)
                .param("erro", erro)
                .update() == 1;
    }
}
