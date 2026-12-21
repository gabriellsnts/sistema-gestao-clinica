package service;

import enums.PerfilAcesso;
import exception.RegraNegocioException;
import model.Usuario;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Serviço de autenticação simplificada por perfis (Recepção e Coordenação).
 *
 * Utiliza tabela hash ({@link HashMap}) para busca de usuários por login em O(1) médio
 * e algoritmo SHA-256 para armazenar e validar senhas sem mantê-las em texto puro.
 */
public class AutenticacaoService {

    private final Map<String, Usuario> usuariosPorLogin;
    private Usuario usuarioLogado;

    /**
     * Cria o serviço de autenticação já populado com os perfis padrão de demonstração.
     */
    public AutenticacaoService() {
        this.usuariosPorLogin = new HashMap<>();
        cadastrarUsuariosPadrao();
    }

    /**
     * Cadastra um novo usuário na tabela hash de credenciais.
     * Complexidade: O(1) médio.
     *
     * @param login  identificador de acesso único
     * @param nome   nome completo do usuário
     * @param senha  senha em texto (será convertida em hash SHA-256)
     * @param perfil perfil de acesso
     * @return usuário cadastrado
     * @throws RegraNegocioException se o login já existir ou os dados forem inválidos
     */
    public Usuario cadastrarUsuario(String login, String nome, String senha, PerfilAcesso perfil) {
        return registrarUsuarioInterno(login, nome, senha, perfil);
    }

    private Usuario registrarUsuarioInterno(String login, String nome, String senha, PerfilAcesso perfil) {
        if (login == null || login.trim().isEmpty()) {
            throw new RegraNegocioException("O login do usuário é obrigatório.");
        }
        if (senha == null || senha.trim().isEmpty()) {
            throw new RegraNegocioException("A senha do usuário é obrigatória.");
        }
        String chave = login.trim().toLowerCase();
        if (usuariosPorLogin.containsKey(chave)) {
            throw new RegraNegocioException("Já existe um usuário cadastrado com o login: " + chave + ".");
        }

        Usuario usuario = new Usuario(chave, nome, gerarHash(senha.trim()), perfil);
        usuariosPorLogin.put(chave, usuario);
        return usuario;
    }

    /**
     * Autentica um usuário comparando o hash SHA-256 da senha informada com o armazenado.
     * Complexidade: O(1) médio pela consulta na tabela hash.
     *
     * @param login login informado
     * @param senha senha informada
     * @return usuário autenticado
     * @throws RegraNegocioException se o usuário não existir ou a senha estiver incorreta
     */
    public Usuario autenticar(String login, String senha) {
        if (login == null || login.trim().isEmpty() || senha == null || senha.trim().isEmpty()) {
            throw new RegraNegocioException("Login e senha são obrigatórios.");
        }

        String chave = login.trim().toLowerCase();
        Usuario usuario = usuariosPorLogin.get(chave);
        if (usuario == null) {
            throw new RegraNegocioException("Usuário não encontrado para o login informado.");
        }

        String hashInformado = gerarHash(senha.trim());
        if (!usuario.getSenhaHash().equals(hashInformado)) {
            throw new RegraNegocioException("Senha incorreta para o usuário " + chave + ".");
        }

        this.usuarioLogado = usuario;
        return usuario;
    }

    /**
     * Encerra a sessão do usuário autenticado atualmente.
     */
    public void encerrarSessao() {
        this.usuarioLogado = null;
    }

    /**
     * Retorna o usuário atualmente autenticado, se houver.
     *
     * @return Optional com o usuário logado ou vazio
     */
    public Optional<Usuario> getUsuarioLogado() {
        return Optional.ofNullable(usuarioLogado);
    }

    /**
     * Verifica se há usuário logado e se seu perfil está entre os permitidos.
     *
     * @param perfisPermitidos perfis autorizados para a operação
     * @throws RegraNegocioException se não houver sessão ativa ou se o perfil não tiver permissão
     */
    public void exigirPermissao(PerfilAcesso... perfisPermitidos) {
        if (usuarioLogado == null) {
            throw new RegraNegocioException("É necessário estar autenticado para executar esta operação.");
        }
        if (perfisPermitidos == null || perfisPermitidos.length == 0) {
            return;
        }
        for (PerfilAcesso permitido : perfisPermitidos) {
            if (usuarioLogado.getPerfil() == permitido) {
                return;
            }
        }
        throw new RegraNegocioException(
                "Acesso negado para o perfil " + usuarioLogado.getPerfil().getDescricao()
                        + ". Esta funcionalidade é restrita à Coordenação.");
    }

    /**
     * Gera o hash SHA-256 em formato hexadecimal para uma senha.
     *
     * @param senha senha em texto
     * @return representação hexadecimal do hash
     */
    public static String gerarHash(String senha) {
        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("A senha para geração de hash não pode ser vazia.");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(senha.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível no ambiente Java.", erro);
        }
    }

    private void cadastrarUsuariosPadrao() {
        registrarUsuarioInterno("recepcao", "Atendente Recepção", "1234", PerfilAcesso.RECEPCAO);
        registrarUsuarioInterno("coordenacao", "Coordenação Clínica", "1234", PerfilAcesso.COORDENACAO);
    }
}
