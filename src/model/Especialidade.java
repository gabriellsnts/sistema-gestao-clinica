package model;

import java.util.Objects;

/**
 * Especialidade médica ou setor de atendimento da clínica.
 */
public class Especialidade {

    private final String codigo;
    private String nome;
    private String descricao;
    private boolean ativa;

    /**
     * Cria uma especialidade ativa.
     *
     * @param codigo    código único da especialidade
     * @param nome      nome da especialidade
     * @param descricao descrição opcional (pode ser nula)
     * @throws IllegalArgumentException se código ou nome estiverem vazios
     */
    public Especialidade(String codigo, String nome, String descricao) {
        this.codigo = ValidacoesModelo.exigirTexto(codigo, "O código da especialidade é obrigatório.");
        this.nome = ValidacoesModelo.exigirTexto(nome, "O nome da especialidade é obrigatório.");
        this.descricao = ValidacoesModelo.normalizarOpcional(descricao);
        this.ativa = true;
    }

    /**
     * Atualiza nome e descrição, mantendo o código fixo.
     *
     * @param nome      novo nome da especialidade
     * @param descricao nova descrição opcional (pode ser nula)
     * @throws IllegalArgumentException se o nome estiver vazio
     */
    public void atualizarDados(String nome, String descricao) {
        this.nome = ValidacoesModelo.exigirTexto(nome, "O nome da especialidade é obrigatório.");
        this.descricao = ValidacoesModelo.normalizarOpcional(descricao);
    }

    /**
     * Desativa a especialidade sem apagar registros antigos.
     */
    public void inativar() {
        this.ativa = false;
    }

    /**
     * Reativa uma especialidade desativada.
     */
    public void reativar() {
        this.ativa = true;
    }

    /**
     * Retorna o código único da especialidade.
     *
     * @return código da especialidade
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Retorna o nome da especialidade.
     *
     * @return nome da especialidade
     */
    public String getNome() {
        return nome;
    }

    /**
     * Retorna a descrição da especialidade, ou null se não informada.
     *
     * @return descrição opcional ou null
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Indica se a especialidade está ativa.
     *
     * @return true se estiver ativa; false se inativa
     */
    public boolean isAtiva() {
        return ativa;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Especialidade)) {
            return false;
        }
        Especialidade outra = (Especialidade) o;
        return Objects.equals(codigo, outra.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        return codigo + " - " + nome + (ativa ? "" : " [INATIVA]");
    }
}
