package model;

import enums.PerfilAcesso;

import java.util.Objects;

/**
 * Usuário autenticado do sistema da clínica, com senha armazenada em hash e perfil de acesso.
 */
public final class Usuario {

    private final String login;
    private final String nome;
    private final String senhaHash;
    private final PerfilAcesso perfil;

    /**
     * Cria um usuário com login único, nome, hash de senha e perfil.
     *
     * @param login     identificador único de acesso
     * @param nome      nome completo do usuário
     * @param senhaHash hash SHA-256 da senha
     * @param perfil    perfil de acesso atribuído
     */
    public Usuario(String login, String nome, String senhaHash, PerfilAcesso perfil) {
        this.login = ValidacoesModelo.exigirTexto(login, "O login do usuário é obrigatório.").toLowerCase();
        this.nome = ValidacoesModelo.exigirTexto(nome, "O nome do usuário é obrigatório.");
        this.senhaHash = ValidacoesModelo.exigirTexto(senhaHash, "O hash da senha é obrigatório.");
        this.perfil = ValidacoesModelo.exigirNaoNulo(perfil, "O perfil de acesso é obrigatório.");
    }

    /**
     * Retorna o login normalizado em minúsculas.
     *
     * @return login único do usuário
     */
    public String getLogin() {
        return login;
    }

    /**
     * Retorna o nome do usuário.
     *
     * @return nome completo
     */
    public String getNome() {
        return nome;
    }

    /**
     * Retorna o hash SHA-256 da senha.
     *
     * @return hash hexadecimal da senha
     */
    public String getSenhaHash() {
        return senhaHash;
    }

    /**
     * Retorna o perfil de acesso do usuário.
     *
     * @return perfil de acesso
     */
    public PerfilAcesso getPerfil() {
        return perfil;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Usuario)) {
            return false;
        }
        Usuario outro = (Usuario) o;
        return Objects.equals(login, outro.login);
    }

    @Override
    public int hashCode() {
        return Objects.hash(login);
    }

    @Override
    public String toString() {
        return nome + " (" + login + " | " + perfil.getDescricao() + ")";
    }
}
