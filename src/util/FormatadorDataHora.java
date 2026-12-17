package util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Utilitário para formatar e ler datas e horários no padrão brasileiro.
 * Usa validação estrita de calendário para recusar datas inexistentes, como 31/02/2026.
 */
public final class FormatadorDataHora {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter
            .ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter
            .ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    private FormatadorDataHora() {
    }

    /**
     * Formata uma data no padrão dd/MM/aaaa, retornando "-" quando for nula.
     *
     * @param data data a ser formatada (pode ser nula)
     * @return texto formatado ou "-"
     */
    public static String formatarData(LocalDate data) {
        return data == null ? "-" : data.format(FORMATO_DATA);
    }

    /**
     * Formata data e hora no padrão dd/MM/aaaa HH:mm, retornando "-" quando for nula.
     *
     * @param dataHora data e hora a serem formatadas (podem ser nulas)
     * @return texto formatado ou "-"
     */
    public static String formatarDataHora(LocalDateTime dataHora) {
        return dataHora == null ? "-" : dataHora.format(FORMATO_DATA_HORA);
    }

    /**
     * Converte um texto no formato dd/MM/aaaa em LocalDate com validação estrita.
     *
     * @param texto data digitada pelo usuário
     * @return data convertida
     * @throws IllegalArgumentException se o texto estiver vazio ou fora do formato válido
     */
    public static LocalDate lerData(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException("A data não pode ficar em branco. Use o formato dd/MM/aaaa.");
        }
        String valor = texto.trim();
        try {
            return LocalDate.parse(valor, FORMATO_DATA);
        } catch (DateTimeParseException erro) {
            throw new IllegalArgumentException("Data inválida: '" + valor + "'. Use o formato dd/MM/aaaa.", erro);
        }
    }

    /**
     * Converte um texto no formato dd/MM/aaaa HH:mm em LocalDateTime com validação estrita.
     *
     * @param texto data e hora digitadas pelo usuário
     * @return data e hora convertidas
     * @throws IllegalArgumentException se o texto estiver vazio ou fora do formato válido
     */
    public static LocalDateTime lerDataHora(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "A data e hora não podem ficar em branco. Use o formato dd/MM/aaaa HH:mm.");
        }
        String valor = texto.trim();
        try {
            return LocalDateTime.parse(valor, FORMATO_DATA_HORA);
        } catch (DateTimeParseException erro) {
            throw new IllegalArgumentException(
                    "Data e hora inválidas: '" + valor + "'. Use o formato dd/MM/aaaa HH:mm.", erro);
        }
    }
}
