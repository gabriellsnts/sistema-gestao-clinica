package model;

import java.util.Objects;

/**
 * Profissional de saúde vinculado a uma especialidade da clínica.
 */
public class Profissional {

    private final String codigo;
    private String nome;
    private Especialidade especialidade;
    private boolean disponivel;

    /**
     * Cria um profissional disponível para atendimento.
     *
     * @param codigo        código único do profissional
     * @param nome          nome do profissional
     * @param especialidade especialidade em que atua
     * @throws IllegalArgumentException se código/nome estiverem vazios ou a especialidade for nula
     */
    public Profissional(String codigo, String nome, Especialidade especialidade) {
        this.codigo = ValidacoesModelo.exigirTexto(codigo, "O código do profissional é obrigatório.");
        this.nome = ValidacoesModelo.exigirTexto(nome, "O nome do profissional é obrigatório.");
        this.especialidade = ValidacoesModelo.exigirNaoNulo(
                especialidade, "A especialidade do profissional é obrigatória.");
        this.disponivel = true;
    }

    /**
     * Atualiza nome e especialidade, mantendo o código fixo.
     *
     * @param nome          novo nome do profissional
     * @param especialidade nova especialidade vinculada
     * @throws IllegalArgumentException se o nome estiver vazio ou a especialidade for nula
     */
    public void atualizarDados(String nome, Especialidade especialidade) {
        this.nome = ValidacoesModelo.exigirTexto(nome, "O nome do profissional é obrigatório.");
        this.especialidade = ValidacoesModelo.exigirNaoNulo(
                especialidade, "A especialidade do profissional é obrigatória.");
    }

    /**
     * Altera se o profissional está disponível para atender.
     *
     * @param disponivel true para disponível; false para indisponível
     */
    public void alterarDisponibilidade(boolean disponivel) {
        this.disponivel = disponivel;
    }

    /**
     * Retorna o código único do profissional.
     *
     * @return código do profissional
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Retorna o nome do profissional.
     *
     * @return nome do profissional
     */
    public String getNome() {
        return nome;
    }

    /**
     * Retorna a especialidade do profissional.
     *
     * @return especialidade vinculada
     */
    public Especialidade getEspecialidade() {
        return especialidade;
    }

    /**
     * Indica se o profissional está disponível.
     *
     * @return true se disponível; false se indisponível
     */
    public boolean isDisponivel() {
        return disponivel;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Profissional)) {
            return false;
        }
        Profissional outro = (Profissional) o;
        return Objects.equals(codigo, outro.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        String status = disponivel ? "Disponível" : "Indisponível";
        return codigo + " - " + nome + " (" + especialidade.getNome() + " | " + status + ")";
    }
}
