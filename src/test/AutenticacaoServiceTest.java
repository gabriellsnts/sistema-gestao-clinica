package test;

import enums.PerfilAcesso;
import exception.RegraNegocioException;
import model.Usuario;
import service.AutenticacaoService;

import java.util.Objects;

/**
 * Testes unitários do serviço de autenticação por tabela hash e perfis de acesso.
 */
public class AutenticacaoServiceTest {

    /**
     * Executa os cenários de validação da autenticação por hash e controle de permissões.
     *
     * @param args argumentos de linha de comando (não utilizados)
     */
    public static void main(String[] args) {
        testarHashNaoArmazenaTextoPuro();
        testarLoginPadraoEControleDePermissao();
        testarErrosDeLoginECadastroDuplicado();

        System.out.println("Todos os testes de autenticação por hash passaram com sucesso!");
    }

    private static void testarHashNaoArmazenaTextoPuro() {
        AutenticacaoService auth = new AutenticacaoService();
        Usuario novo = auth.cadastrarUsuario("maria.rec", "Maria Recepção", "segredo123", PerfilAcesso.RECEPCAO);

        verificarVerdadeiro(!"segredo123".equals(novo.getSenhaHash()), "Senha não deve ser guardada em texto puro");
        verificarIgual(64, novo.getSenhaHash().length(), "Hash SHA-256 deve ter 64 caracteres hexadecimais");
        verificarIgual(AutenticacaoService.gerarHash("segredo123"), novo.getSenhaHash(), "Hash deve ser determinístico");
    }

    private static void testarLoginPadraoEControleDePermissao() {
        AutenticacaoService auth = new AutenticacaoService();

        Usuario rec = auth.autenticar("recepcao", "1234");
        verificarIgual(PerfilAcesso.RECEPCAO, rec.getPerfil(), "Perfil de recepção incorreto");
        auth.exigirPermissao(PerfilAcesso.RECEPCAO, PerfilAcesso.COORDENACAO);

        exigirExcecao(RegraNegocioException.class,
                () -> auth.exigirPermissao(PerfilAcesso.COORDENACAO),
                "Perfil Recepção não deve acessar função restrita à Coordenação");

        auth.encerrarSessao();
        verificarVerdadeiro(auth.getUsuarioLogado().isEmpty(), "Sessão deve ficar vazia após logout");

        Usuario coord = auth.autenticar("coordenacao", "1234");
        verificarIgual(PerfilAcesso.COORDENACAO, coord.getPerfil(), "Perfil de coordenação incorreto");
        auth.exigirPermissao(PerfilAcesso.COORDENACAO);
    }

    private static void testarErrosDeLoginECadastroDuplicado() {
        AutenticacaoService auth = new AutenticacaoService();

        exigirExcecao(RegraNegocioException.class,
                () -> auth.autenticar("inexistente", "1234"),
                "Usuário inexistente deve ser recusado");

        exigirExcecao(RegraNegocioException.class,
                () -> auth.autenticar("recepcao", "errada"),
                "Senha incorreta deve ser recusada");

        exigirExcecao(RegraNegocioException.class,
                () -> auth.cadastrarUsuario("recepcao", "Duplicado", "9999", PerfilAcesso.RECEPCAO),
                "Login duplicado na tabela hash deve ser recusado");
    }

    private static void verificarIgual(Object esperado, Object atual, String mensagem) {
        if (!Objects.equals(esperado, atual)) {
            throw new AssertionError(mensagem + " | Esperado: " + esperado + ", Atual: " + atual);
        }
    }

    private static void verificarVerdadeiro(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }

    private static void exigirExcecao(Class<? extends Throwable> tipoEsperado, Runnable acao, String mensagem) {
        try {
            acao.run();
        } catch (Throwable erro) {
            if (tipoEsperado.isInstance(erro)) {
                return;
            }
            throw new AssertionError(mensagem + " | Exceção inesperada: " + erro.getClass().getName(), erro);
        }
        throw new AssertionError(mensagem + " | Nenhuma exceção foi lançada.");
    }
}
