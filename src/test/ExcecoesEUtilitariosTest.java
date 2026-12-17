package test;

import exception.EntidadeNaoEncontradaException;
import exception.RegraNegocioException;
import util.FormatadorDataHora;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Testes unitários das exceções de domínio e das classes utilitárias dos pacotes exception e util.
 */
public class ExcecoesEUtilitariosTest {

    /**
     * Executa os testes de exceções, formatação, relógio simulado e geração de códigos.
     *
     * @param args argumentos de linha de comando (não utilizados)
     */
    public static void main(String[] args) {
        testarExcecoesDeDominio();
        testarFormatadorDataHora();
        testarRelogioSimulado();
        testarGeradorCodigo();

        System.out.println("Todos os testes de exceções e utilitários passaram com sucesso!");
    }

    private static void testarExcecoesDeDominio() {
        RegraNegocioException regra = new RegraNegocioException("Conflito de horário.");
        verificarIgual("Conflito de horário.", regra.getMessage(), "Mensagem de RegraNegocioException incorreta");

        IllegalStateException causa = new IllegalStateException("Estado inválido");
        RegraNegocioException comCausa = new RegraNegocioException("Falha na operação.", causa);
        verificarIgual(causa, comCausa.getCause(), "Causa original não preservada");

        EntidadeNaoEncontradaException naoEncontrado = new EntidadeNaoEncontradaException("Paciente", "PAC-009");
        verificarVerdadeiro(naoEncontrado instanceof RegraNegocioException,
                "EntidadeNaoEncontradaException deve herdar de RegraNegocioException");
        verificarIgual("Paciente não encontrado(a) para o código: PAC-009.", naoEncontrado.getMessage(),
                "Mensagem padronizada incorreta");

        EntidadeNaoEncontradaException fallback = new EntidadeNaoEncontradaException(" ", null);
        verificarIgual("Registro não encontrado(a) para o código: <vazio>.", fallback.getMessage(),
                "Fallback de mensagem vazia incorreto");
    }

    private static void testarFormatadorDataHora() {
        LocalDate data = LocalDate.of(2026, 12, 16);
        LocalDateTime dataHora = LocalDateTime.of(2026, 12, 16, 14, 30);

        verificarIgual("16/12/2026", FormatadorDataHora.formatarData(data), "Formatação de data incorreta");
        verificarIgual("16/12/2026 14:30", FormatadorDataHora.formatarDataHora(dataHora),
                "Formatação de data/hora incorreta");
        verificarIgual("-", FormatadorDataHora.formatarData(null), "Data nula deve formatar como '-'");
        verificarIgual("-", FormatadorDataHora.formatarDataHora(null), "Data/hora nula deve formatar como '-'");

        verificarIgual(data, FormatadorDataHora.lerData(" 16/12/2026 "), "Leitura de data válida falhou");
        verificarIgual(dataHora, FormatadorDataHora.lerDataHora(" 16/12/2026 14:30 "),
                "Leitura de data/hora válida falhou");

        // Validação estrita: datas impossíveis devem ser recusadas
        verificarExcecao(IllegalArgumentException.class, () -> FormatadorDataHora.lerData("31/02/2026"),
                "Data inexistente 31/02/2026 deve ser recusada");
        verificarExcecao(IllegalArgumentException.class, () -> FormatadorDataHora.lerData("10/13/2026"),
                "Mês 13 deve ser recusado");
        verificarExcecao(IllegalArgumentException.class, () -> FormatadorDataHora.lerData(" "),
                "Data em branco deve ser recusada");
        verificarExcecao(IllegalArgumentException.class, () -> FormatadorDataHora.lerDataHora("16/12/2026 25:00"),
                "Hora 25:00 deve ser recusada");
        verificarExcecao(IllegalArgumentException.class, () -> FormatadorDataHora.lerDataHora(null),
                "Data/hora nula deve ser recusada");
    }

    private static void testarRelogioSimulado() {
        RelogioSimulado padrao = new RelogioSimulado();
        verificarVerdadeiro(padrao.agora() != null, "Relógio padrão não pode iniciar nulo");

        LocalDateTime inicio = LocalDateTime.of(2026, 12, 16, 8, 0);
        RelogioSimulado relogio = new RelogioSimulado(inicio);
        verificarIgual(inicio, relogio.agora(), "Data/hora inicial incorreta");
        verificarIgual(LocalDate.of(2026, 12, 16), relogio.hoje(), "Data inicial incorreta");
        verificarIgual("16/12/2026 08:00", relogio.formatarAgora(), "Formatação inicial incorreta");

        relogio.avancarMinutos(15);
        verificarIgual(LocalDateTime.of(2026, 12, 16, 8, 15), relogio.agora(), "Avanço de minutos incorreto");

        relogio.avancarHoras(2);
        verificarIgual(LocalDateTime.of(2026, 12, 16, 10, 15), relogio.agora(), "Avanço de horas incorreto");

        relogio.avancarDias(3);
        verificarIgual(LocalDateTime.of(2026, 12, 19, 10, 15), relogio.agora(), "Avanço de dias incorreto");

        LocalDateTime ajustada = LocalDateTime.of(2026, 12, 25, 9, 30);
        relogio.definirDataHora(ajustada);
        verificarIgual(ajustada, relogio.agora(), "Ajuste manual de data/hora incorreto");

        verificarExcecao(IllegalArgumentException.class, () -> new RelogioSimulado(null),
                "Construtor com data nula deve falhar");
        verificarExcecao(IllegalArgumentException.class, () -> relogio.avancarMinutos(-1),
                "Avançar minutos negativos deve falhar");
        verificarExcecao(IllegalArgumentException.class, () -> relogio.avancarHoras(-1),
                "Avançar horas negativas deve falhar");
        verificarExcecao(IllegalArgumentException.class, () -> relogio.avancarDias(-1),
                "Avançar dias negativos deve falhar");
        verificarExcecao(IllegalArgumentException.class, () -> relogio.definirDataHora(null),
                "Definir data nula deve falhar");
    }

    private static void testarGeradorCodigo() {
        GeradorCodigo gerador = new GeradorCodigo();
        verificarIgual(0, gerador.consultarUltimoNumero("PAC"), "Contador inicial deve ser 0");

        verificarIgual("PAC-001", gerador.gerarProximo(" pac "), "Primeiro código PAC incorreto");
        verificarIgual("PAC-002", gerador.gerarProximo("PAC"), "Segundo código PAC incorreto");
        verificarIgual("AG-001", gerador.gerarProximo("ag"), "Prefixo AG deve ter contador próprio");
        verificarIgual(2, gerador.consultarUltimoNumero("PAC"), "Último número PAC deve ser 2");

        gerador.sincronizarContador("PAC", 10);
        verificarIgual("PAC-011", gerador.gerarProximo("PAC"), "Após sincronizar com 10, próximo deve ser PAC-011");

        // Sincronizar com número menor não deve regredir o contador atual
        gerador.sincronizarContador("PAC", 5);
        verificarIgual(11, gerador.consultarUltimoNumero("PAC"), "Contador não deve regredir");

        verificarExcecao(IllegalArgumentException.class, () -> gerador.gerarProximo(" "),
                "Prefixo em branco deve falhar");
        verificarExcecao(IllegalArgumentException.class, () -> gerador.sincronizarContador("PAC", -1),
                "Sincronização negativa deve falhar");
    }

    private static void verificarIgual(Object esperado, Object obtido, String mensagem) {
        if (!Objects.equals(esperado, obtido)) {
            throw new AssertionError(mensagem + " | Esperado: <" + esperado + "> | Obtido: <" + obtido + ">");
        }
    }

    private static void verificarVerdadeiro(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }

    private static void verificarExcecao(Class<? extends Throwable> tipoEsperado, Runnable acao, String mensagem) {
        try {
            acao.run();
        } catch (Throwable erro) {
            if (tipoEsperado.isInstance(erro)) {
                return;
            }
            throw new AssertionError(mensagem + " | Exceção esperada: " + tipoEsperado.getSimpleName()
                    + " | Obtida: " + erro.getClass().getSimpleName(), erro);
        }
        throw new AssertionError(mensagem + " | Nenhuma exceção foi lançada.");
    }
}
