
package test;

import enums.StatusAgendamento;
import enums.TipoOperacao;
import model.Agendamento;
import model.Especialidade;
import model.OperacaoHistorico;
import model.Paciente;
import model.Profissional;
import service.AgendamentoService;
import service.HistoricoService;
import structures.ListaDuplamenteEncadeada;
import structures.Pilha;
import util.GeradorCodigo;
import util.RelogioSimulado;
import exception.RegraNegocioException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Testa o desfazer de agendamentos, reagendamentos e cancelamentos,
 * conforme o requisito RF24 do projeto.
 */
public class HistoricoDesfazerTeste {

    public static void main(String[] args) {

        testarDesfazerReagendamento();
        testarDesfazerCancelamento();
        testarRegistroPermaneceAposDesfazer();
        testarImpedirDesfazerNovamente();
        testarOrdemHistorico();
        testarDesfazerSemConfirmacao();
        testarImpedirDesfazerOperacaoNaoReversivel();
        testarImpedirDesfazerCancelamentoComConflito();
        testarImpedirDesfazerRemarcacaoComConflito();

        System.out.println("\nTodos os testes de desfazer foram aprovados!");
    }

    /**
     * Cria um serviço de agendamento conectado ao histórico.
     *
     * @return serviço configurado para os testes
     */
    private static AgendamentoService criarServico() {

        // Cria as estruturas compartilhadas pelos serviços.
        ListaDuplamenteEncadeada<Agendamento> agendamentos =
                new ListaDuplamenteEncadeada<>();

        GeradorCodigo geradorCodigo = new GeradorCodigo();

        RelogioSimulado relogio = new RelogioSimulado(
                LocalDateTime.of(2026, 12, 19, 10, 0)
        );

        // Cria a pilha responsável pelo histórico.
        Pilha<OperacaoHistorico> pilha = new Pilha<>();

        HistoricoService historico = new HistoricoService(
                pilha,
                geradorCodigo,
                relogio
        );

        // Conecta o histórico ao serviço de agendamento.
        return new AgendamentoService(
                agendamentos,
                geradorCodigo,
                relogio,
                historico
        );
    }

    /**
     * Testa o desfazer de um reagendamento.
     *
     * Verifica se a data e o horário originais são restaurados.
     */
    private static void testarDesfazerReagendamento() {

        AgendamentoService service = criarServico();

        // Cria os dados necessários para realizar o agendamento.
        Especialidade especialidade =
                new Especialidade("ESP-01", "Cardiologia", null);

        Paciente paciente = new Paciente(
                "PAC-001",
                "Maria Souza",
                LocalDate.of(1998, 5, 14),
                "(79) 99999-0001",
                null
        );

        Profissional profissional =
                new Profissional("PROF-01", "Dr. Carlos", especialidade);

        // Define a data e o horário originais.
        LocalDateTime dataOriginal =
                LocalDateTime.of(2026, 12, 25, 9, 0);

        // Define a nova data e horário.
        LocalDateTime novaData =
                LocalDateTime.of(2026, 12, 26, 10, 0);

        // Realiza o agendamento inicial.
        Agendamento agendamento = service.agendar(
                paciente,
                profissional,
                especialidade,
                dataOriginal
        );

        // Realiza o primeiro reagendamento.
        service.reagendar(
                agendamento.getCodigo(),
                novaData,
                "Alteração de horário"
        );

        // Confirma que a primeira remarcação foi realizada.
        verificar(
                agendamento.getDataHora().equals(novaData),
                "O primeiro reagendamento não foi realizado."
        );

        // Guarda a data da segunda remarcação.
        LocalDateTime segundaData =
                LocalDateTime.of(2026, 12, 28, 11, 0);

        // Realiza uma segunda remarcação.
        service.reagendar(
                agendamento.getCodigo(),
                segundaData,
                "Segunda alteração de horário"
        );

        // Confirma que a segunda data foi aplicada.
        verificar(
                agendamento.getDataHora().equals(segundaData),
                "O segundo reagendamento não foi realizado."
        );

        // Desfaz a última operação (o segundo reagendamento).
        service.desfazerUltimaOperacao(true);

        // Verifica se voltou para a data do primeiro reagendamento.
        verificar(
                agendamento.getDataHora().equals(novaData),
                "A data do primeiro reagendamento deveria ter sido restaurada."
        );

        // Verifica se o motivo da primeira alteração também foi restaurado.
        verificar(
                "Alteração de horário".equals(
                        agendamento.getMotivoUltimaAlteracao()
                ),
                "O motivo da primeira alteração deveria ter sido restaurado."
        );

        verificar(
                agendamento.getStatus() == StatusAgendamento.AGENDADO,
                "O status do agendamento foi alterado indevidamente."
        );

        System.out.println("OK - Desfazer reagendamento");
    }

    /**
     * Testa o desfazer de um cancelamento.
     *
     * Verifica se o agendamento volta ao estado AGENDADO.
     */
    private static void testarDesfazerCancelamento() {

        AgendamentoService service = criarServico();

        // Cria os dados necessários para realizar o agendamento.
        Especialidade especialidade =
                new Especialidade("ESP-02", "Fisioterapia", null);

        Paciente paciente = new Paciente(
                "PAC-002",
                "João Silva",
                LocalDate.of(1995, 8, 20),
                "(79) 99999-0002",
                null
        );

        Profissional profissional =
                new Profissional("PROF-02", "Dra. Ana", especialidade);

        LocalDateTime dataConsulta =
                LocalDateTime.of(2026, 12, 27, 14, 0);

        // Realiza o agendamento inicial.
        Agendamento agendamento = service.agendar(
                paciente,
                profissional,
                especialidade,
                dataConsulta
        );

        // Cancela a consulta registrando o motivo.
        service.cancelar(
                agendamento.getCodigo(),
                "Paciente solicitou cancelamento"
        );

        // Confirma que o cancelamento foi realizado.
        verificar(
                agendamento.getStatus() == StatusAgendamento.CANCELADO,
                "O cancelamento não foi realizado."
        );

        // Desfaz a última operação registrada.
        service.desfazerUltimaOperacao(true);

        // Verifica se o agendamento foi reaberto.
        verificar(
                agendamento.getStatus() == StatusAgendamento.AGENDADO,
                "O cancelamento não foi desfeito."
        );

        verificar(
                agendamento.getMotivoCancelamento() == null,
                "O motivo do cancelamento não foi limpo."
        );

        System.out.println("OK - Desfazer cancelamento");
    }

    /**
     * Testa se o registro permanece no histórico após desfazer um agendamento.
     *
     * Verifica se a operação continua registrada e identificada como desfeita.
     */
    private static void testarRegistroPermaneceAposDesfazer() {

        // Cria o serviço conectado ao histórico.
        AgendamentoService service = criarServico();

        // Cria os dados necessários para o agendamento.
        Especialidade especialidade =
                new Especialidade("ESP-03", "Ortopedia", null);

        Paciente paciente = new Paciente(
                "PAC-003",
                "Pedro Santos",
                LocalDate.of(1997, 3, 10),
                "(79) 99999-0003",
                null
        );

        Profissional profissional =
                new Profissional("PROF-03", "Dr. Paulo", especialidade);

        LocalDateTime dataConsulta =
                LocalDateTime.of(2026, 12, 29, 9, 0);

        // Realiza um novo agendamento.
        Agendamento agendamento = service.agendar(
                paciente,
                profissional,
                especialidade,
                dataConsulta
        );

        // Confirma que o registro foi armazenado.
        verificar(
                service.quantidadeOperacoesHistorico() == 1,
                "O agendamento deveria gerar um registro no histórico."
        );

        // Guarda o código da operação antes de desfazê-la.
        String codigoOperacao = service.listarHistorico()
                .get(0).getCodigo();

        // Desfaz o agendamento.
        service.desfazerUltimaOperacao(true);

        // Confirma que o agendamento foi desfeito.
        verificar(
                agendamento.getStatus() == StatusAgendamento.DESFEITO,
                "O agendamento deveria estar com status DESFEITO."
        );

        // Confirma que o registro continua no histórico permanente.
        verificar(
                service.quantidadeOperacoesHistorico() == 1,
                "O registro foi removido do histórico após o desfazer."
        );

        // Confirma que a lista permanente ainda contém uma operação.
        verificar(
                service.listarHistorico().size() == 1,
                "O histórico deveria continuar contendo um registro."
        );

        // Confirma que a operação foi identificada como desfeita.
        verificar(
                service.operacaoFoiDesfeita(codigoOperacao),
                "O histórico não identificou a operação como desfeita."
        );

        System.out.println("OK - Registro permanece após desfazer");
    }

    /**
     * Testa se o sistema impede desfazer uma operação novamente
     * quando não existem mais operações disponíveis na pilha.
     */
    private static void testarImpedirDesfazerNovamente() {

        // Cria o serviço conectado ao histórico.
        AgendamentoService service = criarServico();

        // Cria os dados necessários para o agendamento.
        Especialidade especialidade =
                new Especialidade("ESP-04", "Neurologia", null);

        Paciente paciente = new Paciente(
                "PAC-004",
                "Carlos Souza",
                LocalDate.of(1996, 4, 15),
                "(79) 99999-0004",
                null
        );

        Profissional profissional =
                new Profissional("PROF-04", "Dra. Paula", especialidade);

        LocalDateTime dataConsulta =
                LocalDateTime.of(2026, 12, 30, 10, 0);

        // Realiza um único agendamento.
        Agendamento agendamento = service.agendar(
                paciente,
                profissional,
                especialidade,
                dataConsulta
        );

        // Desfaz a operação pela primeira vez.
        service.desfazerUltimaOperacao(true);

        // Confirma que o agendamento foi desfeito.
        verificar(
                agendamento.getStatus() == StatusAgendamento.DESFEITO,
                "O agendamento deveria estar desfeito."
        );

        // Confirma que a operação foi marcada como desfeita.
        String codigoOperacao = service.listarHistorico()
                .get(0).getCodigo();

        verificar(
                service.operacaoFoiDesfeita(codigoOperacao),
                "A operação deveria estar identificada como desfeita."
        );

        // Tenta desfazer novamente, mesmo com a pilha vazia.
        boolean excecaoLancada = false;

        try {
            service.desfazerUltimaOperacao(true);
        } catch (RegraNegocioException erro) {
            excecaoLancada = true;
        }

        // Confirma que o sistema bloqueou a segunda tentativa.
        verificar(
                excecaoLancada,
                "O sistema permitiu desfazer uma operação sem operações disponíveis."
        );

        System.out.println("OK - Impedir desfazer novamente");
    }

    /**
     * Testa se o histórico apresenta primeiro a operação mais recente.
     */
    private static void testarOrdemHistorico() {

        // Cria o serviço conectado ao histórico.
        AgendamentoService service = criarServico();

        // Cria os dados do primeiro agendamento.
        Especialidade especialidade1 =
                new Especialidade("ESP-05", "Cardiologia", null);

        Paciente paciente1 = new Paciente(
                "PAC-005",
                "Ana Souza",
                LocalDate.of(1998, 2, 10),
                "(79) 99999-0005",
                null
        );

        Profissional profissional1 =
                new Profissional("PROF-05", "Dr. Carlos", especialidade1);

        // Cria os dados do segundo agendamento.
        Especialidade especialidade2 =
                new Especialidade("ESP-06", "Ortopedia", null);

        Paciente paciente2 = new Paciente(
                "PAC-006",
                "João Santos",
                LocalDate.of(1995, 7, 20),
                "(79) 99999-0006",
                null
        );

        Profissional profissional2 =
                new Profissional("PROF-06", "Dra. Paula", especialidade2);

        // Realiza o primeiro agendamento.
        Agendamento primeiro = service.agendar(
                paciente1,
                profissional1,
                especialidade1,
                LocalDateTime.of(2026, 12, 30, 9, 0)
        );

        // Realiza o segundo agendamento.
        Agendamento segundo = service.agendar(
                paciente2,
                profissional2,
                especialidade2,
                LocalDateTime.of(2026, 12, 30, 10, 0)
        );

        // Consulta o histórico permanente.
        List<OperacaoHistorico> historico = service.listarHistorico();

        // Confirma que os dois registros foram armazenados.
        verificar(
                historico.size() == 2,
                "O histórico deveria conter dois registros."
        );

        // Confirma que o registro mais recente aparece primeiro.
        verificar(
                historico.get(0).getCodigoEntidade().equals(segundo.getCodigo()),
                "A operação mais recente deveria aparecer primeiro."
        );

        // Confirma que o registro mais antigo aparece depois.
        verificar(
                historico.get(1).getCodigoEntidade().equals(primeiro.getCodigo()),
                "A operação mais antiga deveria aparecer depois."
        );

        System.out.println("OK - Ordem do histórico");
    }

    /**
     * Testa se o sistema exige confirmação antes de desfazer uma operação.
     *
     * Verifica se o agendamento permanece inalterado quando a confirmação
     * não é concedida.
     */
    private static void testarDesfazerSemConfirmacao() {

        // Cria o serviço conectado ao histórico.
        AgendamentoService service = criarServico();

        // Cria os dados necessários para o agendamento.
        Especialidade especialidade =
                new Especialidade("ESP-07", "Fisioterapia", null);

        Paciente paciente = new Paciente(
                "PAC-007",
                "Marcos Souza",
                LocalDate.of(1997, 5, 10),
                "(79) 99999-0007",
                null
        );

        Profissional profissional =
                new Profissional("PROF-07", "Dr. André", especialidade);

        LocalDateTime dataConsulta =
                LocalDateTime.of(2026, 12, 30, 14, 0);

        // Realiza o agendamento.
        Agendamento agendamento = service.agendar(
                paciente,
                profissional,
                especialidade,
                dataConsulta
        );

        // Tenta desfazer sem conceder confirmação.
        boolean resultado = service.desfazerUltimaOperacao(false);

        // Confirma que a operação não foi desfeita.
        verificar(
                !resultado,
                "O sistema deveria retornar falso sem confirmação."
        );

        // Confirma que o agendamento continua ativo.
        verificar(
                agendamento.getStatus() == StatusAgendamento.AGENDADO,
                "O agendamento foi alterado sem confirmação."
        );

        // Confirma que a operação continua disponível na pilha.
        verificar(
                service.consultarUltimaOperacao() != null,
                "A operação deveria continuar na pilha."
        );

        System.out.println("OK - Desfazer sem confirmação");
    }

    /**
     * Testa se o sistema impede o desfazer de operações não reversíveis.
     *
     * Verifica se a operação permanece registrada na pilha após a tentativa.
     */
    private static void testarImpedirDesfazerOperacaoNaoReversivel() {

        // Cria as estruturas compartilhadas pelos serviços.
        ListaDuplamenteEncadeada<Agendamento> agendamentos =
                new ListaDuplamenteEncadeada<>();

        GeradorCodigo geradorCodigo = new GeradorCodigo();

        RelogioSimulado relogio = new RelogioSimulado(
                LocalDateTime.of(2026, 12, 19, 10, 0)
        );

        // Cria a pilha e o serviço de histórico.
        Pilha<OperacaoHistorico> pilha = new Pilha<>();

        HistoricoService historico = new HistoricoService(
                pilha,
                geradorCodigo,
                relogio
        );

        // Conecta o histórico ao serviço de agendamento.
        AgendamentoService service = new AgendamentoService(
                agendamentos,
                geradorCodigo,
                relogio,
                historico
        );

        // Cria os dados necessários para o agendamento.
        Especialidade especialidade =
                new Especialidade("ESP-08", "Ortopedia", null);

        Paciente paciente = new Paciente(
                "PAC-008",
                "Lucas Santos",
                LocalDate.of(1996, 8, 15),
                "(79) 99999-0008",
                null
        );

        Profissional profissional =
                new Profissional("PROF-08", "Dra. Paula", especialidade);

        // Realiza um agendamento inicial.
        Agendamento agendamento = service.agendar(
                paciente,
                profissional,
                especialidade,
                LocalDateTime.of(2026, 12, 31, 9, 0)
        );

        // Registra uma operação não reversível no topo da pilha.
        historico.registrar(
                TipoOperacao.FINALIZACAO_ATENDIMENTO,
                "Finalização de atendimento",
                agendamento.getCodigo(),
                false,
                null,
                null
        );

        // Tenta desfazer a operação não reversível.
        boolean excecaoLancada = false;

        try {
            service.desfazerUltimaOperacao(true);
        } catch (RegraNegocioException erro) {
            excecaoLancada = true;
        }

        // Confirma que o sistema bloqueou a tentativa.
        verificar(
                excecaoLancada,
                "O sistema permitiu desfazer uma operação não reversível."
        );

        // Confirma que a operação continua registrada na pilha.
        verificar(
                !historico.estaVazio(),
                "A operação não reversível foi retirada da pilha."
        );

        // Confirma que o agendamento original não foi alterado.
        verificar(
                agendamento.getStatus() == StatusAgendamento.AGENDADO,
                "O agendamento foi alterado indevidamente."
        );

        System.out.println("OK - Impedir desfazer operação não reversível");
    }

    private static void testarImpedirDesfazerCancelamentoComConflito() {
        ListaDuplamenteEncadeada<Agendamento> lista = new ListaDuplamenteEncadeada<>();
        RelogioSimulado relogio = new RelogioSimulado(LocalDateTime.of(2026, 12, 19, 10, 0));
        GeradorCodigo gerador = new GeradorCodigo();
        HistoricoService historico = new HistoricoService(new Pilha<>(), gerador, relogio);
        AgendamentoService agService = new AgendamentoService(lista, gerador, relogio, historico);

        Especialidade cardio = new Especialidade("ESP-90", "Cardiologia", null);
        Profissional medico = new Profissional("PRO-90", "Dr. Carlos", cardio);
        Paciente p1 = new Paciente("PAC-90", "Alice", LocalDate.of(1990, 1, 10), "79999990090", null);
        Paciente p2 = new Paciente("PAC-91", "Bruno", LocalDate.of(1991, 2, 20), "79999990091", null);
        LocalDateTime horario = LocalDateTime.of(2027, 2, 10, 9, 0);

        Agendamento ag1 = agService.agendar(p1, medico, cardio, horario);
        agService.cancelar(ag1.getCodigo(), "Imprevisto");

        // Ocupa o horário liberado sem empurrar nova operação no topo da pilha de histórico.
        lista.inserirNoFim(new Agendamento("AG-CONFLITO", p2, medico, cardio, horario));

        boolean bloqueou = false;
        try {
            agService.desfazerUltimaOperacao(true);
        } catch (RegraNegocioException erro) {
            bloqueou = true;
        }
        verificar(bloqueou, "Não deve desfazer cancelamento se o horário já foi ocupado por outro agendamento.");
        verificar(ag1.getStatus() == StatusAgendamento.CANCELADO, "Agendamento original deve permanecer cancelado.");
        System.out.println("OK - Impedir desfazer cancelamento com conflito");
    }

    private static void testarImpedirDesfazerRemarcacaoComConflito() {
        ListaDuplamenteEncadeada<Agendamento> agendamentos = new ListaDuplamenteEncadeada<>();
        GeradorCodigo gerador = new GeradorCodigo();
        RelogioSimulado relogio = new RelogioSimulado(LocalDateTime.of(2026, 12, 19, 10, 0));
        HistoricoService historico = new HistoricoService(new Pilha<>(), gerador, relogio);
        AgendamentoService service = new AgendamentoService(agendamentos, gerador, relogio, historico);

        Especialidade neuro = new Especialidade("ESP-92", "Neurologia", null);
        Profissional medico = new Profissional("PRO-92", "Dra. Sofia", neuro);
        Paciente p1 = new Paciente("PAC-92", "Carla", LocalDate.of(1992, 3, 15), "79999990092", null);
        Paciente p2 = new Paciente("PAC-93", "Diego", LocalDate.of(1993, 4, 25), "79999990093", null);
        LocalDateTime horarioOriginal = LocalDateTime.of(2027, 2, 12, 10, 0);
        LocalDateTime horarioNovo = LocalDateTime.of(2027, 2, 12, 11, 0);

        Agendamento ag1 = service.agendar(p1, medico, neuro, horarioOriginal);
        service.reagendar(ag1.getCodigo(), horarioNovo, "Troca de horário");

        // Ocupa o horário original sem empurrar nova operação no topo do histórico.
        agendamentos.inserirNoFim(new Agendamento("AG-OCUPADO", p2, medico, neuro, horarioOriginal));

        boolean bloqueou = false;
        try {
            service.desfazerUltimaOperacao(true);
        } catch (RegraNegocioException erro) {
            bloqueou = true;
        }
        verificar(bloqueou, "Não deve desfazer remarcação se o horário original foi ocupado.");
        verificar(ag1.getDataHora().equals(horarioNovo), "Data remarcada deve permanecer inalterada após bloqueio.");
        System.out.println("OK - Impedir desfazer remarcação com conflito");
    }

    /**
     * Verifica se uma condição foi atendida durante o teste.
     *
     * @param condicao resultado da verificação
     * @param mensagem mensagem apresentada caso o teste falhe
     */
    private static void verificar(boolean condicao, String mensagem) {

        if (!condicao) {
            throw new AssertionError("FALHOU: " + mensagem);
        }
    }
}
