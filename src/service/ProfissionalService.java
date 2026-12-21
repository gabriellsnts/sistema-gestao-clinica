package service;

import enums.TipoOperacao;
import exception.EntidadeNaoEncontradaException;
import exception.RegraNegocioException;
import model.Especialidade;
import model.Profissional;
import structures.ListaDuplamenteEncadeada;

import java.util.List;
import java.util.Optional;

/**
 * Serviço responsável pelo gerenciamento de profissionais da clínica.
 *
 * Implementa o requisito funcional RF06 (cadastro de profissionais com código,
 * nome, especialidade e disponibilidade) e apoia o RF07 na associação de
 * especialidades aos profissionais.
 */
public class ProfissionalService {

    private final ListaDuplamenteEncadeada<Profissional> profissionais;
    private final ListaDuplamenteEncadeada<Especialidade> especialidades;
    private final HistoricoService historicoService;

    /**
     * Inicializa o serviço de profissionais sem integração com histórico.
     *
     * @param profissionais  lista duplamente encadeada de profissionais
     * @param especialidades lista duplamente encadeada de especialidades
     */
    public ProfissionalService(
            ListaDuplamenteEncadeada<Profissional> profissionais,
            ListaDuplamenteEncadeada<Especialidade> especialidades) {
        this(profissionais, especialidades, null);
    }

    /**
     * Inicializa o serviço de profissionais com integração opcional ao histórico.
     *
     * @param profissionais    lista duplamente encadeada de profissionais
     * @param especialidades   lista duplamente encadeada de especialidades
     * @param historicoService serviço de histórico (pode ser nulo)
     * @throws IllegalArgumentException se alguma das listas obrigatórias for nula
     */
    public ProfissionalService(
            ListaDuplamenteEncadeada<Profissional> profissionais,
            ListaDuplamenteEncadeada<Especialidade> especialidades,
            HistoricoService historicoService) {
        if (profissionais == null || especialidades == null) {
            throw new IllegalArgumentException(
                    "As listas de profissionais e especialidades são obrigatórias.");
        }
        this.profissionais = profissionais;
        this.especialidades = especialidades;
        this.historicoService = historicoService;
    }

    /**
     * RF06 - Cadastra um profissional disponível por padrão, associado a uma especialidade ativa.
     * Complexidade: O(n).
     *
     * @param codigo              código único do profissional
     * @param nome                nome do profissional
     * @param codigoEspecialidade código da especialidade vinculada
     * @return profissional cadastrado
     */
    public Profissional cadastrarProfissional(String codigo, String nome, String codigoEspecialidade) {
        return cadastrarProfissional(codigo, nome, codigoEspecialidade, true);
    }

    /**
     * RF06 e RF07 - Cadastra um profissional com código, nome, especialidade e disponibilidade.
     * Complexidade: O(n) devido às validações de unicidade e busca da especialidade.
     *
     * @param codigo              código único do profissional
     * @param nome                nome do profissional
     * @param codigoEspecialidade código da especialidade vinculada
     * @param disponivel          indicação inicial de disponibilidade
     * @return profissional cadastrado
     * @throws RegraNegocioException          se o código já existir ou a especialidade estiver inativa
     * @throws EntidadeNaoEncontradaException se a especialidade não for encontrada
     */
    public Profissional cadastrarProfissional(
            String codigo,
            String nome,
            String codigoEspecialidade,
            boolean disponivel) {
        String codigoNormalizado = exigirTexto(codigo, "O código do profissional é obrigatório.");
        boolean codigoDuplicado = profissionais.contem(
                p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado));
        if (codigoDuplicado) {
            throw new RegraNegocioException(
                    "Já existe um profissional cadastrado com o código: " + codigoNormalizado + ".");
        }

        Especialidade especialidade = buscarEspecialidadeAtiva(codigoEspecialidade);

        Profissional profissional = new Profissional(codigoNormalizado, nome, especialidade);
        profissional.alterarDisponibilidade(disponivel);
        profissionais.inserirNoFim(profissional);

        if (historicoService != null) {
            historicoService.registrarOperacao(
                    TipoOperacao.CADASTRO_PROFISSIONAL,
                    profissional.getCodigo(),
                    "Cadastro do profissional " + profissional.getNome()
                            + " (" + especialidade.getNome() + ")",
                    false,
                    null,
                    null);
        }

        return profissional;
    }

    /**
     * RF07 - Associa ou altera a especialidade de um profissional já cadastrado.
     * Complexidade: O(n).
     *
     * @param codigoProfissional  código do profissional
     * @param codigoEspecialidade código da nova especialidade
     * @return profissional atualizado
     * @throws EntidadeNaoEncontradaException se o profissional ou a especialidade não existir
     * @throws RegraNegocioException          se a especialidade estiver inativa
     */
    public Profissional associarEspecialidade(String codigoProfissional, String codigoEspecialidade) {
        Profissional profissional = buscarPorCodigo(codigoProfissional);
        Especialidade especialidade = buscarEspecialidadeAtiva(codigoEspecialidade);
        profissional.atualizarDados(profissional.getNome(), especialidade);
        registrarAlteracaoHistorico(
                profissional,
                "Associação do profissional " + profissional.getNome()
                        + " à especialidade " + especialidade.getNome());
        return profissional;
    }

    /**
     * Atualiza nome e especialidade de um profissional existente.
     * Complexidade: O(n).
     *
     * @param codigoProfissional  código do profissional
     * @param novoNome            novo nome do profissional
     * @param codigoEspecialidade código da especialidade associada
     * @return profissional atualizado
     */
    public Profissional atualizarDados(
            String codigoProfissional,
            String novoNome,
            String codigoEspecialidade) {
        Profissional profissional = buscarPorCodigo(codigoProfissional);
        Especialidade especialidade = buscarEspecialidadeAtiva(codigoEspecialidade);
        profissional.atualizarDados(novoNome, especialidade);
        registrarAlteracaoHistorico(
                profissional,
                "Atualização do profissional " + profissional.getNome()
                        + " (" + especialidade.getNome() + ")");
        return profissional;
    }

    /**
     * RF06 - Altera a indicação de disponibilidade do profissional.
     * Complexidade: O(n).
     *
     * @param codigoProfissional código do profissional
     * @param disponivel         true para disponível; false para indisponível
     * @return profissional atualizado
     */
    public Profissional alterarDisponibilidade(String codigoProfissional, boolean disponivel) {
        Profissional profissional = buscarPorCodigo(codigoProfissional);
        profissional.alterarDisponibilidade(disponivel);
        registrarAlteracaoHistorico(
                profissional,
                "Disponibilidade de " + profissional.getNome() + " alterada para "
                        + (disponivel ? "disponível" : "indisponível"));
        return profissional;
    }

    /**
     * Consulta um profissional pelo código único.
     * Complexidade: O(n).
     *
     * @param codigo código do profissional
     * @return profissional encontrado
     * @throws EntidadeNaoEncontradaException se não encontrado
     */
    public Profissional buscarPorCodigo(String codigo) {
        String codigoNormalizado = exigirTexto(codigo, "O código do profissional é obrigatório.");
        return profissionais.buscarPrimeiro(p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Profissional", codigoNormalizado));
    }

    /**
     * Consulta um profissional pelo código, retornando Optional.
     * Complexidade: O(n).
     *
     * @param codigo código do profissional
     * @return Optional com o profissional, ou vazio se não encontrado
     */
    public Optional<Profissional> buscarPorCodigoOpcional(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return Optional.empty();
        }
        String codigoNormalizado = codigo.trim();
        return profissionais.buscarPrimeiro(p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado));
    }

    /**
     * Pesquisa profissionais por trecho do nome (case-insensitive).
     * Complexidade: O(n).
     *
     * @param trechoNome trecho do nome buscado
     * @return lista de profissionais correspondentes
     */
    public List<Profissional> pesquisarPorNome(String trechoNome) {
        String termo = exigirTexto(trechoNome, "Informe um termo para pesquisar o profissional.").toLowerCase();
        return profissionais.buscarTodos(p -> p.getNome().toLowerCase().contains(termo));
    }

    /**
     * Lista todos os profissionais vinculados a uma especialidade.
     * Complexidade: O(n).
     *
     * @param codigoEspecialidade código da especialidade
     * @return lista imutável de profissionais da especialidade
     */
    public List<Profissional> listarPorEspecialidade(String codigoEspecialidade) {
        String codigo = exigirTexto(codigoEspecialidade, "O código da especialidade é obrigatório.");
        return profissionais.buscarTodos(
                p -> p.getEspecialidade().getCodigo().equalsIgnoreCase(codigo));
    }

    /**
     * Lista todos os profissionais cadastrados em ordem de inclusão.
     * Complexidade: O(n).
     *
     * @return lista imutável de profissionais
     */
    public List<Profissional> listarTodos() {
        return profissionais.listarDoPrimeiroAoUltimo();
    }

    /**
     * Lista apenas os profissionais disponíveis para atendimento.
     * Complexidade: O(n).
     *
     * @return lista imutável de profissionais disponíveis
     */
    public List<Profissional> listarDisponiveis() {
        return profissionais.buscarTodos(Profissional::isDisponivel);
    }

    private Especialidade buscarEspecialidadeAtiva(String codigoEspecialidade) {
        String codigo = exigirTexto(codigoEspecialidade, "O código da especialidade é obrigatório.");
        Especialidade especialidade = especialidades.buscarPrimeiro(
                        e -> e.getCodigo().equalsIgnoreCase(codigo))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Especialidade", codigo));
        if (!especialidade.isAtiva()) {
            throw new RegraNegocioException(
                    "Não é possível associar uma especialidade inativa (" + especialidade.getNome() + ").");
        }
        return especialidade;
    }

    private void registrarAlteracaoHistorico(Profissional profissional, String descricao) {
        if (historicoService != null) {
            historicoService.registrarOperacao(
                    TipoOperacao.ALTERACAO_PROFISSIONAL,
                    profissional.getCodigo(),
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
