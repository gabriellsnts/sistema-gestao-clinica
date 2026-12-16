package enums;

/**
 * Etapas do atendimento desde a chegada do paciente até o encerramento.
 */
public enum StatusAtendimento {

    /** Paciente chegou à recepção, antes da triagem. */
    CHEGADA_REGISTRADA("Chegada registrada"),

    /** Paciente triado e aguardando chamada na fila da especialidade. */
    AGUARDANDO_FILA("Aguardando na fila"),

    /** Paciente chamado e sendo atendido pelo profissional. */
    EM_ATENDIMENTO("Em atendimento"),

    /** Atendimento concluído (registro definitivo no histórico). */
    FINALIZADO("Finalizado"),

    /** Chamada encerrada porque o paciente não respondeu. */
    AUSENTE("Ausente");

    private final String descricao;

    StatusAtendimento(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o nome legível da etapa atual.
     *
     * @return descrição do estado
     */
    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
