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

    private static final DateTimeFormatter FORMATADOR_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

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
        this.codigo = ValidacoesModelo.exigirTexto(codigo, "O código do agendamento é obrigatório.");
        this.paciente = ValidacoesModelo.exigirNaoNulo(paciente, "O paciente do agendamento é obrigatório.");
        this.profissional = ValidacoesModelo.exigirNaoNulo(profissional, "O profissional do agendamento é obrigatório.");
        this.especialidade = ValidacoesModelo.exigirNaoNulo(especialidade, "A especialidade do agendamento é obrigatória.");
        if (!profissional.getEspecialidade().equals(especialidade)) {
            throw new IllegalArgumentException(
                    "O profissional " + profissional.getNome() + " não atua na especialidade " + especialidade.getNome() + ".");
        }
        this.dataHora = ValidacoesModelo.exigirNaoNulo(dataHora, "A data e horário do agendamento são obrigatórios.");
        this.status = StatusAgendamento.AGENDADO;
    }

    /**
     * Altera data e horário da consulta, registrando quando a mudança foi feita.
     *
     * @param novaDataHora      nova data e horário
     * @param dataHoraAlteracao data e hora simulada da alteração
     * @param motivo            motivo opcional da remarcação
     * @throws IllegalStateException    se o agendamento não estiver AGENDADO
     * @throws IllegalArgumentException se as datas forem nulas
     */
    public void reagendar(LocalDateTime novaDataHora, LocalDateTime dataHoraAlteracao, String motivo) {
        exigirStatusAgendado("reagendar");
        this.dataHora = ValidacoesModelo.exigirNaoNulo(novaDataHora, "A nova data/hora do agendamento é obrigatória.");
        this.dataHoraUltimaAlteracao = ValidacoesModelo.exigirNaoNulo(
                dataHoraAlteracao, "A data/hora da alteração é obrigatória.");
        this.motivoUltimaAlteracao = ValidacoesModelo.normalizarOpcional(motivo);
    }

    /**
     * Cancela o agendamento e guarda o motivo e o horário do cancelamento.
     *
     * @param motivo               motivo obrigatório do cancelamento
     * @param dataHoraCancelamento data e hora simulada do cancelamento
     * @throws IllegalStateException    se o agendamento não estiver AGENDADO
     * @throws IllegalArgumentException se o motivo estiver vazio ou a data for nula
     */
    public void cancelar(String motivo, LocalDateTime dataHoraCancelamento) {
        exigirStatusAgendado("cancelar");
        this.motivoCancelamento = ValidacoesModelo.exigirTexto(motivo, "O motivo do cancelamento é obrigatório.");
        this.dataHoraCancelamento = ValidacoesModelo.exigirNaoNulo(
                dataHoraCancelamento, "A data/hora do cancelamento é obrigatória.");
        this.status = StatusAgendamento.CANCELADO;
    }

    /**
     * Volta um agendamento cancelado para AGENDADO (usado ao desfazer cancelamento).
     *
     * @throws IllegalStateException se o agendamento não estiver CANCELADO
     */
    public void reabrirAgendamento() {
        if (status != StatusAgendamento.CANCELADO) {
            throw new IllegalStateException(
                    "Só é possível reabrir um agendamento cancelado. Status atual: " + status.getDescricao() + ".");
        }
        this.status = StatusAgendamento.AGENDADO;
        this.motivoCancelamento = null;
        this.dataHoraCancelamento = null;
    }

    /**
     * Marca o agendamento como concluído.
     *
     * @throws IllegalStateException se o agendamento não estiver AGENDADO
     */
    public void marcarConcluido() {
        exigirStatusAgendado("concluir");
        this.status = StatusAgendamento.CONCLUIDO;
    }

    /**
     * Registra que o paciente faltou à consulta agendada.
     *
     * @throws IllegalStateException se o agendamento não estiver AGENDADO
     */
    public void marcarFalta() {
        exigirStatusAgendado("registrar falta");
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

    private void exigirStatusAgendado(String acao) {
        if (status != StatusAgendamento.AGENDADO) {
            throw new IllegalStateException(
                    "Não é possível " + acao + " um agendamento com status " + status.getDescricao() + ".");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Agendamento)) {
            return false;
        }
        Agendamento outro = (Agendamento) o;
        return Objects.equals(codigo, outro.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        return codigo + " | " + dataHora.format(FORMATADOR_DATA_HORA)
                + " | Paciente: " + paciente.getNome()
                + " | Profissional: " + profissional.getNome()
                + " (" + especialidade.getNome() + ") | " + status.getDescricao();
    }
}
