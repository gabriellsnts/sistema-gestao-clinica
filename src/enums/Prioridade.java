package enums;

/**
 * Classificação de prioridade definida na triagem administrativa.
 */
public enum Prioridade {

    /** Prioridade máxima (atendimento imediato/preferencial). */
    ALTA("Alta", 3),

    /** Prioridade intermediária. */
    MEDIA("Média", 2),

    /** Prioridade normal (menor urgência). */
    BAIXA("Baixa", 1);

    private final String descricao;
    private final int peso;

    Prioridade(String descricao, int peso) {
        this.descricao = descricao;
        this.peso = peso;
    }

    /**
     * Retorna o nome legível da prioridade.
     *
     * @return descrição da prioridade
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Retorna o peso numérico usado para comparar prioridades.
     *
     * @return peso da prioridade (quanto maior, mais urgente)
     */
    public int getPeso() {
        return peso;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
