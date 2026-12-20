package test;


import enums.TipoOperacao;
import model.OperacaoHistorico;
import service.HistoricoService;
import structures.Pilha;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDateTime;

public class HistoricoServiceTeste {

    public static void main(String[] args) {

        testarRegistro();
        testarConsultaDaUltimaOperacao();
        testarOrdemDaPilha();
        testarRetiradaDaUltimaOperacao();

        System.out.println("\nTodos os testes do HistoricoService foram concluídos!");
    }

    private static HistoricoService criarServico() {

        return new HistoricoService(
                new Pilha<OperacaoHistorico>(),
                new GeradorCodigo(),
                new RelogioSimulado(LocalDateTime.of(2026, 12, 19, 10, 0))
        );
    }

    private static void testarRegistro() {

        HistoricoService service = criarServico();

        OperacaoHistorico operacao = service.registrar(
                TipoOperacao.AGENDAMENTO_CONSULTA,
                "Agendamento de consulta",
                "AG-001",
                true,
                null,
                "Estado anterior"
        );

        verificar(operacao != null, "A operação foi registrada.");
        verificar(service.quantidadeOperacoes() == 1,
                "A pilha possui uma operação.");
        verificar(
                !service.estaVazio(),
                "A pilha deveria conter uma operação."
        );

        System.out.println("OK - Registro de operação");
    }

    private static void testarConsultaDaUltimaOperacao() {

        HistoricoService service = criarServico();

        OperacaoHistorico operacao = service.registrar(
                TipoOperacao.AGENDAMENTO_CONSULTA,
                "Agendamento de consulta",
                "AG-002",
                true,
                null,
                "Estado anterior"
        );

        OperacaoHistorico ultima = service.consultarUltimaOperacao();

        verificar(ultima.equals(operacao),
                "A última operação foi consultada corretamente.");

        System.out.println("OK - Consulta da última operação");
    }

    private static void testarOrdemDaPilha() {

        HistoricoService service = criarServico();

        OperacaoHistorico primeira = service.registrar(
                TipoOperacao.AGENDAMENTO_CONSULTA,
                "Primeiro agendamento",
                "AG-003",
                true,
                null,
                "Estado anterior"
        );

        OperacaoHistorico segunda = service.registrar(
                TipoOperacao.REMARCACAO_CONSULTA,
                "Reagendamento",
                "AG-003",
                true,
                "Alteração de horário",
                "Data anterior"
        );

        verificar(
                service.consultarUltimaOperacao().equals(segunda),
                "A operação mais recente está no topo."
        );

        verificar(
                service.listarHistorico().get(1).equals(primeira),
                "A operação mais antiga está abaixo da recente."
        );

        System.out.println("OK - Ordem LIFO da pilha");
    }

    private static void testarRetiradaDaUltimaOperacao() {

        HistoricoService service = criarServico();

        service.registrar(
                TipoOperacao.AGENDAMENTO_CONSULTA,
                "Agendamento",
                "AG-004",
                true,
                null,
                "Estado anterior"
        );

        service.retirarUltimaOperacao();

        verificar(service.estaVazio(),
                "A pilha ficou vazia após retirar a operação.");

        // Confirma que a pilha ficou vazia após retirar a operação.
        verificar(
                service.estaVazio(),
                "A pilha deveria estar vazia após retirar a operação."
        );

// Confirma que o registro continua no histórico permanente.
        verificar(
                service.quantidadeOperacoes() == 1,
                "O registro deveria permanecer no histórico permanente."
        );

        System.out.println("OK - Retirada da última operação");
    }

    private static void verificar(boolean condicao, String mensagem) {

        if (!condicao) {
            throw new AssertionError("FALHOU: " + mensagem);
        }
    }
}

