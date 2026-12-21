package service;

import enums.TipoOperacao;
import exception.EntidadeNaoEncontradaException;
import exception.RegraNegocioException;
import model.Paciente;
import structures.ListaDuplamenteEncadeada;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Serviço responsável pelo gerenciamento do cadastro de pacientes da clínica.
 *
 * Implementa os requisitos funcionais RF01, RF02, RF03, RF04 e RF05, mantendo
 * os registros na {@link ListaDuplamenteEncadeada} para preservar a ordem de
 * inclusão, permitir navegação nos dois sentidos e realizar inativação lógica
 * sem perda do histórico de atendimentos.
 */
public class PacienteService {

    private final ListaDuplamenteEncadeada<Paciente> pacientes;
    private final HistoricoService historicoService;

    /**
     * Inicializa o serviço de pacientes sem integração com histórico.
     *
     * @param pacientes lista duplamente encadeada de pacientes
     */
    public PacienteService(ListaDuplamenteEncadeada<Paciente> pacientes) {
        this(pacientes, null);
    }

    /**
     * Inicializa o serviço de pacientes com integração opcional ao histórico.
     *
     * @param pacientes        lista duplamente encadeada de pacientes
     * @param historicoService serviço de histórico de operações (pode ser nulo)
     * @throws IllegalArgumentException se a lista de pacientes for nula
     */
    public PacienteService(
            ListaDuplamenteEncadeada<Paciente> pacientes,
            HistoricoService historicoService) {
        if (pacientes == null) {
            throw new IllegalArgumentException("A lista de pacientes é obrigatória.");
        }
        this.pacientes = pacientes;
        this.historicoService = historicoService;
    }

    /**
     * RF01 - Cadastra um novo paciente com código único na lista duplamente encadeada.
     * Complexidade: O(n) pela verificação de código duplicado + O(1) na inserção ao fim.
     *
     * @param codigo            código único do paciente
     * @param nome              nome completo do paciente
     * @param dataNascimento    data de nascimento
     * @param telefone          telefone fictício de contato
     * @param contatoEmergencia contato de emergência opcional (pode ser nulo)
     * @return paciente cadastrado
     * @throws RegraNegocioException    se já existir paciente com o código informado
     * @throws IllegalArgumentException se algum campo obrigatório for inválido
     */
    public Paciente cadastrarPaciente(
            String codigo,
            String nome,
            LocalDate dataNascimento,
            String telefone,
            String contatoEmergencia) {
        String codigoNormalizado = exigirTexto(codigo, "O código do paciente é obrigatório.");
        boolean codigoDuplicado = pacientes.contem(
                p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado));
        if (codigoDuplicado) {
            throw new RegraNegocioException(
                    "Já existe um paciente cadastrado com o código: " + codigoNormalizado + ".");
        }

        Paciente paciente = new Paciente(
                codigoNormalizado,
                nome,
                dataNascimento,
                telefone,
                contatoEmergencia);
        pacientes.inserirNoFim(paciente);

        if (historicoService != null) {
            historicoService.registrarOperacao(
                    TipoOperacao.CADASTRO_PACIENTE,
                    paciente.getCodigo(),
                    "Cadastro do paciente " + paciente.getNome(),
                    false,
                    null,
                    null);
        }

        return paciente;
    }

    /**
     * RF02 - Altera os dados cadastrais de um paciente preservando seu código único.
     * Registra operação reversível no histórico para permitir desfazer (RF24).
     * Complexidade: O(n).
     *
     * @param codigo                código único do paciente a alterar
     * @param novoNome              novo nome
     * @param novaDataNascimento    nova data de nascimento
     * @param novoTelefone          novo telefone fictício
     * @param novoContatoEmergencia novo contato de emergência opcional (pode ser nulo)
     * @return paciente atualizado
     * @throws EntidadeNaoEncontradaException se o paciente não existir
     * @throws IllegalArgumentException       se os novos dados obrigatórios forem inválidos
     */
    public Paciente alterarDadosPaciente(
            String codigo,
            String novoNome,
            LocalDate novaDataNascimento,
            String novoTelefone,
            String novoContatoEmergencia) {
        return alterarDadosPaciente(
                codigo, novoNome, novaDataNascimento, novoTelefone, novoContatoEmergencia, null);
    }

    /**
     * RF02 - Altera os dados cadastrais de um paciente preservando seu código único,
     * registrando opcionalmente o motivo da alteração no histórico.
     * Complexidade: O(n).
     *
     * @param codigo                código único do paciente a alterar
     * @param novoNome              novo nome
     * @param novaDataNascimento    nova data de nascimento
     * @param novoTelefone          novo telefone fictício
     * @param novoContatoEmergencia novo contato de emergência opcional (pode ser nulo)
     * @param motivo                motivo opcional da alteração (pode ser nulo)
     * @return paciente atualizado
     * @throws EntidadeNaoEncontradaException se o paciente não existir
     * @throws IllegalArgumentException       se os novos dados obrigatórios forem inválidos
     */
    public Paciente alterarDadosPaciente(
            String codigo,
            String novoNome,
            LocalDate novaDataNascimento,
            String novoTelefone,
            String novoContatoEmergencia,
            String motivo) {
        Paciente paciente = buscarPorCodigo(codigo);
        Paciente estadoAnterior = paciente.criarCopia();

        paciente.atualizarDados(novoNome, novaDataNascimento, novoTelefone, novoContatoEmergencia);

        if (historicoService != null) {
            String motivoNormalizado = (motivo == null || motivo.trim().isEmpty())
                    ? null
                    : motivo.trim();
            historicoService.registrarOperacao(
                    TipoOperacao.ALTERACAO_PACIENTE,
                    paciente.getCodigo(),
                    "Alteração cadastral do paciente " + paciente.getNome(),
                    true,
                    motivoNormalizado,
                    estadoAnterior);
        }

        return paciente;
    }

    /**
     * RF03 - Consulta um paciente pelo código único.
     * Complexidade: O(n).
     *
     * @param codigo código do paciente
     * @return paciente encontrado
     * @throws EntidadeNaoEncontradaException se nenhum paciente possuir o código
     */
    public Paciente buscarPorCodigo(String codigo) {
        String codigoNormalizado = exigirTexto(codigo, "O código do paciente é obrigatório.");
        return pacientes.buscarPrimeiro(p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Paciente", codigoNormalizado));
    }

    /**
     * RF03 - Consulta um paciente pelo código, retornando Optional.
     * Complexidade: O(n).
     *
     * @param codigo código do paciente
     * @return Optional com o paciente, ou vazio se não encontrado
     */
    public Optional<Paciente> buscarPorCodigoOpcional(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return Optional.empty();
        }
        String codigoNormalizado = codigo.trim();
        return pacientes.buscarPrimeiro(p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado));
    }

    /**
     * RF03 - Pesquisa pacientes por nome (correspondência parcial, sem diferenciar maiúsculas/minúsculas).
     * Complexidade: O(n).
     *
     * @param trechoNome parte ou totalidade do nome buscado
     * @return lista imutável com os pacientes correspondentes em ordem de inclusão
     */
    public List<Paciente> pesquisarPorNome(String trechoNome) {
        String termo = exigirTexto(trechoNome, "Informe um nome ou trecho para pesquisar.").toLowerCase();
        return pacientes.buscarTodos(p -> p.getNome().toLowerCase().contains(termo));
    }

    /**
     * RF04 - Lista os pacientes cadastrados em ordem de inclusão (do primeiro ao último).
     * Complexidade: O(n).
     *
     * @return lista imutável do primeiro ao último paciente cadastrado
     */
    public List<Paciente> listarDoPrimeiroAoUltimo() {
        return pacientes.listarDoPrimeiroAoUltimo();
    }

    /**
     * RF04 - Lista os pacientes cadastrados na ordem inversa (do último ao primeiro).
     * Complexidade: O(n).
     *
     * @return lista imutável do último ao primeiro paciente cadastrado
     */
    public List<Paciente> listarDoUltimoAoPrimeiro() {
        return pacientes.listarDoUltimoAoPrimeiro();
    }

    /**
     * RF04 - Obtém um paciente pela posição na lista duplamente encadeada para navegação.
     * Complexidade: O(n).
     *
     * @param indice posição baseada em zero
     * @return paciente na posição solicitada
     * @throws IndexOutOfBoundsException se o índice for inválido
     */
    public Paciente obterPorIndice(int indice) {
        return pacientes.obterPorIndice(indice);
    }

    /**
     * RF04 - Cria um navegador bidirecional posicionado no primeiro paciente cadastrado.
     * Complexidade: O(1) para inicializar e para cada avanço ou retorno.
     *
     * @return navegador bidirecional iniciando no primeiro paciente
     */
    public ListaDuplamenteEncadeada.NavegadorBidirecional<Paciente> criarNavegadorDoInicio() {
        return pacientes.criarNavegadorDoInicio();
    }

    /**
     * RF04 - Cria um navegador bidirecional posicionado no último paciente cadastrado.
     * Complexidade: O(1) para inicializar e para cada avanço ou retorno.
     *
     * @return navegador bidirecional iniciando no último paciente
     */
    public ListaDuplamenteEncadeada.NavegadorBidirecional<Paciente> criarNavegadorDoFim() {
        return pacientes.criarNavegadorDoFim();
    }

    /**
     * Retorna a quantidade total de pacientes cadastrados (ativos e inativos).
     * Complexidade: O(1).
     *
     * @return total de pacientes na lista
     */
    public int quantidadeTotal() {
        return pacientes.tamanho();
    }

    /**
     * RF05 - Inativa logicamente o cadastro do paciente sem removê-lo da lista e sem
     * apagar seu histórico de atendimentos. Registra operação reversível no histórico.
     * Complexidade: O(n).
     *
     * @param codigo código único do paciente
     * @return paciente inativado
     * @throws EntidadeNaoEncontradaException se o paciente não existir
     * @throws RegraNegocioException          se o paciente já estiver inativo
     */
    public Paciente inativarPaciente(String codigo) {
        return inativarPaciente(codigo, null);
    }

    /**
     * RF05 - Inativa logicamente o cadastro do paciente informando o motivo.
     * Complexidade: O(n).
     *
     * @param codigo código único do paciente
     * @param motivo motivo opcional da inativação
     * @return paciente inativado
     * @throws EntidadeNaoEncontradaException se o paciente não existir
     * @throws RegraNegocioException          se o paciente já estiver inativo
     */
    public Paciente inativarPaciente(String codigo, String motivo) {
        Paciente paciente = buscarPorCodigo(codigo);
        if (!paciente.isAtivo()) {
            throw new RegraNegocioException(
                    "O paciente " + paciente.getCodigo() + " já está inativo.");
        }

        pacientes.aplicarRemocaoLogica(
                p -> p.getCodigo().equalsIgnoreCase(paciente.getCodigo()),
                Paciente::inativar);

        if (historicoService != null) {
            String motivoNormalizado = (motivo == null || motivo.trim().isEmpty())
                    ? null
                    : motivo.trim();
            historicoService.registrarOperacao(
                    TipoOperacao.INATIVACAO_PACIENTE,
                    paciente.getCodigo(),
                    "Inativação do paciente " + paciente.getNome(),
                    true,
                    motivoNormalizado,
                    null);
        }

        return paciente;
    }

    private static String exigirTexto(String valor, String mensagem) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor.trim();
    }
}
