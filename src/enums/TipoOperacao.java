package enums;

/**
 * Tipos de operações registradas na pilha de histórico e desfazer.
 */
public enum TipoOperacao {

    /** Inclusão de um novo paciente. */
    CADASTRO_PACIENTE("Cadastro de paciente"),

    /** Edição dos dados de um paciente. */
    ALTERACAO_PACIENTE("Alteração cadastral de paciente"),

    /** Inativação lógica de um paciente. */
    INATIVACAO_PACIENTE("Inativação de paciente"),

    /** Inclusão de uma nova especialidade. */
    CADASTRO_ESPECIALIDADE("Cadastro de especialidade"),

    /** Alteração, inativação ou reativação de uma especialidade. */
    ALTERACAO_ESPECIALIDADE("Alteração de especialidade"),

    /** Inclusão de um novo profissional. */
    CADASTRO_PROFISSIONAL("Cadastro de profissional"),

    /** Alteração de dados, especialidade ou disponibilidade de um profissional. */
    ALTERACAO_PROFISSIONAL("Alteração de profissional"),

    /** Criação de um novo agendamento. */
    AGENDAMENTO_CONSULTA("Agendamento de consulta"),

    /** Mudança de data ou horário de uma consulta. */
    REMARCACAO_CONSULTA("Remarcação de consulta"),

    /** Cancelamento de uma consulta agendada. */
    CANCELAMENTO_CONSULTA("Cancelamento de consulta"),

    /** Troca de estado durante triagem, fila ou chamada. */
    MUDANCA_ESTADO_ATENDIMENTO("Mudança de estado de atendimento"),

    /** Encerramento definitivo de um atendimento. */
    FINALIZACAO_ATENDIMENTO("Finalização de atendimento");

    private final String descricao;

    TipoOperacao(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o nome legível da operação.
     *
     * @return descrição do tipo de operação
     */
    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
