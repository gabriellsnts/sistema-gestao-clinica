package model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Paciente cadastrado na clínica.
 * Regra: o código nunca muda, e um paciente inativo mantém seu histórico acessível.
 */
public class Paciente {

    private final String codigo;
    private String nome;
    private LocalDate dataNascimento;
    private String telefone;
    private String contatoEmergencia;
    private boolean ativo;

    /**
     * Cria um paciente ativo no cadastro.
     *
     * @param codigo            código único do paciente
     * @param nome              nome completo do paciente
     * @param dataNascimento    data de nascimento fictícia
     * @param telefone          telefone fictício de contato
     * @param contatoEmergencia contato de emergência opcional (pode ser nulo)
     * @throws IllegalArgumentException se código, nome, data de nascimento ou telefone forem inválidos
     */
    public Paciente(
            String codigo,
            String nome,
            LocalDate dataNascimento,
            String telefone,
            String contatoEmergencia) {
        this.codigo = ValidacoesModelo.exigirTexto(codigo, "O código do paciente é obrigatório.");
        this.nome = ValidacoesModelo.exigirTexto(nome, "O nome do paciente é obrigatório.");
        this.dataNascimento = ValidacoesModelo.exigirNaoNulo(
                dataNascimento, "A data de nascimento do paciente é obrigatória.");
        this.telefone = ValidacoesModelo.exigirTexto(telefone, "O telefone do paciente é obrigatório.");
        this.contatoEmergencia = ValidacoesModelo.normalizarOpcional(contatoEmergencia);
        this.ativo = true;
    }

    /**
     * Atualiza os dados cadastrais do paciente, mantendo o código único.
     *
     * @param nome              novo nome do paciente
     * @param dataNascimento    nova data de nascimento
     * @param telefone          novo telefone fictício
     * @param contatoEmergencia novo contato de emergência opcional (pode ser nulo)
     * @throws IllegalArgumentException se nome, data de nascimento ou telefone forem inválidos
     */
    public void atualizarDados(
            String nome,
            LocalDate dataNascimento,
            String telefone,
            String contatoEmergencia) {
        this.nome = ValidacoesModelo.exigirTexto(nome, "O nome do paciente é obrigatório.");
        this.dataNascimento = ValidacoesModelo.exigirNaoNulo(
                dataNascimento, "A data de nascimento do paciente é obrigatória.");
        this.telefone = ValidacoesModelo.exigirTexto(telefone, "O telefone do paciente é obrigatório.");
        this.contatoEmergencia = ValidacoesModelo.normalizarOpcional(contatoEmergencia);
    }

    /**
     * Inativa o paciente sem apagar seu histórico de atendimentos.
     */
    public void inativar() {
        this.ativo = false;
    }

    /**
     * Reativa um paciente inativo (usado ao desfazer uma inativação).
     */
    public void reativar() {
        this.ativo = true;
    }

    /**
     * Gera uma cópia independente do paciente para guardar o estado anterior na pilha de desfazer.
     *
     * @return cópia com os mesmos dados e status atual do paciente
     */
    public Paciente criarCopia() {
        Paciente copia = new Paciente(codigo, nome, dataNascimento, telefone, contatoEmergencia);
        copia.ativo = this.ativo;
        return copia;
    }

    /**
     * Retorna o código único do paciente.
     *
     * @return código do paciente
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Retorna o nome do paciente.
     *
     * @return nome do paciente
     */
    public String getNome() {
        return nome;
    }

    /**
     * Retorna a data de nascimento do paciente.
     *
     * @return data de nascimento
     */
    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    /**
     * Retorna o telefone de contato do paciente.
     *
     * @return telefone fictício
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Retorna o contato de emergência, ou null se não informado.
     *
     * @return contato de emergência opcional ou null
     */
    public String getContatoEmergencia() {
        return contatoEmergencia;
    }

    /**
     * Indica se o cadastro do paciente está ativo.
     *
     * @return true se ativo; false se inativo
     */
    public boolean isAtivo() {
        return ativo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Paciente)) {
            return false;
        }
        Paciente outro = (Paciente) o;
        return Objects.equals(codigo, outro.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        String situacao = ativo ? "Ativo" : "Inativo";
        return codigo + " - " + nome + " | Tel: " + telefone + " | " + situacao;
    }
}
