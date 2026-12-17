package model;

import enums.Prioridade;
import enums.StatusAtendimento;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.OptionalLong;

/**
 * Atendimento de um paciente na clínica, da chegada até a finalização ou ausência.
 * Regra: só pode ser finalizado se estiver EM_ATENDIMENTO e não pode ser removido após finalizar.
 */
public class Atendimento {

    private static final DateTimeFormatter FORMATADOR_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String codigo;
    private final Paciente paciente;
    private final Especialidade especialidade;
    private final Agendamento agendamento;
    private Profissional profissional;
    private final LocalDateTime dataHoraChegada;
    private LocalDateTime dataHoraEntradaFila;
    private LocalDateTime dataHoraChamada;
    private LocalDateTime dataHoraTermino;
    private Prioridade prioridade;
    private StatusAtendimento status;
    private int quantidadeAusencias;
    private String observacaoAdministrativa;

    /**
     * Cria um atendimento no check-in do paciente (status inicial CHEGADA_REGISTRADA).
     *
     * @param codigo          código único do atendimento
     * @param paciente        paciente que chegou à clínica
     * @param especialidade   especialidade ou setor de destino
     * @param agendamento     agendamento prévio, ou null para atendimento sem agendamento
     * @param dataHoraChegada data e hora simulada da chegada
     * @throws IllegalArgumentException se faltar dado obrigatório ou o agendamento não bater com paciente/especialidade
     */
    public Atendimento(
            String codigo,
            Paciente paciente,
            Especialidade especialidade,
            Agendamento agendamento,
            LocalDateTime dataHoraChegada) {
        this.codigo = ValidacoesModelo.exigirTexto(codigo, "O código do atendimento é obrigatório.");
        this.paciente = ValidacoesModelo.exigirNaoNulo(paciente, "O paciente do atendimento é obrigatório.");
        this.especialidade = ValidacoesModelo.exigirNaoNulo(
                especialidade, "A especialidade do atendimento é obrigatória.");
        this.dataHoraChegada = ValidacoesModelo.exigirNaoNulo(
                dataHoraChegada, "A data e hora de chegada são obrigatórias.");

        if (agendamento != null) {
            if (!agendamento.getPaciente().equals(paciente)) {
                throw new IllegalArgumentException("O agendamento informado pertence a outro paciente.");
            }
            if (!agendamento.getEspecialidade().equals(especialidade)) {
                throw new IllegalArgumentException("O agendamento informado é de outra especialidade.");
            }
            this.profissional = agendamento.getProfissional();
        }
        this.agendamento = agendamento;
        this.status = StatusAtendimento.CHEGADA_REGISTRADA;
        this.quantidadeAusencias = 0;
    }

    /**
     * Registra a prioridade da triagem e coloca o atendimento na fila (status AGUARDANDO_FILA).
     *
     * @param prioridade          prioridade administrativa atribuída
     * @param dataHoraEntradaFila data e hora simulada de entrada na fila
     * @throws IllegalStateException    se o atendimento não estiver com status CHEGADA_REGISTRADA
     * @throws IllegalArgumentException se prioridade/horário forem nulos ou anteriores à chegada
     */
    public void registrarTriagemEEntradaNaFila(Prioridade prioridade, LocalDateTime dataHoraEntradaFila) {
        if (status != StatusAtendimento.CHEGADA_REGISTRADA) {
            throw new IllegalStateException(
                    "Só é possível realizar triagem após chegada registrada. Status atual: "
                            + status.getDescricao() + ".");
        }
        this.prioridade = ValidacoesModelo.exigirNaoNulo(prioridade, "A prioridade da triagem é obrigatória.");
        LocalDateTime entrada = ValidacoesModelo.exigirNaoNulo(
                dataHoraEntradaFila, "A data/hora de entrada na fila é obrigatória.");
        if (entrada.isBefore(dataHoraChegada)) {
            throw new IllegalArgumentException("A entrada na fila não pode ser anterior ao horário de chegada.");
        }
        this.dataHoraEntradaFila = entrada;
        this.status = StatusAtendimento.AGUARDANDO_FILA;
    }

    /**
     * Chama o paciente da fila para iniciar o atendimento (status EM_ATENDIMENTO).
     *
     * @param profissional    profissional que vai atender
     * @param dataHoraChamada data e hora simulada da chamada
     * @throws IllegalStateException    se o status não for AGUARDANDO_FILA
     * @throws IllegalArgumentException se profissional/horário forem inválidos ou de outra especialidade
     */
    public void iniciarAtendimento(Profissional profissional, LocalDateTime dataHoraChamada) {
        if (status != StatusAtendimento.AGUARDANDO_FILA) {
            throw new IllegalStateException(
                    "Só é possível chamar um paciente que esteja aguardando na fila. Status atual: "
                            + status.getDescricao() + ".");
        }
        Profissional prof = ValidacoesModelo.exigirNaoNulo(
                profissional, "O profissional responsável pela chamada é obrigatório.");
        if (!prof.getEspecialidade().equals(especialidade)) {
            throw new IllegalArgumentException(
                    "O profissional " + prof.getNome() + " não atende na especialidade "
                            + especialidade.getNome() + ".");
        }
        LocalDateTime chamada = ValidacoesModelo.exigirNaoNulo(
                dataHoraChamada, "A data e hora da chamada são obrigatórias.");
        if (dataHoraEntradaFila != null && chamada.isBefore(dataHoraEntradaFila)) {
            throw new IllegalArgumentException("O horário da chamada não pode ser anterior à entrada na fila.");
        }
        this.profissional = prof;
        this.dataHoraChamada = chamada;
        this.status = StatusAtendimento.EM_ATENDIMENTO;
    }

    /**
     * Soma uma ausência na chamada e devolve o paciente para a fila (status AGUARDANDO_FILA).
     *
     * @throws IllegalStateException se o paciente não estiver na fila nem em chamada
     */
    public void registrarAusenciaComRetornoAFila() {
        exigirAtivoNaFilaOuChamada("registrar ausência com retorno");
        this.quantidadeAusencias++;
        this.dataHoraChamada = null;
        this.status = StatusAtendimento.AGUARDANDO_FILA;
    }

    /**
     * Encerra a chamada em definitivo por ausência do paciente (status AUSENTE).
     *
     * @param dataHoraEncerramento data e hora simulada do encerramento
     * @throws IllegalStateException    se o paciente não estiver na fila nem em chamada
     * @throws IllegalArgumentException se o horário for nulo ou anterior à chegada
     */
    public void encerrarPorAusencia(LocalDateTime dataHoraEncerramento) {
        exigirAtivoNaFilaOuChamada("encerrar por ausência");
        LocalDateTime encerramento = ValidacoesModelo.exigirNaoNulo(
                dataHoraEncerramento, "A data/hora do encerramento por ausência é obrigatória.");
        if (encerramento.isBefore(dataHoraChegada)) {
            throw new IllegalArgumentException("O encerramento não pode ser anterior ao horário de chegada.");
        }
        this.quantidadeAusencias++;
        this.dataHoraTermino = encerramento;
        this.status = StatusAtendimento.AUSENTE;
    }

    /**
     * Finaliza um atendimento em andamento, salvando término e observação administrativa.
     *
     * @param dataHoraTermino          data e hora simulada de término
     * @param observacaoAdministrativa observação administrativa obrigatória
     * @throws IllegalStateException    se o atendimento não estiver EM_ATENDIMENTO
     * @throws IllegalArgumentException se o término for inválido ou a observação estiver vazia
     */
    public void finalizar(LocalDateTime dataHoraTermino, String observacaoAdministrativa) {
        if (status != StatusAtendimento.EM_ATENDIMENTO) {
            throw new IllegalStateException(
                    "Só é possível finalizar um atendimento que esteja em andamento. Status atual: "
                            + status.getDescricao() + ".");
        }
        LocalDateTime termino = ValidacoesModelo.exigirNaoNulo(
                dataHoraTermino, "A data e hora de término são obrigatórias.");
        if (dataHoraChamada != null && termino.isBefore(dataHoraChamada)) {
            throw new IllegalArgumentException("O horário de término não pode ser anterior ao horário da chamada.");
        }
        this.observacaoAdministrativa = ValidacoesModelo.exigirTexto(
                observacaoAdministrativa, "A observação administrativa de encerramento é obrigatória.");
        this.dataHoraTermino = termino;
        this.status = StatusAtendimento.FINALIZADO;
    }

    /**
     * Calcula os minutos de espera entre a chegada e a chamada.
     *
     * @return minutos de espera, ou vazio se o paciente ainda não foi chamado
     */
    public OptionalLong calcularTempoEsperaMinutos() {
        if (dataHoraChamada == null) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(Duration.between(dataHoraChegada, dataHoraChamada).toMinutes());
    }

    /**
     * Indica se o atendimento veio de um agendamento prévio.
     *
     * @return true se agendado; false se for atendimento não agendado
     */
    public boolean isAgendado() {
        return agendamento != null;
    }

    /**
     * Retorna o código único do atendimento.
     *
     * @return código do atendimento
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Retorna o paciente atendido.
     *
     * @return paciente do atendimento
     */
    public Paciente getPaciente() {
        return paciente;
    }

    /**
     * Retorna a especialidade do atendimento.
     *
     * @return especialidade vinculada
     */
    public Especialidade getEspecialidade() {
        return especialidade;
    }

    /**
     * Retorna o agendamento vinculado, ou null quando não agendado.
     *
     * @return agendamento prévio ou null
     */
    public Agendamento getAgendamento() {
        return agendamento;
    }

    /**
     * Retorna o profissional responsável, ou null antes da definição na chamada.
     *
     * @return profissional do atendimento ou null
     */
    public Profissional getProfissional() {
        return profissional;
    }

    /**
     * Retorna a data e hora de chegada na recepção.
     *
     * @return horário de chegada
     */
    public LocalDateTime getDataHoraChegada() {
        return dataHoraChegada;
    }

    /**
     * Retorna quando o paciente entrou na fila, ou null antes da triagem.
     *
     * @return horário de entrada na fila ou null
     */
    public LocalDateTime getDataHoraEntradaFila() {
        return dataHoraEntradaFila;
    }

    /**
     * Retorna quando o paciente foi chamado, ou null antes da chamada.
     *
     * @return horário da chamada ou null
     */
    public LocalDateTime getDataHoraChamada() {
        return dataHoraChamada;
    }

    /**
     * Retorna quando o atendimento foi finalizado ou encerrado, ou null se ainda ativo.
     *
     * @return horário de término ou null
     */
    public LocalDateTime getDataHoraTermino() {
        return dataHoraTermino;
    }

    /**
     * Retorna a prioridade atribuída na triagem, ou null antes da triagem.
     *
     * @return prioridade do atendimento ou null
     */
    public Prioridade getPrioridade() {
        return prioridade;
    }

    /**
     * Retorna a etapa atual do atendimento.
     *
     * @return status do atendimento
     */
    public StatusAtendimento getStatus() {
        return status;
    }

    /**
     * Retorna quantas ausências o paciente teve durante as chamadas.
     *
     * @return total de ausências registradas
     */
    public int getQuantidadeAusencias() {
        return quantidadeAusencias;
    }

    /**
     * Retorna a observação administrativa do encerramento, ou null se não finalizado.
     *
     * @return observação administrativa ou null
     */
    public String getObservacaoAdministrativa() {
        return observacaoAdministrativa;
    }

    private void exigirAtivoNaFilaOuChamada(String acao) {
        if (status != StatusAtendimento.EM_ATENDIMENTO && status != StatusAtendimento.AGUARDANDO_FILA) {
            throw new IllegalStateException(
                    "Não é possível " + acao + " para um atendimento com status " + status.getDescricao() + ".");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Atendimento)) {
            return false;
        }
        Atendimento outro = (Atendimento) o;
        return Objects.equals(codigo, outro.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        String tipo = isAgendado() ? "Agendado" : "Não agendado";
        String textoPrioridade = prioridade != null ? prioridade.getDescricao() : "Sem triagem";
        return codigo + " | Paciente: " + paciente.getNome()
                + " | " + especialidade.getNome()
                + " | Chegada: " + dataHoraChegada.format(FORMATADOR_DATA_HORA)
                + " | Prioridade: " + textoPrioridade
                + " | " + tipo
                + " | " + status.getDescricao();
    }
}
