package util;

import java.util.HashMap;
import java.util.Map;

/**
 * Gerador sequencial de códigos únicos por prefixo (ex.: PAC-001, AG-001, AT-001, OP-001).
 * Mantém contadores independentes em memória para evitar códigos duplicados entre módulos.
 */
public class GeradorCodigo {

    private final Map<String, Integer> contadores;

    /**
     * Cria um gerador de códigos com todos os contadores zerados.
     */
    public GeradorCodigo() {
        this.contadores = new HashMap<>();
    }

    /**
     * Gera o próximo código sequencial para o prefixo informado no formato PREFIXO-000.
     *
     * @param prefixo prefixo identificador da entidade (ex.: "PAC", "AG", "AT")
     * @return próximo código único formatado (ex.: "PAC-001")
     * @throws IllegalArgumentException se o prefixo for nulo ou em branco
     */
    public String gerarProximo(String prefixo) {
        String chave = normalizarPrefixo(prefixo);
        int proximo = contadores.getOrDefault(chave, 0) + 1;
        contadores.put(chave, proximo);
        return String.format("%s-%03d", chave, proximo);
    }

    /**
     * Consulta o último número já gerado para o prefixo informado.
     *
     * @param prefixo prefixo consultado
     * @return último número usado, ou 0 se ainda não houve geração para esse prefixo
     * @throws IllegalArgumentException se o prefixo for nulo ou em branco
     */
    public int consultarUltimoNumero(String prefixo) {
        String chave = normalizarPrefixo(prefixo);
        return contadores.getOrDefault(chave, 0);
    }

    /**
     * Atualiza o contador caso registros manuais ou dados iniciais já tenham usado números maiores,
     * evitando colisão nos próximos códigos gerados.
     *
     * @param prefixo      prefixo a sincronizar
     * @param ultimoNumero último número já existente para esse prefixo
     * @throws IllegalArgumentException se o prefixo for vazio ou o número for negativo
     */
    public void sincronizarContador(String prefixo, int ultimoNumero) {
        String chave = normalizarPrefixo(prefixo);
        if (ultimoNumero < 0) {
            throw new IllegalArgumentException("O número de sincronização do contador não pode ser negativo.");
        }
        int atual = contadores.getOrDefault(chave, 0);
        if (ultimoNumero > atual) {
            contadores.put(chave, ultimoNumero);
        }
    }

    private static String normalizarPrefixo(String prefixo) {
        if (prefixo == null || prefixo.trim().isEmpty()) {
            throw new IllegalArgumentException("O prefixo para geração de código é obrigatório.");
        }
        return prefixo.trim().toUpperCase();
    }
}
