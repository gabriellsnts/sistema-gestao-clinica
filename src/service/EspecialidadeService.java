package service;

import enums.TipoOperacao;
import exception.EntidadeNaoEncontradaException;
import exception.RegraNegocioException;
import model.Especialidade;
import structures.ListaDuplamenteEncadeada;

import java.util.List;
import java.util.Optional;

/**
 * Serviço responsável pelo gerenciamento das especialidades da clínica.
 *
 * Implementa o requisito funcional RF07 (cadastro de especialidades e manutenção
 * do catálogo utilizado na associação aos profissionais).
 */
public class EspecialidadeService {

    private final ListaDuplamenteEncadeada<Especialidade> especialidades;
    private final HistoricoService historicoService;

    /**
     * Inicializa o serviço de especialidades sem integração com histórico.
     *
     * @param especialidades lista duplamente encadeada de especialidades
     */
    public EspecialidadeService(ListaDuplamenteEncadeada<Especialidade> especialidades) {
        this(especialidades, null);
    }

    /**
     * Inicializa o serviço de especialidades com integração opcional ao histórico.
     *
     * @param especialidades   lista duplamente encadeada de especialidades
     * @param historicoService serviço de histórico de operações (pode ser nulo)
     * @throws IllegalArgumentException se a lista de especialidades for nula
     */
    public EspecialidadeService(
            ListaDuplamenteEncadeada<Especialidade> especialidades,
            HistoricoService historicoService) {
        if (especialidades == null) {
            throw new IllegalArgumentException("A lista de especialidades é obrigatória.");
        }
        this.especialidades = especialidades;
        this.historicoService = historicoService;
    }

    /**
     * RF07 - Cadastra uma nova especialidade com código único.
     * Complexidade: O(n) devido à verificação de duplicidade na lista.
     *
     * @param codigo    código único da especialidade
     * @param nome      nome da especialidade
     * @param descricao descrição opcional (pode ser nula)
     * @return especialidade cadastrada
     * @throws RegraNegocioException    se já existir especialidade com o mesmo código
     * @throws IllegalArgumentException se código ou nome forem inválidos
     */
    public Especialidade cadastrarEspecialidade(String codigo, String nome, String descricao) {
        String codigoNormalizado = exigirTexto(codigo, "O código da especialidade é obrigatório.");
        boolean codigoDuplicado = especialidades.contem(
                e -> e.getCodigo().equalsIgnoreCase(codigoNormalizado));
        if (codigoDuplicado) {
            throw new RegraNegocioException(
                    "Já existe uma especialidade cadastrada com o código: " + codigoNormalizado + ".");
        }

        Especialidade especialidade = new Especialidade(codigoNormalizado, nome, descricao);
        especialidades.inserirNoFim(especialidade);

        if (historicoService != null) {
            historicoService.registrarOperacao(
                    TipoOperacao.CADASTRO_ESPECIALIDADE,
                    especialidade.getCodigo(),
                    "Cadastro da especialidade " + especialidade.getNome(),
                    false,
                    null,
                    null);
        }

        return especialidade;
    }

    /**
     * Atualiza nome e descrição de uma especialidade existente, preservando o código.
     * Complexidade: O(n).
     *
     * @param codigo        código da especialidade
     * @param novoNome      novo nome
     * @param novaDescricao nova descrição opcional
     * @return especialidade atualizada
     * @throws EntidadeNaoEncontradaException se a especialidade não existir
     */
    public Especialidade atualizarEspecialidade(String codigo, String novoNome, String novaDescricao) {
        Especialidade especialidade = buscarPorCodigo(codigo);
        especialidade.atualizarDados(novoNome, novaDescricao);
        registrarAlteracaoHistorico(
                especialidade,
                "Atualização da especialidade " + especialidade.getNome());
        return especialidade;
    }

    /**
     * Inativa logicamente uma especialidade sem removê-la da lista.
     * Complexidade: O(n).
     *
     * @param codigo código da especialidade
     * @return especialidade inativada
     * @throws EntidadeNaoEncontradaException se a especialidade não existir
     * @throws RegraNegocioException          se a especialidade já estiver inativa
     */
    public Especialidade inativarEspecialidade(String codigo) {
        Especialidade especialidade = buscarPorCodigo(codigo);
        if (!especialidade.isAtiva()) {
            throw new RegraNegocioException(
                    "A especialidade " + especialidade.getCodigo() + " já está inativa.");
        }
        especialidades.aplicarRemocaoLogica(
                e -> e.getCodigo().equalsIgnoreCase(especialidade.getCodigo()),
                Especialidade::inativar);
        registrarAlteracaoHistorico(
                especialidade,
                "Inativação da especialidade " + especialidade.getNome());
        return especialidade;
    }

    /**
     * Reativa uma especialidade anteriormente inativada.
     * Complexidade: O(n).
     *
     * @param codigo código da especialidade
     * @return especialidade reativada
     * @throws EntidadeNaoEncontradaException se a especialidade não existir
     * @throws RegraNegocioException          se a especialidade já estiver ativa
     */
    public Especialidade reativarEspecialidade(String codigo) {
        Especialidade especialidade = buscarPorCodigo(codigo);
        if (especialidade.isAtiva()) {
            throw new RegraNegocioException(
                    "A especialidade " + especialidade.getCodigo() + " já está ativa.");
        }
        especialidade.reativar();
        registrarAlteracaoHistorico(
                especialidade,
                "Reativação da especialidade " + especialidade.getNome());
        return especialidade;
    }

    /**
     * Consulta uma especialidade pelo código único.
     * Complexidade: O(n).
     *
     * @param codigo código da especialidade
     * @return especialidade encontrada
     * @throws EntidadeNaoEncontradaException se não encontrada
     */
    public Especialidade buscarPorCodigo(String codigo) {
        String codigoNormalizado = exigirTexto(codigo, "O código da especialidade é obrigatório.");
        return especialidades.buscarPrimeiro(e -> e.getCodigo().equalsIgnoreCase(codigoNormalizado))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Especialidade", codigoNormalizado));
    }

    /**
     * Consulta uma especialidade pelo código, retornando Optional.
     * Complexidade: O(n).
     *
     * @param codigo código da especialidade
     * @return Optional com a especialidade, ou vazio se não existir
     */
    public Optional<Especialidade> buscarPorCodigoOpcional(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return Optional.empty();
        }
        String codigoNormalizado = codigo.trim();
        return especialidades.buscarPrimeiro(e -> e.getCodigo().equalsIgnoreCase(codigoNormalizado));
    }

    /**
     * Pesquisa especialidades pelo nome (correspondência parcial sem diferenciar maiúsculas/minúsculas).
     * Complexidade: O(n).
     *
     * @param trechoNome trecho do nome buscado
     * @return lista de especialidades correspondentes
     */
    public List<Especialidade> pesquisarPorNome(String trechoNome) {
        String termo = exigirTexto(trechoNome, "Informe um termo para pesquisar a especialidade.").toLowerCase();
        return especialidades.buscarTodos(e -> e.getNome().toLowerCase().contains(termo));
    }

    /**
     * Lista todas as especialidades em ordem de cadastro.
     * Complexidade: O(n).
     *
     * @return lista imutável de especialidades
     */
    public List<Especialidade> listarTodas() {
        return especialidades.listarDoPrimeiroAoUltimo();
    }

    /**
     * Lista apenas as especialidades ativas em ordem de cadastro.
     * Complexidade: O(n).
     *
     * @return lista imutável de especialidades ativas
     */
    public List<Especialidade> listarAtivas() {
        return especialidades.buscarTodos(Especialidade::isAtiva);
    }

    private void registrarAlteracaoHistorico(Especialidade especialidade, String descricao) {
        if (historicoService != null) {
            historicoService.registrarOperacao(
                    TipoOperacao.ALTERACAO_ESPECIALIDADE,
                    especialidade.getCodigo(),
                    descricao,
                    false,
                    null,
                    null);
        }
    }

    private static String exigirTexto(String valor, String mensagem) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor.trim();
    }
}
