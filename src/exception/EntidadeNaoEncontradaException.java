package exception;

/**
 * Exceção lançada quando um registro obrigatório (paciente, profissional, agendamento, etc.)
 * não é localizado pelo código ou filtro informado.
 */
public class EntidadeNaoEncontradaException extends RegraNegocioException {

    private static final long serialVersionUID = 1L;

    /**
     * Cria a exceção com uma mensagem personalizada.
     *
     * @param mensagem descrição do registro não encontrado
     */
    public EntidadeNaoEncontradaException(String mensagem) {
        super(mensagem);
    }

    /**
     * Cria a exceção padronizada informando o tipo do registro e o código buscado.
     *
     * @param tipoEntidade nome da entidade (ex.: "Paciente", "Agendamento")
     * @param codigo       código utilizado na busca
     */
    public EntidadeNaoEncontradaException(String tipoEntidade, String codigo) {
        super(montarMensagem(tipoEntidade, codigo));
    }

    private static String montarMensagem(String tipoEntidade, String codigo) {
        String tipo = (tipoEntidade == null || tipoEntidade.trim().isEmpty())
                ? "Registro"
                : tipoEntidade.trim();
        String id = (codigo == null || codigo.trim().isEmpty())
                ? "<vazio>"
                : codigo.trim();
        return tipo + " não encontrado(a) para o código: " + id + ".";
    }
}
