package model;

/**
 * Métodos internos do pacote model para validar campos obrigatórios e textos opcionais.
 */
final class ValidacoesModelo {

    private ValidacoesModelo() {
    }

    static String exigirTexto(String valor, String mensagem) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor.trim();
    }

    static String normalizarOpcional(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        return valor.trim();
    }

    static <T> T exigirNaoNulo(T valor, String mensagem) {
        if (valor == null) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor;
    }
}
