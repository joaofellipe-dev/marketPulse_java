package dev.marketpulse.api.repository;

import dev.marketpulse.api.dominio.Indicador;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class IndicadorRepository {

    private final JdbcClient jdbc;

    public IndicadorRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Indicador salvar(Indicador indicador) {
        return jdbc.sql("""
                INSERT INTO indicador (nome, descricao, fonte, codigo_externo, unidade_medida, periodicidade, ativo)
                VALUES (:nome, :descricao, :fonte, :codigoExterno, :unidadeMedida, :periodicidade, :ativo)
                RETURNING *
                """)
                .param("nome", indicador.nome())
                .param("descricao", indicador.descricao())
                .param("fonte", indicador.fonte())
                .param("codigoExterno", indicador.codigoExterno())
                .param("unidadeMedida", indicador.unidadeMedida())
                .param("ativo", indicador.ativo())
                .param("periodicidade", indicador.periodicidade().name())
                .query(Indicador.class).single();
    }

    public Optional<Indicador> buscarPorId(Long id) {
        return jdbc.sql("SELECT * FROM indicador WHERE id = :id")
                .param("id", id)
                .query(Indicador.class).optional();
    }

    public Optional<Indicador> buscarPorFonteECodigoExterno(String fonte, String codigoExterno) {
        return jdbc.sql("SELECT * FROM indicador WHERE fonte = :fonte AND codigo_externo = :codigoExterno")
                .param("fonte", fonte)
                .param("codigoExterno", codigoExterno)
                .query(Indicador.class).optional();
    }

    public List<Indicador> listarTodos() {
        return jdbc.sql("SELECT * FROM indicador ORDER BY nome, id")
                .query(Indicador.class).list();
    }

    public List<Indicador> listarAtivos() {
        return jdbc.sql("SELECT * FROM indicador WHERE ativo ORDER BY nome, id")
                .query(Indicador.class).list();
    }

    public boolean atualizar(Indicador indicador) {
        return jdbc.sql("""
                UPDATE indicador
                SET nome = :nome, descricao = :descricao, fonte = :fonte, codigo_externo = :codigoExterno,
                    unidade_medida = :unidadeMedida, periodicidade = :periodicidade, ativo = :ativo
                WHERE id = :id
                """)
                .param("nome", indicador.nome())
                .param("descricao", indicador.descricao())
                .param("fonte", indicador.fonte())
                .param("codigoExterno", indicador.codigoExterno())
                .param("unidadeMedida", indicador.unidadeMedida())
                .param("ativo", indicador.ativo())
                .param("periodicidade", indicador.periodicidade().name())
                .param("id", indicador.id())
                .update() == 1;
    }

    public boolean desativar(Long id) {
        return jdbc.sql("UPDATE indicador SET ativo = FALSE WHERE id = :id AND ativo")
                .param("id", id).update() == 1;
    }
}
