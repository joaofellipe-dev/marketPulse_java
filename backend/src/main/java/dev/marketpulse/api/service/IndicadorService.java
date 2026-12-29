package dev.marketpulse.api.service;

import dev.marketpulse.api.dominio.Indicador;
import dev.marketpulse.api.exception.IndicadorDuplicadoException;
import dev.marketpulse.api.exception.IndicadorNaoEncontradoException;
import dev.marketpulse.api.repository.IndicadorRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class IndicadorService {

    private final IndicadorRepository repositorio;

    public IndicadorService(IndicadorRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional
    public Indicador cadastrar(Indicador indicador) {
        validar(indicador);
        Assert.isNull(indicador.id(), "O ID é gerado automaticamente no cadastro.");
        try {
            return repositorio.salvar(indicador);
        } catch (DuplicateKeyException erro) {
            throw new IndicadorDuplicadoException(indicador.fonte(), indicador.codigoExterno(), erro);
        }
    }

    public Indicador buscarPorId(Long id) {
        validarId(id);
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new IndicadorNaoEncontradoException(id));
    }

    public List<Indicador> listarTodos() {
        return repositorio.listarTodos();
    }

    public List<Indicador> listarAtivos() {
        return repositorio.listarAtivos();
    }

    @Transactional
    public Indicador atualizar(Indicador indicador) {
        validar(indicador);
        validarId(indicador.id());
        try {
            if (!repositorio.atualizar(indicador)) {
                throw new IndicadorNaoEncontradoException(indicador.id());
            }
            return indicador;
        } catch (DuplicateKeyException erro) {
            throw new IndicadorDuplicadoException(indicador.fonte(), indicador.codigoExterno(), erro);
        }
    }

    @Transactional
    public void desativar(Long id) {
        validarId(id);
        // O UPDATE também retorna zero quando o indicador já está inativo.
        if (!repositorio.desativar(id)) {
            buscarPorId(id);
        }
    }

    private static void validarId(Long id) {
        Assert.isTrue(id != null && id > 0, "O ID deve ser positivo.");
    }

    private static void validar(Indicador indicador) {
        Assert.notNull(indicador, "O indicador é obrigatório.");
        validarTexto(indicador.nome(), "Nome", 100);
        validarTexto(indicador.fonte(), "Fonte", 100);
        validarTexto(indicador.codigoExterno(), "Código externo", 100);
        validarTexto(indicador.unidadeMedida(), "Unidade de medida", 30);
        Assert.notNull(indicador.periodicidade(), "A periodicidade é obrigatória.");
        if (indicador.descricao() != null) {
            validarTamanho(indicador.descricao(), "Descrição", 500);
        }
    }

    private static void validarTexto(String valor, String campo, int limite) {
        Assert.hasText(valor, campo + " é obrigatório.");
        validarTamanho(valor, campo, limite);
    }

    private static void validarTamanho(String valor, String campo, int limite) {
        Assert.isTrue(valor.codePointCount(0, valor.length()) <= limite,
                campo + " deve ter no máximo " + limite + " caracteres.");
    }
}
