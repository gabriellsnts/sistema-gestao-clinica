
package service;

import enums.TipoOperacao;
import exception.EntidadeNaoEncontradaException;
import exception.RegraNegocioException;
import model.Agendamento;
import model.Especialidade;
import model.OperacaoHistorico;
import model.Paciente;
import model.Profissional;
import structures.ListaDuplamenteEncadeada;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Serviço responsável pelo gerenciamento dos agendamentos da clínica.
 *
 * Implementa os requisitos RF08, RF09, RF10, RF11 e RF12.
 */
public class AgendamentoService {

    private final ListaDuplamenteEncadeada<Agendamento> agendamentos;
    private final GeradorCodigo geradorCodigo;
    private final RelogioSimulado relogio;
    private final HistoricoService historicoService;

    /**
     * Inicializa o serviço sem integração com o histórico.
     *
     * @param agendamentos lista de agendamentos
     * @param geradorCodigo gerador de códigos
     * @param relogio relógio simulado do sistema
     */
    public AgendamentoService(
            ListaDuplamenteEncadeada<Agendamento> agendamentos,
            GeradorCodigo geradorCodigo,
            RelogioSimulado relogio) {

        this(agendamentos, geradorCodigo, relogio, null);
    }

    /**
     * Inicializa o serviço com integração ao histórico.
     *
     * @param agendamentos lista de agendamentos
     * @param geradorCodigo gerador de códigos
     * @param relogio relógio simulado do sistema
     * @param historicoService serviço de histórico
     */
    public AgendamentoService(
            ListaDuplamenteEncadeada<Agendamento> agendamentos,
            GeradorCodigo geradorCodigo,
            RelogioSimulado relogio,
            HistoricoService historicoService) {

        if (agendamentos == null || geradorCodigo == null || relogio == null) {
            throw new IllegalArgumentException(
                    "As dependências do serviço de agendamento são obrigatórias."
            );
        }

        this.agendamentos = agendamentos;
        this.geradorCodigo = geradorCodigo;
        this.relogio = relogio;
        this.historicoService = historicoService;
    }

    /**
     * RF08 - Realiza o agendamento de uma consulta.
     *
     * @param paciente paciente da consulta
     * @param profissional profissional responsável
     * @param especialidade especialidade da consulta
     * @param dataHora data e hora desejadas
     * @return agendamento criado
     */
    public Agendamento agendar(
            Paciente paciente,
            Profissional profissional,
            Especialidade especialidade,
            LocalDateTime dataHora) {

        validarDados(paciente, profissional, especialidade, dataHora);

        if (!paciente.isAtivo()) {
            throw new RegraNegocioException(
                    "Não é possível agendar consultas para pacientes inativos."
            );
        }

        if (!profissional.isDisponivel()) {
            throw new RegraNegocioException(
                    "O profissional selecionado está indisponível."
            );
        }

        validarDisponibilidade(profissional, dataHora, null);

        // Gera o código único do agendamento.
        String codigo = geradorCodigo.gerarProximo("AG");

        // Cria o novo agendamento.
        Agendamento novo = new Agendamento(
                codigo,
                paciente,
                profissional,
                especialidade,
                dataHora
        );

        // Insere o agendamento na lista.
        agendamentos.inserirNoFim(novo);

        // Registra a operação no histórico, quando configurado.
        if (historicoService != null) {
            historicoService.registrar(
                    TipoOperacao.AGENDAMENTO_CONSULTA,
                    "Agendamento de consulta",
                    novo.getCodigo(),
                    true,
                    null,
                    novo
            );
        }

        return novo;
    }

    /**
     * RF09 - Verifica se o profissional já possui consulta no horário.
     *
     * @param profissional profissional consultado
     * @param dataHora data e hora desejadas
     * @param codigoIgnorado código que deve ser ignorado na verificação
     * @throws RegraNegocioException se houver conflito de horário
     */
    private void validarDisponibilidade(
            Profissional profissional,
            LocalDateTime dataHora,
            String codigoIgnorado) {

        boolean conflito = agendamentos.contem(agendamento ->
                agendamento.ocupaHorario()
                        && agendamento.getProfissional().equals(profissional)
                        && agendamento.getDataHora().equals(dataHora)
                        && !agendamento.getCodigo().equals(codigoIgnorado)
        );

        if (conflito) {
            throw new RegraNegocioException(
                    "Este profissional já possui um agendamento confirmado nesse horário."
            );
        }
    }

    /**
     * RF10 - Consulta a agenda por profissional.
     *
     * @param profissional profissional consultado
     * @return lista de agendamentos do profissional
     */
    public List<Agendamento> consultarPorProfissional(
            Profissional profissional) {

        if (profissional == null) {
            throw new IllegalArgumentException(
                    "O profissional é obrigatório."
            );
        }

        return agendamentos.buscarTodos(agendamento ->
                agendamento.getProfissional().equals(profissional)
        );
    }

    /**
     * RF10 - Consulta a agenda por especialidade.
     *
     * @param especialidade especialidade consultada
     * @return lista de agendamentos da especialidade
     */
    public List<Agendamento> consultarPorEspecialidade(
            Especialidade especialidade) {

        if (especialidade == null) {
            throw new IllegalArgumentException(
                    "A especialidade é obrigatória."
            );
        }

        return agendamentos.buscarTodos(agendamento ->
                agendamento.getEspecialidade().equals(especialidade)
        );
    }

    /**
     * RF10 - Consulta a agenda por data.
     *
     * @param data data consultada
     * @return lista de agendamentos da data
     */
    public List<Agendamento> consultarPorData(LocalDate data) {

        if (data == null) {
            throw new IllegalArgumentException(
                    "A data é obrigatória."
            );
        }

        return agendamentos.buscarTodos(agendamento ->
                agendamento.getDataHora().toLocalDate().equals(data)
        );
    }

    /**
     * RF10 - Consulta a agenda combinando profissional,
     * especialidade e data.
     *
     * @param profissional profissional consultado
     * @param especialidade especialidade consultada
     * @param data data consultada
     * @return lista de agendamentos encontrados
     */
    public List<Agendamento> consultarAgenda(
            Profissional profissional,
            Especialidade especialidade,
            LocalDate data) {

        if (profissional == null || especialidade == null || data == null) {
            throw new IllegalArgumentException(
                    "Profissional, especialidade e data são obrigatórios."
            );
        }

        return agendamentos.buscarTodos(agendamento ->
                agendamento.getProfissional().equals(profissional)
                        && agendamento.getEspecialidade().equals(especialidade)
                        && agendamento.getDataHora().toLocalDate().equals(data)
        );
    }

    /**
     * RF11 - Remarca uma consulta verificando a disponibilidade.
     *
     * @param codigo código do agendamento
     * @param novaDataHora nova data e horário
     * @param motivo motivo da alteração
     * @return agendamento atualizado
     */
    public Agendamento reagendar(
            String codigo,
            LocalDateTime novaDataHora,
            String motivo) {

        Agendamento agendamento = buscarPorCodigo(codigo);

        if (!agendamento.getProfissional().isDisponivel()) {
            throw new RegraNegocioException(
                    "Não é possível reagendar: o profissional está indisponível."
            );
        }

        if (novaDataHora == null) {
            throw new IllegalArgumentException(
                    "A nova data e horário são obrigatórios."
            );
        }

        validarDisponibilidade(
                agendamento.getProfissional(),
                novaDataHora,
                agendamento.getCodigo()
        );

        // Guarda o estado anterior antes da alteração.
        Agendamento.EstadoAnterior estadoAnterior =
                agendamento.capturarEstadoAnterior();

        // Realiza o reagendamento.
        agendamento.reagendar(
                novaDataHora,
                relogio.agora(),
                motivo
        );

        // Registra a operação no histórico.
        if (historicoService != null) {
            historicoService.registrar(
                    TipoOperacao.REMARCACAO_CONSULTA,
                    "Reagendamento de consulta",
                    agendamento.getCodigo(),
                    true,
                    motivo,
                    estadoAnterior
            );
        }

        return agendamento;
    }

    /**
     * RF12 - Cancela uma consulta registrando o motivo
     * e o horário simulado.
     *
     * @param codigo código do agendamento
     * @param motivo motivo obrigatório do cancelamento
     * @return agendamento após o cancelamento
     */
    public Agendamento cancelar(String codigo, String motivo) {

        // Localiza o agendamento que será cancelado.
        Agendamento agendamento = buscarPorCodigo(codigo);

        // Guarda o estado completo antes de cancelar.
        Agendamento.EstadoAnterior estadoAnterior =
                agendamento.capturarEstadoAnterior();

        // Executa o cancelamento usando o relógio simulado.
        agendamento.cancelar(motivo, relogio.agora());

        // Registra a operação para permitir o desfazer.
        if (historicoService != null) {
            historicoService.registrar(
                    TipoOperacao.CANCELAMENTO_CONSULTA,
                    "Cancelamento de consulta",
                    agendamento.getCodigo(),
                    true,
                    motivo,
                    estadoAnterior
            );
        }

        return agendamento;
    }

    /**
     * Localiza um agendamento pelo código.
     *
     * @param codigo código do agendamento
     * @return agendamento encontrado
     * @throws IllegalArgumentException se o código for inválido
     * @throws RegraNegocioException se o agendamento não for encontrado
     */
    public Agendamento buscarPorCodigo(String codigo) {

        if (codigo == null || codigo.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "O código do agendamento é obrigatório."
            );
        }

        Optional<Agendamento> encontrado = agendamentos.buscarPrimeiro(
                agendamento ->
                        agendamento.getCodigo().equalsIgnoreCase(codigo.trim())
        );

        return encontrado.orElseThrow(() ->
                new EntidadeNaoEncontradaException("Agendamento", codigo.trim())
        );
    }

    /**
     * Retorna todos os agendamentos na ordem de inclusão.
     *
     * @return lista de agendamentos
     */
    public List<Agendamento> listarTodos() {
        return agendamentos.listarDoPrimeiroAoUltimo();
    }

    /**
     * Valida os dados obrigatórios do agendamento.
     *
     * @param paciente paciente da consulta
     * @param profissional profissional responsável
     * @param especialidade especialidade da consulta
     * @param dataHora data e hora desejadas
     */
    private void validarDados(
            Paciente paciente,
            Profissional profissional,
            Especialidade especialidade,
            LocalDateTime dataHora) {

        if (paciente == null || profissional == null
                || especialidade == null || dataHora == null) {

            throw new IllegalArgumentException(
                    "Paciente, profissional, especialidade, data e horário são obrigatórios."
            );
        }

        if (!profissional.getEspecialidade().equals(especialidade)) {
            throw new RegraNegocioException(
                    "A especialidade não corresponde ao profissional selecionado."
            );
        }

        if (!especialidade.isAtiva()) {
            throw new RegraNegocioException(
                    "Não é possível realizar agendamento para uma especialidade inativa."
            );
        }
    }

    /**
     * RF24 - Solicita ao serviço de histórico o desfazer
     * da última operação.
     *
     * @param confirmar informa se o usuário confirmou a operação
     * @return true se a operação foi desfeita
     * @throws RegraNegocioException se o histórico não estiver configurado
     */
    public boolean desfazerUltimaOperacao(boolean confirmar) {

        // Verifica se o histórico foi associado ao serviço.
        if (historicoService == null) {
            throw new RegraNegocioException(
                    "O serviço de histórico não foi configurado."
            );
        }

        // Delega a execução ao serviço responsável pelo histórico.
        return historicoService.desfazerUltimaOperacao(this, confirmar);
    }

    /**
     * RF24 - Consulta a última operação disponível na pilha.
     *
     * @return operação que está no topo da pilha
     * @throws RegraNegocioException se o histórico não estiver configurado
     */
    public OperacaoHistorico consultarUltimaOperacao() {

        if (historicoService == null) {
            throw new RegraNegocioException(
                    "O serviço de histórico não foi configurado."
            );
        }

        return historicoService.consultarUltimaOperacao();
    }

    /**
     * Consulta a operação no topo da pilha de forma segura quando o histórico pode estar vazio.
     *
     * @return Optional com a operação mais recente, ou vazio se a pilha estiver vazia
     * @throws RegraNegocioException se o histórico não estiver configurado
     */
    public Optional<OperacaoHistorico> consultarUltimaOperacaoOpcional() {

        if (historicoService == null) {
            throw new RegraNegocioException(
                    "O serviço de histórico não foi configurado."
            );
        }

        return historicoService.consultarUltimaOperacaoOpcional();
    }

    /**
     * Consulta todos os registros permanentes do histórico.
     *
     * @return lista de operações, incluindo as desfeitas
     * @throws RegraNegocioException se o histórico não estiver configurado
     */
    public List<OperacaoHistorico> listarHistorico() {

        if (historicoService == null) {
            throw new RegraNegocioException(
                    "O serviço de histórico não foi configurado."
            );
        }

        return historicoService.listarHistorico();
    }

    /**
     * Consulta a quantidade total de operações registradas.
     *
     * @return quantidade de operações, incluindo as desfeitas
     * @throws RegraNegocioException se o histórico não estiver configurado
     */
    public int quantidadeOperacoesHistorico() {

        if (historicoService == null) {
            throw new RegraNegocioException(
                    "O serviço de histórico não foi configurado."
            );
        }

        return historicoService.quantidadeOperacoes();
    }

    /**
     * Verifica se uma operação do histórico já foi desfeita.
     *
     * @param codigoOperacao código da operação consultada
     * @return true se a operação foi desfeita
     * @throws RegraNegocioException se o histórico não estiver configurado
     */
    public boolean operacaoFoiDesfeita(String codigoOperacao) {

        if (historicoService == null) {
            throw new RegraNegocioException(
                    "O serviço de histórico não foi configurado."
            );
        }

        return historicoService.foiDesfeita(codigoOperacao);
    }
}
