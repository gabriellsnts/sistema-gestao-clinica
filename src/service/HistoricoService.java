
package service;

import enums.TipoOperacao;
import exception.RegraNegocioException;
import model.Agendamento;
import model.OperacaoHistorico;
import structures.Pilha;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.util.List;
import java.util.Objects;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;


/**
 * Serviço responsável pelo registro e gerenciiamento do histórico
 * de operações realizadas no sistema da clínica.
 *
 * Implementa os requisitos RF23 e RF24.
 */
public class HistoricoService {

    private final Pilha<OperacaoHistorico> historico;
    private final GeradorCodigo geradorCodigo;
    private final RelogioSimulado relogio;
    // Mantém todos os registros, inclusive os que já foram desfeitos.
    private final List<OperacaoHistorico> registrosHistorico;
    // Guarda os códigos das operações que já foram desfeitas.
    private final Set<String> operacoesDesfeitas;

    /**
     * Inicializa o serviço de histórico.
     *
     * @param historico pilha que armazena as operações
     * @param geradorCodigo gerador de códigos das operações
     * @param relogio relógio simulado do sistema
     */
    public HistoricoService(
            Pilha<OperacaoHistorico> historico,
            GeradorCodigo geradorCodigo,
            RelogioSimulado relogio) {

        this.historico = Objects.requireNonNull(historico);
        this.geradorCodigo = Objects.requireNonNull(geradorCodigo);
        this.relogio = Objects.requireNonNull(relogio);
        // Inicializa a lista permanente de registros.
        this.registrosHistorico = new ArrayList<>();
        // Inicializa o conjunto de operações desfeitas.
        this.operacoesDesfeitas = new HashSet<>();
    }

    /**
     * RF23 - Registra uma operação realizada no sistema.
     *
     * @param tipo tipo da operação
     * @param descricao descrição da operação
     * @param codigoEntidade código da entidade afetada
     * @param reversivel informa se a operação pode ser desfeita
     * @param motivo motivo da operação
     * @param estadoAnterior estado anterior da entidade
     * @return operação registrada
     */
    public OperacaoHistorico registrar(
            TipoOperacao tipo,
            String descricao,
            String codigoEntidade,
            boolean reversivel,
            String motivo,
            Object estadoAnterior) {

        // Gera um código único para identificar a operação.
        String codigo = geradorCodigo.gerarProximo("OP");

        // Cria o registro com a data e hora do relógio simulado.
        OperacaoHistorico operacao = new OperacaoHistorico(
                codigo,
                tipo,
                relogio.agora(),
                descricao,
                codigoEntidade,
                reversivel,
                motivo,
                estadoAnterior
        );


        // Armazena a operação na pilha para permitir o desfazer.
        historico.empilhar(operacao);

// Guarda permanentemente o registro para consulta posterior.
        registrosHistorico.add(operacao);

        return operacao;
    }

    /**
     * RF24 - Desfaz a última operação reversível do histórico.
     *
     * @param agendamentoService serviço responsável pelos agendamentos
     * @param confirmar informa se o usuário confirmou o desfazer
     * @return true se a operação foi desfeita; false se não foi confirmada
     */
    public boolean desfazerUltimaOperacao(
            AgendamentoService agendamentoService,
            boolean confirmar) {

        Objects.requireNonNull(
                agendamentoService,
                "O serviço de agendamento é obrigatório."
        );

        // Verifica se existe alguma operação no histórico.
        if (historico.estaVazia()) {
            throw new RegraNegocioException(
                    "Não existem operações no histórico."
            );
        }

        // Consulta a operação mais recente sem removee-la.
        OperacaoHistorico operacao = historico.consultarTopo();

        // Impede o desfazer de operações não reversíveis.
        if (!operacao.isReversivel()) {
            throw new RegraNegocioException(
                    "A última operação não pode ser desfeita."
            );
        }

        // Se o usuario não confirmar, mantém o histórico intacto.
        if (!confirmar) {
            return false;
        }

        // Localiza o agendamento afetado pela operação.
        Agendamento agendamento =
                agendamentoService.buscarPorCodigo(
                        operacao.getCodigoEntidade()
                );

        // Executa a reversão conforme o tipo da operação.
        if (operacao.getTipo() == TipoOperacao.AGENDAMENTO_CONSULTA) {

            // Desfaz a criação sem apagar o registro da lista.
            agendamento.desfazerAgendamento();

        } else if (operacao.getTipo() == TipoOperacao.REMARCACAO_CONSULTA
                || operacao.getTipo() == TipoOperacao.CANCELAMENTO_CONSULTA) {

            // Recupera o estado anterior armazenado no histórico.
            Object estadoAnterior = operacao.getEstadoAnterior();

            // Verifica se o estado armazenado possui o tipo esperado.
            if (!(estadoAnterior instanceof Agendamento.EstadoAnterior)) {
                throw new RegraNegocioException(
                        "Não foi possível recuperar o estado anterior do agendamento."
                );
            }

            // Restaura todos os dados anteriores da consulta.
            agendamento.restaurarEstadoAnterior(
                    (Agendamento.EstadoAnterior) estadoAnterior
            );

        } else {

            // Impede desfazer tipos ainda não implementados.
            throw new RegraNegocioException(
                    "O desfazer ainda não está implementado para esta operação."
            );
        }

        // Só retira a operação depois que a reversão foi concluída.
        // Registra que a operação foi desfeita com sucesso.
        operacoesDesfeitas.add(operacao.getCodigo());

// Só retira a operação da pilha depois que a reversão foi concluída.
        historico.desempilhar();

        return true;
    }

    /**
     * Consulta a última operação registrada.
     *
     * @return operação que está no topo da pilha
     */
    public OperacaoHistorico consultarUltimaOperacao() {
        return historico.consultarTopo();
    }
    /**
     * Retorna todos os registros da operação mais recente para a mais antiga.
     *
     * @return lista imutável contendo todos os registros
     */
    public List<OperacaoHistorico> listarHistorico() {

        // Cria uma cópia para não modificar a lista original.
        List<OperacaoHistorico> copia = new ArrayList<>(registrosHistorico);

        // Inverte a ordem para mostrar os registros mais recentes primeiro.
        Collections.reverse(copia);

        // Retorna uma lista que não pode ser modificada externamente.
        return Collections.unmodifiableList(copia);
    }
    /**
     * Verifica se uma operação já foi desfeita.
     *
     * @param codigoOperacao código da operação consultada
     * @return true se a operação foi desfeita; false caso contrário
     */
    public boolean foiDesfeita(String codigoOperacao) {

        // Valida o código informado.
        if (codigoOperacao == null || codigoOperacao.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "O código da operação é obrigatório."
            );
        }

        // Consulta se o código está registrado entre as operações desfeitas.
        return operacoesDesfeitas.contains(codigoOperacao.trim());
    }
    /**
     * Verifica se existem operações disponíveis na pilha de desfazer.
     *
     * @return true se a pilha estiver vazia
     */
    public boolean estaVazio() {
        return historico.estaVazia();
    }

    /**
     * Retorna a quantidade total de operações registradas.
     *
     * @return quantidade de registros, incluindo os desfeitos
     */
    public int quantidadeOperacoes() {

        // Conta todos os registros, independentemente de terem sido desfeitos.
        return registrosHistorico.size();
    }

    /**
     * Retira a última operação da pilha.
     *
     * @return operação retirada
     */
    public OperacaoHistorico retirarUltimaOperacao() {
        return historico.desempilhar();
    }

}
