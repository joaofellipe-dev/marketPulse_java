package dev.marketpulse.api.repository;

import dev.marketpulse.api.dominio.ValorIndicador;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class ValorIndicadorRepository {

    private final JdbcClient jdbc;

    public ValorIndicadorRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public ValorIndicador salvar(ValorIndicador valor) {
        return jdbc.sql("""
                INSERT INTO valor_indicador (indicador_id, data_referencia, valor, data_coleta)
                VALUES (:indicadorId, :dataReferencia, :valor, :dataColeta)
                RETURNING *
                """)
                .param("indicadorId", valor.indicadorId())
                .param("dataReferencia", valor.dataReferencia())
                .param("valor", valor.valor())
                .param("dataColeta", Timestamp.from(valor.dataColeta()))
                .query(ValorIndicador.class).single();
    }

    public Optional<ValorIndicador> buscarPorId(Long id) {
        return jdbc.sql("SELECT * FROM valor_indicador WHERE id = :id")
                .param("id", id)
                .query(ValorIndicador.class).optional();
    }

    public Optional<ValorIndicador> buscarPorIndicadorEData(Long indicadorId, LocalDate data) {
        return jdbc.sql("""
                SELECT * FROM valor_indicador
                WHERE indicador_id = :indicadorId AND data_referencia = :data
                """)
                .param("indicadorId", indicadorId)
                .param("data", data)
                .query(ValorIndicador.class).optional();
    }

    public List<ValorIndicador> listarPorPeriodo(Long indicadorId, LocalDate inicio, LocalDate fim) {
        return jdbc.sql("""
                SELECT * FROM valor_indicador
                WHERE indicador_id = :indicadorId AND data_referencia BETWEEN :inicio AND :fim
                ORDER BY data_referencia
                """)
                .param("indicadorId", indicadorId)
                .param("inicio", inicio)
                .param("fim", fim)
                .query(ValorIndicador.class).list();
    }
}
