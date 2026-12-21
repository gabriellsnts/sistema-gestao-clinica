package enums;

/**
 * Perfis de acesso disponíveis para autenticação simplificada na clínica.
 */
public enum PerfilAcesso {

    /** Perfil operacional da recepção (cadastros, agenda, triagem e atendimento). */
    RECEPCAO("Recepção"),

    /** Perfil gerencial da coordenação (acesso total, incluindo relatórios e indicadores). */
    COORDENACAO("Coordenação");

    private final String descricao;

    PerfilAcesso(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o nome legível do perfil de acesso.
     *
     * @return descrição do perfil
     */
    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
