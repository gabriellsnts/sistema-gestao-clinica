package util;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Relógio simulado compartilhado pelos módulos da clínica para manter datas e horários
 * consistentes em agendamentos, chegadas, atendimentos, cancelamentos e testes.
 */
public class RelogioSimulado {

    private LocalDateTime dataHoraAtual;

    /**
     * Cria o relógio simulado iniciando na data e hora atuais (sem segundos).
     */
    public RelogioSimulado() {
        this.dataHoraAtual = LocalDateTime.now().withSecond(0).withNano(0);
    }

    /**
     * Cria o relógio simulado a partir de uma data e hora inicial específica.
     *
     * @param dataHoraInicial data e hora inicial da simulação
     * @throws IllegalArgumentException se a data e hora inicial forem nulas
     */
    public RelogioSimulado(LocalDateTime dataHoraInicial) {
        if (dataHoraInicial == null) {
            throw new IllegalArgumentException("A data e hora inicial do relógio são obrigatórias.");
        }
        this.dataHoraAtual = dataHoraInicial;
    }

    /**
     * Retorna a data e hora atuais da simulação.
     *
     * @return data e hora simuladas atuais
     */
    public LocalDateTime agora() {
        return dataHoraAtual;
    }

    /**
     * Retorna apenas a data atual da simulação.
     *
     * @return data simulada atual
     */
    public LocalDate hoje() {
        return dataHoraAtual.toLocalDate();
    }

    /**
     * Avança o relógio na quantidade de minutos informada.
     *
     * @param minutos quantidade de minutos a avançar (não negativa)
     * @return nova data e hora simuladas
     * @throws IllegalArgumentException se a quantidade de minutos for negativa
     */
    public LocalDateTime avancarMinutos(long minutos) {
        if (minutos < 0) {
            throw new IllegalArgumentException("Não é permitido avançar minutos negativos.");
        }
        this.dataHoraAtual = this.dataHoraAtual.plusMinutes(minutos);
        return this.dataHoraAtual;
    }

    /**
     * Avança o relógio na quantidade de horas informada.
     *
     * @param horas quantidade de horas a avançar (não negativa)
     * @return nova data e hora simuladas
     * @throws IllegalArgumentException se a quantidade de horas for negativa
     */
    public LocalDateTime avancarHoras(long horas) {
        if (horas < 0) {
            throw new IllegalArgumentException("Não é permitido avançar horas negativas.");
        }
        this.dataHoraAtual = this.dataHoraAtual.plusHours(horas);
        return this.dataHoraAtual;
    }

    /**
     * Avança o relógio na quantidade de dias informada.
     *
     * @param dias quantidade de dias a avançar (não negativa)
     * @return nova data e hora simuladas
     * @throws IllegalArgumentException se a quantidade de dias for negativa
     */
    public LocalDateTime avancarDias(long dias) {
        if (dias < 0) {
            throw new IllegalArgumentException("Não é permitido avançar dias negativos.");
        }
        this.dataHoraAtual = this.dataHoraAtual.plusDays(dias);
        return this.dataHoraAtual;
    }

    /**
     * Ajusta manualmente a data e hora atuais da simulação.
     *
     * @param novaDataHora nova data e hora simuladas
     * @throws IllegalArgumentException se a nova data e hora forem nulas
     */
    public void definirDataHora(LocalDateTime novaDataHora) {
        if (novaDataHora == null) {
            throw new IllegalArgumentException("A nova data e hora do relógio não podem ser nulas.");
        }
        this.dataHoraAtual = novaDataHora;
    }

    /**
     * Retorna a data e hora simuladas atuais formatadas no padrão brasileiro.
     *
     * @return texto no formato dd/MM/aaaa HH:mm
     */
    public String formatarAgora() {
        return FormatadorDataHora.formatarDataHora(dataHoraAtual);
    }
}
