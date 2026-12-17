package exception;

/**
 * Exceção lançada quando uma operação viola alguma regra de negócio da clínica.
 * Usada pelos serviços para impedir ações inválidas sem misturar mensagens com o console.
 */
public class RegraNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Cria a exceção com a mensagem explicando qual regra foi violada.
     *
     * @param mensagem motivo claro da recusa da operação
     */
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }

    /**
     * Cria a exceção preservando a causa original de erro.
     *
     * @param mensagem motivo claro da recusa da operação
     * @param causa    exceção original que provocou a falha
     */
    public RegraNegocioException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
