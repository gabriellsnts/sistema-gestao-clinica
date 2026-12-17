package model;

import enums.TipoOperacao;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Registro imutável de uma operação administrativa guardado na pilha de histórico.
 * Regra: finalização de atendimento nunca pode ser marcada como reversível.
 */
public final class OperacaoHistorico {

    private static final DateTimeFormatter FORMATADOR_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String codigo;
    private final TipoOperacao tipo;
    private final LocalDateTime dataHora;
    private final String descricao;
    private final String codigoEntidade;
    private final boolean reversivel;
    private final String motivo;
    private final Object estadoAnterior;

    /**
     * Cria um registro de operação para a pilha de histórico e desfazer.
     *
     * @param codigo         código único da operação
     * @param tipo           tipo da operação executada
     * @param dataHora       data e hora simulada da operação
     * @param descricao      resumo legível da ação feita
     * @param codigoEntidade código do registro afetado
     * @param reversivel     true se a ação puder ser desfeita depois
     * @param motivo         motivo opcional (pode ser nulo)
     * @param estadoAnterior cópia do estado anterior para desfazer, ou null se não houver
     * @throws IllegalArgumentException se faltar campo obrigatório ou tentar reverter finalização de atendimento
     */
    public OperacaoHistorico(
            String codigo,
            TipoOperacao tipo,
            LocalDateTime dataHora,
            String descricao,
            String codigoEntidade,
            boolean reversivel,
            String motivo,
            Object estadoAnterior) {
        this.codigo = ValidacoesModelo.exigirTexto(codigo, "O código da operação é obrigatório.");
        this.tipo = ValidacoesModelo.exigirNaoNulo(tipo, "O tipo da operação é obrigatório.");
        this.dataHora = ValidacoesModelo.exigirNaoNulo(dataHora, "A data e hora da operação são obrigatórias.");
        this.descricao = ValidacoesModelo.exigirTexto(descricao, "A descrição da operação é obrigatória.");
        this.codigoEntidade = ValidacoesModelo.exigirTexto(
                codigoEntidade, "O código da entidade afetada é obrigatório.");
        if (tipo == TipoOperacao.FINALIZACAO_ATENDIMENTO && reversivel) {
            throw new IllegalArgumentException(
                    "Um atendimento finalizado não pode ser marcado como operação reversível.");
        }
        this.reversivel = reversivel;
        this.motivo = ValidacoesModelo.normalizarOpcional(motivo);
        this.estadoAnterior = estadoAnterior;
    }

    /**
     * Retorna o código único da operação.
     *
     * @return código da operação
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Retorna a categoria da operação registrada.
     *
     * @return tipo da operação
     */
    public TipoOperacao getTipo() {
        return tipo;
    }

    /**
     * Retorna a data e hora em que a operação ocorreu.
     *
     * @return data e hora da operação
     */
    public LocalDateTime getDataHora() {
        return dataHora;
    }

    /**
     * Retorna o resumo do que foi feito na operação.
     *
     * @return descrição legível da operação
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Retorna o código da entidade alterada pela operação.
     *
     * @return código da entidade afetada
     */
    public String getCodigoEntidade() {
        return codigoEntidade;
    }

    /**
     * Indica se a operação pode ser desfeita.
     *
     * @return true se for reversível; false se for irreversível
     */
    public boolean isReversivel() {
        return reversivel;
    }

    /**
     * Retorna o motivo informado na operação, ou null se não houver.
     *
     * @return motivo opcional ou null
     */
    public String getMotivo() {
        return motivo;
    }

    /**
     * Retorna a cópia do estado anterior usada ao desfazer, ou null quando não aplicável.
     *
     * @return estado anterior guardado ou null
     */
    public Object getEstadoAnterior() {
        return estadoAnterior;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OperacaoHistorico)) {
            return false;
        }
        OperacaoHistorico outra = (OperacaoHistorico) o;
        return Objects.equals(codigo, outra.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        String tagUndo = reversivel ? "Reversível" : "Irreversível";
        return codigo + " | " + dataHora.format(FORMATADOR_DATA_HORA)
                + " | " + tipo.getDescricao()
                + " | Entidade: " + codigoEntidade
                + " | " + descricao
                + " [" + tagUndo + "]";
    }
}
