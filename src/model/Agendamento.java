
package model;

import enums.StatusAgendamento;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Consulta agendada entre um paciente e um profissional em uma data e horário.
 * Regra: remarcações e cancelamentos só valem enquanto o status for AGENDADO.
 */
public class Agendamento {

    private static final DateTimeFormatter FORMATADOR_DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String codigo;
    private final Paciente paciente;
    private final Profissional profissional;
    private final Especialidade especialidade;

    private LocalDateTime dataHora;
    private StatusAgendamento status;
    private String motivoCancelamento;
    private LocalDateTime dataHoraCancelamento;
    private String motivoUltimaAlteracao;
    private LocalDateTime dataHoraUltimaAlteracao;

    /**
     * Representa uma cópia dos dados de um agendamento antes de uma alteração.
     * É utilizada para restaurar o estado anterior durante o desfazer.
     */
    public static final class EstadoAnterior {

        private final LocalDateTime dataHora;
        private final StatusAgendamento status;
        private final String motivoCancelamento;
        private final LocalDateTime dataHoraCancelamento;
        private final String motivoUltimaAlteracao;
        private final LocalDateTime dataHoraUltimaAlteracao;

        /**
         * Cria uma cópia dos dados anteriores do agendamento.
         *
         * @param agendamento agendamento cujos dados serão copiados
         */
        private EstadoAnterior(Agendamento agendamento) {
            this.dataHora = agendamento.dataHora;
            this.status = agendamento.status;
            this.motivoCancelamento = agendamento.motivoCancelamento;
            this.dataHoraCancelamento = agendamento.dataHoraCancelamento;
            this.motivoUltimaAlteracao = agendamento.motivoUltimaAlteracao;
            this.dataHoraUltimaAlteracao = agendamento.dataHoraUltimaAlteracao;
        }

        /**
         * Retorna a data e horário salvos neste retrato.
         *
         * @return data e hora anteriores
         */
        public LocalDateTime getDataHora() {
            return dataHora;
        }

        /**
         * Retorna o status salvo neste retrato.
         *
         * @return status anterior
         */
        public StatusAgendamento getStatus() {
            return status;
        }
    }

    /**
     * Cria um agendamento confirmado (status inicial AGENDADO).
     *
     * @param codigo        código único do agendamento
     * @param paciente      paciente da consulta
     * @param profissional  profissional responsável
     * @param especialidade especialidade da consulta (deve ser a mesma do profissional)
     * @param dataHora      data e horário marcados
     * @throws IllegalArgumentException se algum dado obrigatório faltar ou a especialidade não bater
     */
    public Agendamento(
            String codigo,
            Paciente paciente,
            Profissional profissional,
            Especialidade especialidade,
            LocalDateTime dataHora) {

        // Valida os dados obrigatórios do agendamento.
        this.codigo = ValidacoesModelo.exigirTexto(
                codigo, "O código do agendamento é obrigatório.");

        this.paciente = ValidacoesModelo.exigirNaoNulo(
                paciente, "O paciente do agendamento é obrigatório.");

        this.profissional = ValidacoesModelo.exigirNaoNulo(
                profissional, "O profissional do agendamento é obrigatório.");

        this.especialidade = ValidacoesModelo.exigirNaoNulo(
                especialidade, "A especialidade do agendamento é obrigatória.");

        // Verifica se a especialidade corresponde à atuação do profissional.
        if (!profissional.getEspecialidade().equals(especialidade)) {
            throw new IllegalArgumentException(
                    "O profissional " + profissional.getNome()
                            + " não atua na especialidade "
                            + especialidade.getNome() + ".");
        }

        this.dataHora = ValidacoesModelo.exigirNaoNulo(
                dataHora, "A data e horário do agendamento são obrigatórios.");

        // Todo novo agendamento começa com status AGENDADO.
        this.status = StatusAgendamento.AGENDADO;
    }

    /**
     * Altera data e horário da consulta, registrando quando a mudança foi feita.
     *
     * @param novaDataHora      nova data e horário
     * @param dataHoraAlteracao data e hora simulada da alteração
     * @param motivo            motivo opcional da remarcação
     * @throws IllegalStateException se o agendamento não estiver AGENDADO
     * @throws IllegalArgumentException se as datas forem nulas
     */
    public void reagendar(
            LocalDateTime novaDataHora,
            LocalDateTime dataHoraAlteracao,
            String motivo) {

        // Verifica se o agendamento ainda está ativo.
        exigirStatusAgendado("reagendar");

        // Valida os dados antes de modificar o agendamento.
        LocalDateTime novaDataValidada = ValidacoesModelo.exigirNaoNulo(
                novaDataHora,
                "A nova data/hora do agendamento é obrigatória.");

        LocalDateTime dataAlteracaoValidada = ValidacoesModelo.exigirNaoNulo(
                dataHoraAlteracao,
                "A data/hora da alteração é obrigatória.");

        // Atualiza os dados somente depois de todas as validações.
        this.dataHora = novaDataValidada;
        this.dataHoraUltimaAlteracao = dataAlteracaoValidada;
        this.motivoUltimaAlteracao = ValidacoesModelo.normalizarOpcional(motivo);
    }

    /**
     * Cancela o agendamento e guarda o motivo e o horário do cancelamento.
     *
     * @param motivo               motivo obrigatório do cancelamento
     * @param dataHoraCancelamento data e hora simulada do cancelamento
     * @throws IllegalStateException se o agendamento não estiver AGENDADO
     * @throws IllegalArgumentException se o motivo estiver vazio ou a data for nula
     */
    public void cancelar(String motivo, LocalDateTime dataHoraCancelamento) {

        // Verifica se o agendamento ainda pode ser cancelado.
        exigirStatusAgendado("cancelar");

        // Valida todos os dados antes de alterar o estado.
        String motivoValidado = ValidacoesModelo.exigirTexto(
                motivo, "O motivo do cancelamento é obrigatório.");

        LocalDateTime dataCancelamentoValidada = ValidacoesModelo.exigirNaoNulo(
                dataHoraCancelamento,
                "A data/hora do cancelamento é obrigatória.");

        // Registra os dados do cancelamento.
        this.motivoCancelamento = motivoValidado;
        this.dataHoraCancelamento = dataCancelamentoValidada;
        this.status = StatusAgendamento.CANCELADO;
    }

    /**
     * Volta um agendamento cancelado para AGENDADO (usado ao desfazer cancelamento).
     *
     * @throws IllegalStateException se o agendamento não estiver CANCELADO
     */
    public void reabrirAgendamento() {

        // Só permite reabrir um agendamento que foi cancelado.
        if (status != StatusAgendamento.CANCELADO) {
            throw new IllegalStateException(
                    "Só é possível reabrir um agendamento cancelado. Status atual: "
                            + status.getDescricao() + ".");
        }

        // Recupera o status e limpa os dados do cancelamento.
        this.status = StatusAgendamento.AGENDADO;
        this.motivoCancelamento = null;
        this.dataHoraCancelamento = null;
    }

    /**
     * Desfaz a criação de um agendamento, mantendo seu registro
     * na lista para preservar o histórico da clínica.
     *
     * @throws IllegalStateException se o agendamento não estiver AGENDADO
     */
    public void desfazerAgendamento() {

        // Só permite desfazer um agendamento ainda ativo.
        exigirStatusAgendado("desfazer");

        // Altera o estado sem remover o registro da lista.
        this.status = StatusAgendamento.DESFEITO;
    }

    /**
     * Restaura a data e o horário anteriores de um reagendamento.
     *
     * @param dataAnterior data e horário que estavam marcados anteriormente
     * @throws IllegalArgumentException se a data anterior for nula
     * @throws IllegalStateException se o agendamento não estiver AGENDADO
     */
    public void restaurarDataHora(LocalDateTime dataAnterior) {

        // A restauração só pode ocorrer em um agendamento ativo.
        exigirStatusAgendado("restaurar a data e horário");

        // Recupera a data e o horário anteriores.
        this.dataHora = ValidacoesModelo.exigirNaoNulo(
                dataAnterior,
                "A data anterior do agendamento é obrigatória.");

        // Limpa os dados da última alteração desfeita.
        this.motivoUltimaAlteracao = null;
        this.dataHoraUltimaAlteracao = null;
    }

    /**
     * Cria uma cópia do estado atual do agendamento.
     *
     * @return cópia dos dados atuais do agendamento
     */
    public EstadoAnterior capturarEstadoAnterior() {

        // Guarda todos os dados necessários para uma possível restauração.
        return new EstadoAnterior(this);
    }

    /**
     * Restaura os dados de um agendamento para seu estado anterior.
     *
     * @param estadoAnterior estado que deverá ser recuperado
     * @throws IllegalArgumentException se o estado for nulo
     */
    public void restaurarEstadoAnterior(EstadoAnterior estadoAnterior) {

        // Verifica se o estado recebido é válido.
        if (estadoAnterior == null) {
            throw new IllegalArgumentException(
                    "O estado anterior do agendamento é obrigatório.");
        }

        // Recupera a data e o horário.
        this.dataHora = estadoAnterior.dataHora;

        // Recupera o status anterior.
        this.status = estadoAnterior.status;

        // Recupera os dados de cancelamento.
        this.motivoCancelamento = estadoAnterior.motivoCancelamento;
        this.dataHoraCancelamento = estadoAnterior.dataHoraCancelamento;

        // Recupera os dados da última alteração.
        this.motivoUltimaAlteracao = estadoAnterior.motivoUltimaAlteracao;
        this.dataHoraUltimaAlteracao = estadoAnterior.dataHoraUltimaAlteracao;
    }

    /**
     * Marca o agendamento como concluído.
     *
     * @throws IllegalStateException se o agendamento não estiver AGENDADO
     */
    public void marcarConcluido() {

        // Verifica se o agendamento está ativo.
        exigirStatusAgendado("concluir");

        // Atualiza o status para CONCLUIDO.
        this.status = StatusAgendamento.CONCLUIDO;
    }

    /**
     * Registra que o paciente faltou à consulta agendada.
     *
     * @throws IllegalStateException se o agendamento não estiver AGENDADO
     */
    public void marcarFalta() {

        // Verifica se o agendamento está ativo.
        exigirStatusAgendado("registrar falta");

        // Atualiza o status para FALTOU.
        this.status = StatusAgendamento.FALTOU;
    }

    /**
     * Verifica se o agendamento ainda bloqueia o horário do profissional.
     *
     * @return true se ocupar horário; false caso contrário
     */
    public boolean ocupaHorario() {
        return status.ocupaHorario();
    }

    /**
     * Retorna o código único do agendamento.
     *
     * @return código do agendamento
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Retorna o paciente vinculado ao agendamento.
     *
     * @return paciente da consulta
     */
    public Paciente getPaciente() {
        return paciente;
    }

    /**
     * Retorna o profissional vinculado ao agendamento.
     *
     * @return profissional responsável
     */
    public Profissional getProfissional() {
        return profissional;
    }

    /**
     * Retorna a especialidade da consulta.
     *
     * @return especialidade do agendamento
     */
    public Especialidade getEspecialidade() {
        return especialidade;
    }

    /**
     * Retorna a data e o horário da consulta.
     *
     * @return data e hora agendadas
     */
    public LocalDateTime getDataHora() {
        return dataHora;
    }

    /**
     * Retorna o status atual do agendamento.
     *
     * @return status do agendamento
     */
    public StatusAgendamento getStatus() {
        return status;
    }

    /**
     * Retorna o motivo do cancelamento, ou null se não foi cancelado.
     *
     * @return motivo do cancelamento ou null
     */
    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }

    /**
     * Retorna quando foi cancelado, ou null se não foi cancelado.
     *
     * @return data/hora do cancelamento ou null
     */
    public LocalDateTime getDataHoraCancelamento() {
        return dataHoraCancelamento;
    }

    /**
     * Retorna o motivo da última remarcação, ou null se não informado.
     *
     * @return motivo da alteração ou null
     */
    public String getMotivoUltimaAlteracao() {
        return motivoUltimaAlteracao;
    }

    /**
     * Retorna quando foi remarcado pela última vez, ou null se nunca remarcado.
     *
     * @return data/hora da última alteração ou null
     */
    public LocalDateTime getDataHoraUltimaAlteracao() {
        return dataHoraUltimaAlteracao;
    }

    /**
     * Verifica se o agendamento está com status AGENDADO.
     *
     * @param acao descrição da ação que está sendo realizada
     * @throws IllegalStateException se o status não for AGENDADO
     */
    private void exigirStatusAgendado(String acao) {

        // Impede operações em agendamentos que não estejam ativos.
        if (status != StatusAgendamento.AGENDADO) {
            throw new IllegalStateException(
                    "Não é possível " + acao
                            + " um agendamento com status "
                            + status.getDescricao() + ".");
        }
    }

    /**
     * Compara dois agendamentos pelo código único.
     *
     * @param o objeto utilizado na comparação
     * @return true se os códigos forem iguais
     */
    @Override
    public boolean equals(Object o) {

        // Verifica se são exatamente o mesmo objeto.
        if (this == o) {
            return true;
        }

        // Verifica se o objeto é um agendamento.
        if (!(o instanceof Agendamento)) {
            return false;
        }

        // Compara os códigos dos agendamentos.
        Agendamento outro = (Agendamento) o;
        return Objects.equals(codigo, outro.codigo);
    }

    /**
     * Gera o código hash do agendamento com base em seu identificador.
     *
     * @return código hash do agendamento
     */
    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    /**
     * Retorna uma representação textual do agendamento.
     *
     * @return dados principais do agendamento formatados
     */
    @Override
    public String toString() {
        return codigo + " | " + dataHora.format(FORMATADOR_DATA_HORA)
                + " | Paciente: " + paciente.getNome()
                + " | Profissional: " + profissional.getNome()
                + " (" + especialidade.getNome() + ") | "
                + status.getDescricao();
    }
}
