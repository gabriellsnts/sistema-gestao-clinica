package service;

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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Serviço responsável pelo histórico de operações administrativas (RF23)
 * e pelo mecanismo transacional de desfazer via {@link Pilha} (RF24).
 */
public class HistoricoService {

    private final Pilha<OperacaoHistorico> pilhaOperacoes;
    private final ListaDuplamenteEncadeada<Paciente> pacientes;
    private final ListaDuplamenteEncadeada<Agendamento> agendamentos;
    private final GeradorCodigo geradorCodigo;
    private final RelogioSimulado relogio;
    private final List<OperacaoHistorico> registrosHistorico;
    private final Set<String> operacoesDesfeitas;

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
     * Registra uma nova operação na pilha de histórico e na lista permanente de auditoria.
     * Complexidade: O(1) amortizado.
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

    public OperacaoHistorico registrar(
            TipoOperacao tipo,
            String descricao,
            String codigoEntidade,
            boolean reversivel,
            String motivo,
            Object estadoAnterior) {
        return registrarOperacao(tipo, codigoEntidade, descricao, reversivel, motivo, estadoAnterior);
    }

    public Optional<OperacaoHistorico> consultarUltimaOperacaoOpcional() {
        return pilhaOperacoes.consultarTopoOpcional();
    }

    public OperacaoHistorico consultarUltimaOperacao() {
        return pilhaOperacoes.consultarTopo();
    }

    public List<OperacaoHistorico> listarHistorico() {
        List<OperacaoHistorico> copia = new ArrayList<>(registrosHistorico);
        Collections.reverse(copia);
        return Collections.unmodifiableList(copia);
    }

    public boolean foiDesfeita(String codigoOperacao) {
        if (codigoOperacao == null || codigoOperacao.trim().isEmpty()) {
            throw new IllegalArgumentException("O código da operação é obrigatório.");
        }
        return operacoesDesfeitas.contains(codigoOperacao.trim());
    }

    public int quantidadeOperacoes() {
        return registrosHistorico.size();
    }

    public boolean estaVazio() {
        return pilhaOperacoes.estaVazia();
    }

    public OperacaoHistorico retirarUltimaOperacao() {
        return pilhaOperacoes.desempilhar();
    }

    /**
     * Desfaz a operação reversível no topo da pilha, validando invariantes antes de desempilhar.
     * Complexidade: O(1) na pilha e O(n) na busca da entidade afetada.
     *
     * @return operação desfeita e removida do topo da pilha
     */
    public OperacaoHistorico desfazerUltimaOperacao() {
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
                desfazerCancelamentoConsulta(topo);
                break;
            case AGENDAMENTO_CONSULTA:
                buscarAgendamento(topo.getCodigoEntidade()).desfazerAgendamento();
                break;
            case REMARCACAO_CONSULTA:
                restaurarEstadoAgendamento(buscarAgendamento(topo.getCodigoEntidade()), topo);
                break;
            default:
                throw new RegraNegocioException(
                        "Desfazer não suportado para o tipo de operação: " + topo.getTipo().getDescricao() + ".");
        }

        operacoesDesfeitas.add(topo.getCodigo());
        return pilhaOperacoes.desempilhar();
    }

    public boolean desfazerUltimaOperacao(AgendamentoService agendamentoService, boolean confirmar) {
        Objects.requireNonNull(agendamentoService, "O serviço de agendamento é obrigatório.");

        if (pilhaOperacoes.estaVazia()) {
            throw new RegraNegocioException("Não existem operações no histórico.");
        }

        OperacaoHistorico operacao = pilhaOperacoes.consultarTopo();
        if (!operacao.isReversivel()) {
            throw new RegraNegocioException("A última operação não pode ser desfeita.");
        }

        if (!confirmar) {
            return false;
        }

        Agendamento agendamento = agendamentoService.buscarPorCodigo(operacao.getCodigoEntidade());
        if (operacao.getTipo() == TipoOperacao.AGENDAMENTO_CONSULTA) {
            agendamento.desfazerAgendamento();
        } else if (operacao.getTipo() == TipoOperacao.REMARCACAO_CONSULTA
                || operacao.getTipo() == TipoOperacao.CANCELAMENTO_CONSULTA) {
            restaurarEstadoAgendamento(agendamento, operacao);
        } else {
            throw new RegraNegocioException("O desfazer ainda não está implementado para esta operação.");
        }

        operacoesDesfeitas.add(operacao.getCodigo());
        pilhaOperacoes.desempilhar();
        return true;
    }

    private void restaurarEstadoAgendamento(Agendamento agendamento, OperacaoHistorico operacao) {
        Object estadoAnterior = operacao.getEstadoAnterior();
        if (!(estadoAnterior instanceof Agendamento.EstadoAnterior)) {
            throw new RegraNegocioException("Não foi possível recuperar o estado anterior do agendamento.");
        }
        agendamento.restaurarEstadoAnterior((Agendamento.EstadoAnterior) estadoAnterior);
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

    private void desfazerCancelamentoConsulta(OperacaoHistorico operacao) {
        Agendamento agendamento = buscarAgendamento(operacao.getCodigoEntidade());
        boolean haConflito = agendamentos.contem(outro ->
                !outro.getCodigo().equals(agendamento.getCodigo())
                        && outro.ocupaHorario()
                        && outro.getProfissional().equals(agendamento.getProfissional())
                        && outro.getDataHora().equals(agendamento.getDataHora()));
        if (haConflito) {
            throw new RegraNegocioException(
                    "Não é possível desfazer o cancelamento: o profissional já possui outro agendamento confirmado neste horário.");
        }

        if (operacao.getEstadoAnterior() instanceof Agendamento.EstadoAnterior) {
            agendamento.restaurarEstadoAnterior((Agendamento.EstadoAnterior) operacao.getEstadoAnterior());
        } else {
            agendamento.reabrirAgendamento();
        }
    }

    private Agendamento buscarAgendamento(String codigo) {
        return agendamentos.buscarPrimeiro(a -> a.getCodigo().equals(codigo))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Agendamento", codigo));
    }
}
