package service;

import enums.StatusAgendamento;
import enums.TipoOperacao;
import exception.EntidadeNaoEncontradaException;
import exception.RegraNegocioException;
import model.Agendamento;
import model.OperacaoHistorico;
import model.Paciente;
import structures.ListaDuplamenteEncadeada;
import structures.Pilha;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Gerencia a pilha de operações administrativas (RF23) e o mecanismo de desfazer (RF24).
 */
public class HistoricoService {

    private final Pilha<OperacaoHistorico> pilhaOperacoes;
    private final ListaDuplamenteEncadeada<Paciente> pacientes;
    private final ListaDuplamenteEncadeada<Agendamento> agendamentos;
    private final GeradorCodigo geradorCodigo;
    private final RelogioSimulado relogio;
    private final List<OperacaoHistorico> registrosHistorico;
    private final Set<String> operacoesDesfeitas;

    /**
     * Cria o serviço de histórico com pilha própria integrada às listas de pacientes e agendamentos.
     *
     * @param pacientes     lista duplamente encadeada de pacientes
     * @param agendamentos  lista duplamente encadeada de agendamentos
     * @param geradorCodigo gerador de códigos para operações
     * @param relogio       relógio simulado do sistema
     * @throws IllegalArgumentException se alguma dependência for nula
     */
    public HistoricoService(
            ListaDuplamenteEncadeada<Paciente> pacientes,
            ListaDuplamenteEncadeada<Agendamento> agendamentos,
            GeradorCodigo geradorCodigo,
            RelogioSimulado relogio) {
        if (pacientes == null || agendamentos == null || geradorCodigo == null || relogio == null) {
            throw new IllegalArgumentException("As dependências do HistoricoService são obrigatórias.");
        }
        this.pilhaOperacoes = new Pilha<>();
        this.pacientes = pacientes;
        this.agendamentos = agendamentos;
        this.geradorCodigo = geradorCodigo;
        this.relogio = relogio;
        this.registrosHistorico = new ArrayList<>();
        this.operacoesDesfeitas = new HashSet<>();
    }

    /**
     * Cria o serviço de histórico reutilizando uma pilha externa (usado em testes isolados).
     *
     * @param historico     pilha onde as operações serão empilhadas
     * @param geradorCodigo gerador de códigos para operações
     * @param relogio       relógio simulado do sistema
     */
    public HistoricoService(
            Pilha<OperacaoHistorico> historico,
            GeradorCodigo geradorCodigo,
            RelogioSimulado relogio) {
        this.pilhaOperacoes = Objects.requireNonNull(historico);
        this.pacientes = new ListaDuplamenteEncadeada<>();
        this.agendamentos = new ListaDuplamenteEncadeada<>();
        this.geradorCodigo = Objects.requireNonNull(geradorCodigo);
        this.relogio = Objects.requireNonNull(relogio);
        this.registrosHistorico = new ArrayList<>();
        this.operacoesDesfeitas = new HashSet<>();
    }

    /**
     * Registra uma operação na pilha e no histórico permanente de auditoria.
     * Complexidade: O(1) amortizado.
     *
     * @param tipo           categoria da operação
     * @param codigoEntidade código do registro afetado
     * @param descricao      resumo legível do que foi executado
     * @param reversivel     indica se a operação pode ser desfeita
     * @param motivo         motivo opcional (pode ser nulo)
     * @param estadoAnterior retrato do estado anterior para desfazer (pode ser nulo)
     * @return operação registrada
     */
    public OperacaoHistorico registrarOperacao(
            TipoOperacao tipo,
            String codigoEntidade,
            String descricao,
            boolean reversivel,
            String motivo,
            Object estadoAnterior) {
        String codigo = geradorCodigo.gerarProximo("OP");
        OperacaoHistorico operacao = new OperacaoHistorico(
                codigo,
                tipo,
                relogio.agora(),
                descricao,
                codigoEntidade,
                reversivel,
                motivo,
                estadoAnterior);
        pilhaOperacoes.empilhar(operacao);
        registrosHistorico.add(operacao);
        return operacao;
    }

    /**
     * Atalho de registro compatível com os módulos de agendamento.
     * Complexidade: O(1) amortizado.
     *
     * @param tipo           categoria da operação
     * @param descricao      resumo legível do que foi executado
     * @param codigoEntidade código do registro afetado
     * @param reversivel     indica se a operação pode ser desfeita
     * @param motivo         motivo opcional (pode ser nulo)
     * @param estadoAnterior retrato do estado anterior para desfazer (pode ser nulo)
     * @return operação registrada
     */
    public OperacaoHistorico registrar(
            TipoOperacao tipo,
            String descricao,
            String codigoEntidade,
            boolean reversivel,
            String motivo,
            Object estadoAnterior) {
        return registrarOperacao(tipo, codigoEntidade, descricao, reversivel, motivo, estadoAnterior);
    }

    /**
     * Consulta a operação no topo da pilha sem lançar exceção se estiver vazia.
     * Complexidade: O(1).
     *
     * @return Optional com a operação mais recente, ou vazio se a pilha estiver vazia
     */
    public Optional<OperacaoHistorico> consultarUltimaOperacaoOpcional() {
        return pilhaOperacoes.consultarTopoOpcional();
    }

    /**
     * Consulta a operação no topo da pilha.
     * Complexidade: O(1).
     *
     * @return operação mais recente registrada na pilha
     */
    public OperacaoHistorico consultarUltimaOperacao() {
        return pilhaOperacoes.consultarTopo();
    }

    /**
     * Lista todo o histórico permanente de auditoria (incluindo operações já desfeitas),
     * da mais recente para a mais antiga.
     * Complexidade: O(n).
     *
     * @return lista imutável de operações
     */
    public List<OperacaoHistorico> listarHistorico() {
        List<OperacaoHistorico> copia = new ArrayList<>(registrosHistorico);
        Collections.reverse(copia);
        return Collections.unmodifiableList(copia);
    }

    /**
     * Verifica se uma operação do histórico já foi desfeita.
     * Complexidade: O(1) médio.
     *
     * @param codigoOperacao código da operação consultada
     * @return true se a operação já foi desfeita; false caso contrário
     * @throws IllegalArgumentException se o código for nulo ou em branco
     */
    public boolean foiDesfeita(String codigoOperacao) {
        if (codigoOperacao == null || codigoOperacao.trim().isEmpty()) {
            throw new IllegalArgumentException("O código da operação é obrigatório.");
        }
        return operacoesDesfeitas.contains(codigoOperacao.trim());
    }

    /**
     * Retorna a quantidade total de operações já registradas na auditoria (incluindo desfeitas).
     * Complexidade: O(1).
     *
     * @return total de registros históricos
     */
    public int quantidadeOperacoes() {
        return registrosHistorico.size();
    }

    /**
     * Indica se a pilha de operações ativas está vazia.
     * Complexidade: O(1).
     *
     * @return true se não houver operações na pilha; false caso contrário
     */
    public boolean estaVazio() {
        return pilhaOperacoes.estaVazia();
    }

    /**
     * Remove e retorna a operação no topo da pilha sem reverter o estado da entidade.
     * Complexidade: O(1).
     *
     * @return operação removida do topo
     */
    public OperacaoHistorico retirarUltimaOperacao() {
        return pilhaOperacoes.desempilhar();
    }

    /**
     * Desfaz a operação reversível no topo da pilha, validando regras antes de desempilhar.
     * Complexidade: O(1) na pilha e O(n) na busca e checagem de conflitos.
     *
     * @return operação desfeita e removida do topo da pilha
     * @throws RegraNegocioException se a pilha estiver vazia, a operação não for reversível ou houver conflito
     */
    public OperacaoHistorico desfazerUltimaOperacao() {
        return executarDesfazer(null);
    }

    /**
     * Desfaz a operação reversível no topo da pilha mediante confirmação explícita do usuário.
     * Usa a mesma lógica unificada de validação para qualquer tipo reversível.
     *
     * @param agendamentoService serviço de agendamentos para consulta/validação de conflitos
     * @param confirmar          true para executar o desfazer; false para cancelar sem alterar nada
     * @return true se a operação foi desfeita; false se não foi confirmada
     * @throws RegraNegocioException se a pilha estiver vazia, a operação não for reversível ou houver conflito
     */
    public boolean desfazerUltimaOperacao(AgendamentoService agendamentoService, boolean confirmar) {
        Objects.requireNonNull(agendamentoService, "O serviço de agendamento é obrigatório.");
        if (pilhaOperacoes.estaVazia()) {
            throw new RegraNegocioException("Não há operações registradas no histórico para desfazer.");
        }
        OperacaoHistorico topo = pilhaOperacoes.consultarTopo();
        if (!topo.isReversivel()) {
            throw new RegraNegocioException(
                    "A operação mais recente não é reversível: " + topo.getTipo().getDescricao() + ".");
        }
        if (!confirmar) {
            return false;
        }
        executarDesfazer(agendamentoService);
        return true;
    }

    private OperacaoHistorico executarDesfazer(AgendamentoService agendamentoService) {
        if (pilhaOperacoes.estaVazia()) {
            throw new RegraNegocioException("Não há operações registradas no histórico para desfazer.");
        }

        OperacaoHistorico topo = pilhaOperacoes.consultarTopo();
        if (!topo.isReversivel()) {
            throw new RegraNegocioException(
                    "A operação mais recente não é reversível: " + topo.getTipo().getDescricao() + ".");
        }

        switch (topo.getTipo()) {
            case ALTERACAO_PACIENTE:
                desfazerAlteracaoPaciente(topo);
                break;
            case INATIVACAO_PACIENTE:
                desfazerInativacaoPaciente(topo);
                break;
            case CANCELAMENTO_CONSULTA:
                desfazerCancelamentoConsulta(topo, agendamentoService);
                break;
            case AGENDAMENTO_CONSULTA:
                desfazerAgendamentoConsulta(topo, agendamentoService);
                break;
            case REMARCACAO_CONSULTA:
                desfazerRemarcacaoConsulta(topo, agendamentoService);
                break;
            default:
                throw new RegraNegocioException(
                        "Desfazer não suportado para o tipo de operação: " + topo.getTipo().getDescricao() + ".");
        }

        operacoesDesfeitas.add(topo.getCodigo());
        return pilhaOperacoes.desempilhar();
    }

    private void desfazerAlteracaoPaciente(OperacaoHistorico operacao) {
        if (!(operacao.getEstadoAnterior() instanceof Paciente)) {
            throw new RegraNegocioException("Estado anterior inválido para desfazer alteração de paciente.");
        }
        Paciente anterior = (Paciente) operacao.getEstadoAnterior();
        Paciente atual = pacientes.buscarPrimeiro(p -> p.getCodigo().equals(operacao.getCodigoEntidade()))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Paciente", operacao.getCodigoEntidade()));

        atual.atualizarDados(
                anterior.getNome(),
                anterior.getDataNascimento(),
                anterior.getTelefone(),
                anterior.getContatoEmergencia());
        if (anterior.isAtivo()) {
            atual.reativar();
        } else {
            atual.inativar();
        }
    }

    private void desfazerInativacaoPaciente(OperacaoHistorico operacao) {
        Paciente paciente = pacientes.buscarPrimeiro(p -> p.getCodigo().equals(operacao.getCodigoEntidade()))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Paciente", operacao.getCodigoEntidade()));
        paciente.reativar();
    }

    private void desfazerAgendamentoConsulta(OperacaoHistorico operacao, AgendamentoService agendamentoService) {
        Agendamento agendamento = localizarAgendamento(operacao.getCodigoEntidade(), agendamentoService);
        if (agendamento.getStatus() != StatusAgendamento.AGENDADO) {
            throw new RegraNegocioException(
                    "Só é possível desfazer um agendamento que ainda esteja com status Agendado.");
        }
        agendamento.desfazerAgendamento();
    }

    private void desfazerRemarcacaoConsulta(OperacaoHistorico operacao, AgendamentoService agendamentoService) {
        Object estado = operacao.getEstadoAnterior();
        if (!(estado instanceof Agendamento.EstadoAnterior)) {
            throw new RegraNegocioException("Não foi possível recuperar o estado anterior do agendamento.");
        }
        Agendamento.EstadoAnterior anterior = (Agendamento.EstadoAnterior) estado;
        Agendamento agendamento = localizarAgendamento(operacao.getCodigoEntidade(), agendamentoService);

        if (anterior.getStatus() == StatusAgendamento.AGENDADO) {
            validarSemConflitoDeHorario(
                    agendamento,
                    anterior.getDataHora(),
                    agendamentoService,
                    "Não é possível desfazer a remarcação: o horário original já foi ocupado por outra consulta.");
        }
        agendamento.restaurarEstadoAnterior(anterior);
    }

    private void desfazerCancelamentoConsulta(OperacaoHistorico operacao, AgendamentoService agendamentoService) {
        Agendamento agendamento = localizarAgendamento(operacao.getCodigoEntidade(), agendamentoService);
        if (!agendamento.getPaciente().isAtivo()) {
            throw new RegraNegocioException(
                    "Não é possível desfazer o cancelamento: o paciente está inativo.");
        }

        LocalDateTime horarioAlvo = agendamento.getDataHora();
        if (operacao.getEstadoAnterior() instanceof Agendamento.EstadoAnterior) {
            horarioAlvo = ((Agendamento.EstadoAnterior) operacao.getEstadoAnterior()).getDataHora();
        }

        validarSemConflitoDeHorario(
                agendamento,
                horarioAlvo,
                agendamentoService,
                "Não é possível desfazer o cancelamento: o profissional já possui outro agendamento confirmado neste horário.");

        if (operacao.getEstadoAnterior() instanceof Agendamento.EstadoAnterior) {
            agendamento.restaurarEstadoAnterior((Agendamento.EstadoAnterior) operacao.getEstadoAnterior());
        } else {
            agendamento.reabrirAgendamento();
        }
    }

    private void validarSemConflitoDeHorario(
            Agendamento alvo,
            LocalDateTime horarioAlvo,
            AgendamentoService agendamentoService,
            String mensagemErro) {
        List<Agendamento> base = agendamentoService != null
                ? agendamentoService.listarTodos()
                : agendamentos.listarDoPrimeiroAoUltimo();

        for (Agendamento outro : base) {
            if (!outro.getCodigo().equals(alvo.getCodigo())
                    && outro.ocupaHorario()
                    && outro.getProfissional().equals(alvo.getProfissional())
                    && outro.getDataHora().equals(horarioAlvo)) {
                throw new RegraNegocioException(mensagemErro);
            }
        }
    }

    private Agendamento localizarAgendamento(String codigo, AgendamentoService agendamentoService) {
        if (agendamentoService != null) {
            return agendamentoService.buscarPorCodigo(codigo);
        }
        return agendamentos.buscarPrimeiro(a -> a.getCodigo().equals(codigo))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Agendamento", codigo));
    }
}
