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

import java.util.List;
import java.util.Optional;

public class HistoricoService {

    private final Pilha<OperacaoHistorico> pilhaOperacoes;
    private final ListaDuplamenteEncadeada<Paciente> pacientes;
    private final ListaDuplamenteEncadeada<Agendamento> agendamentos;
    private final GeradorCodigo geradorCodigo;
    private final RelogioSimulado relogio;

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
    }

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
        return operacao;
    }

    public Optional<OperacaoHistorico> consultarUltimaOperacao() {
        return pilhaOperacoes.consultarTopoOpcional();
    }

    public List<OperacaoHistorico> listarHistorico() {
        return pilhaOperacoes.listarDoTopoParaBase();
    }

    public int quantidadeOperacoes() {
        return pilhaOperacoes.tamanho();
    }

    public boolean estaVazio() {
        return pilhaOperacoes.estaVazia();
    }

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
            default:
                throw new RegraNegocioException(
                        "Desfazer não suportado para o tipo de operação: " + topo.getTipo().getDescricao() + ".");
        }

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

    private void desfazerCancelamentoConsulta(OperacaoHistorico operacao) {
        Agendamento agendamento = agendamentos.buscarPrimeiro(a -> a.getCodigo().equals(operacao.getCodigoEntidade()))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Agendamento", operacao.getCodigoEntidade()));

        boolean haConflito = agendamentos.contem(outro ->
                !outro.getCodigo().equals(agendamento.getCodigo())
                        && outro.ocupaHorario()
                        && outro.getProfissional().equals(agendamento.getProfissional())
                        && outro.getDataHora().equals(agendamento.getDataHora()));
        if (haConflito) {
            throw new RegraNegocioException(
                    "Não é possível desfazer o cancelamento: o profissional já possui outro agendamento confirmado neste horário.");
        }

        agendamento.reabrirAgendamento();
    }
}
