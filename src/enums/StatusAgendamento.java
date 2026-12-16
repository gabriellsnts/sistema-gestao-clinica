package enums;

/**
 * Estados possíveis de um agendamento de consulta.
 */
public enum StatusAgendamento {

    /** Consulta confirmada e ocupando horário na agenda. */
    AGENDADO("Agendado"),

    /** Consulta cancelada (horário liberado). */
    CANCELADO("Cancelado"),

    /** Consulta já realizada. */
    CONCLUIDO("Concluído"),

    /** Paciente não compareceu à consulta agendada. */
    FALTOU("Faltou");

    private final String descricao;

    StatusAgendamento(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Verifica se este status ainda bloqueia o horário do profissional na agenda.
     *
     * @return true apenas quando o status for AGENDADO
     */
    public boolean ocupaHorario() {
        return this == AGENDADO;
    }

    /**
     * Retorna o nome legível do status.
     *
     * @return descrição do status
     */
    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
