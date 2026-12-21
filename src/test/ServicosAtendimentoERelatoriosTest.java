package test;

import enums.Prioridade;
import enums.StatusAgendamento;
import enums.StatusAtendimento;
import enums.TipoOperacao;
import exception.RegraNegocioException;
import model.Agendamento;
import model.Atendimento;
import model.Especialidade;
import model.OperacaoHistorico;
import model.Paciente;
import model.Profissional;
import service.AtendimentoService;
import service.AtendimentoService.ItemFila;
import service.HistoricoService;
import service.RelatorioService;
import service.RelatorioService.IndicadoresClinica;
import service.RelatorioService.RelatorioPeriodo;
import structures.ListaDuplamenteEncadeada;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class ServicosAtendimentoERelatoriosTest {

    public static void main(String[] args) {
        testarFluxoCompletoAtendimentoEAgendamento();
        testarPrioridadeEAntiInanicao();
        testarAntiInanicaoMediaSemBaixa();
        testarBloqueioProfissionalEmDoisAtendimentos();
        testarFilaVaziaEFinalizacaoInvalida();
        testarAusenciasComRetornoEEncerramento();
        testarHistoricoPacienteInativoEBusca();
        testarPilhaHistoricoEDesfazer();
        testarRelatoriosIndicadoresECsv();
        testarRelatorioNaoAgendadoEEsperaEstimadaNaFila();

        System.out.println("Todos os testes dos serviços de atendimento, histórico e relatórios passaram com sucesso!");
    }

    private static CenarioBase criarCenarioBase() {
        ListaDuplamenteEncadeada<Paciente> pacientes = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Especialidade> especialidades = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Profissional> profissionais = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Agendamento> agendamentos = new ListaDuplamenteEncadeada<>();
        GeradorCodigo gerador = new GeradorCodigo();
        RelogioSimulado relogio = new RelogioSimulado(LocalDateTime.of(2026, 12, 19, 8, 0));

        Especialidade cardio = new Especialidade("ESP-001", "Cardiologia", "Atendimento cardiológico");
        Especialidade pediatria = new Especialidade("ESP-002", "Pediatria", "Atendimento pediátrico");
        especialidades.inserirNoFim(cardio);
        especialidades.inserirNoFim(pediatria);

        Profissional drJoao = new Profissional("PRO-001", "Dr. João Silva", cardio);
        Profissional draMaria = new Profissional("PRO-002", "Dra. Maria Costa", pediatria);
        profissionais.inserirNoFim(drJoao);
        profissionais.inserirNoFim(draMaria);

        Paciente p1 = new Paciente("PAC-001", "Ana Lima", LocalDate.of(1990, 5, 10), "79999990001", null);
        Paciente p2 = new Paciente("PAC-002", "Bruno Souza", LocalDate.of(1985, 3, 20), "79999990002", null);
        Paciente p3 = new Paciente("PAC-003", "Carla Dias", LocalDate.of(1995, 8, 15), "79999990003", null);
        Paciente p4 = new Paciente("PAC-004", "Daniel Alves", LocalDate.of(1978, 11, 2), "79999990004", null);
        Paciente p5 = new Paciente("PAC-005", "Eva Rocha", LocalDate.of(2000, 1, 12), "79999990005", null);
        pacientes.inserirNoFim(p1);
        pacientes.inserirNoFim(p2);
        pacientes.inserirNoFim(p3);
        pacientes.inserirNoFim(p4);
        pacientes.inserirNoFim(p5);

        HistoricoService historicoService = new HistoricoService(pacientes, agendamentos, gerador, relogio);
        AtendimentoService atendimentoService = new AtendimentoService(
                pacientes, especialidades, profissionais, agendamentos, historicoService, gerador, relogio);
        RelatorioService relatorioService = new RelatorioService(
                pacientes, especialidades, agendamentos, atendimentoService);

        return new CenarioBase(
                pacientes, especialidades, profissionais, agendamentos,
                gerador, relogio, historicoService, atendimentoService, relatorioService);
    }

    private static void testarFluxoCompletoAtendimentoEAgendamento() {
        CenarioBase c = criarCenarioBase();
        Paciente p1 = c.pacientes.obterPorIndice(0);
        Profissional drJoao = c.profissionais.obterPorIndice(0);
        Especialidade cardio = c.especialidades.obterPorIndice(0);

        Agendamento ag = new Agendamento(
                "AG-001", p1, drJoao, cardio, LocalDateTime.of(2026, 12, 19, 9, 0));
        c.agendamentos.inserirNoFim(ag);

        Atendimento at = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", "AG-001");
        verificarIgual(StatusAtendimento.CHEGADA_REGISTRADA, at.getStatus(), "Status inicial inválido");

        c.relogio.avancarMinutos(10);
        c.atendimentoService.realizarTriagemEEnfileirar(at.getCodigo(), Prioridade.MEDIA);
        verificarIgual(StatusAtendimento.AGUARDANDO_FILA, at.getStatus(), "Deveria estar aguardando na fila");

        List<ItemFila> fila = c.atendimentoService.consultarFilaPorEspecialidade("ESP-001");
        verificarIgual(1, fila.size(), "Fila deveria ter 1 paciente");
        verificarIgual(1, fila.get(0).getPosicao(), "Posição na fila deveria ser 1");

        c.relogio.avancarMinutos(15);
        c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        verificarIgual(StatusAtendimento.EM_ATENDIMENTO, at.getStatus(), "Deveria estar em atendimento");
        verificarIgual(25L, at.calcularTempoEsperaMinutos().orElse(-1), "Tempo de espera deveria ser 25 min");

        c.relogio.avancarMinutos(20);
        c.atendimentoService.finalizarAtendimento(at.getCodigo(), "Consulta concluída sem intercorrências.");
        verificarIgual(StatusAtendimento.FINALIZADO, at.getStatus(), "Deveria estar finalizado");
        verificarIgual(StatusAgendamento.CONCLUIDO, ag.getStatus(), "Agendamento vinculado deveria ficar concluído");

        Paciente inativo = c.pacientes.obterPorIndice(1);
        inativo.inativar();
        exigirExcecao(RegraNegocioException.class,
                () -> c.atendimentoService.registrarChegada("PAC-002", "ESP-001", null),
                "Paciente inativo não deve registrar chegada");
    }

    private static void testarPrioridadeEAntiInanicao() {
        CenarioBase c = criarCenarioBase();

        Atendimento baixa = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(baixa.getCodigo(), Prioridade.BAIXA);

        Atendimento alta1 = c.atendimentoService.registrarChegada("PAC-002", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(alta1.getCodigo(), Prioridade.ALTA);

        Atendimento alta2 = c.atendimentoService.registrarChegada("PAC-003", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(alta2.getCodigo(), Prioridade.ALTA);

        Atendimento media1 = c.atendimentoService.registrarChegada("PAC-004", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(media1.getCodigo(), Prioridade.MEDIA);

        Atendimento alta3 = c.atendimentoService.registrarChegada("PAC-005", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(alta3.getCodigo(), Prioridade.ALTA);

        Atendimento c1 = c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        verificarIgual(alta1.getCodigo(), c1.getCodigo(), "1ª chamada deve ser Alta 1");
        c.atendimentoService.finalizarAtendimento(c1.getCodigo(), "Ok");

        Atendimento c2 = c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        verificarIgual(alta2.getCodigo(), c2.getCodigo(), "2ª chamada deve ser Alta 2");
        c.atendimentoService.finalizarAtendimento(c2.getCodigo(), "Ok");

        Atendimento c3 = c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        verificarIgual(alta3.getCodigo(), c3.getCodigo(), "3ª chamada deve ser Alta 3");
        c.atendimentoService.finalizarAtendimento(c3.getCodigo(), "Ok");

        Atendimento c4 = c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        verificarIgual(baixa.getCodigo(), c4.getCodigo(), "4ª chamada deve promover Baixa pela política anti-inanição");
        c.atendimentoService.finalizarAtendimento(c4.getCodigo(), "Ok");

        Atendimento c5 = c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        verificarIgual(media1.getCodigo(), c5.getCodigo(), "5ª chamada deve ser Média 1");
    }

    private static void testarAntiInanicaoMediaSemBaixa() {
        CenarioBase c = criarCenarioBase();

        Atendimento media = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(media.getCodigo(), Prioridade.MEDIA);

        Atendimento alta1 = c.atendimentoService.registrarChegada("PAC-002", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(alta1.getCodigo(), Prioridade.ALTA);
        Atendimento alta2 = c.atendimentoService.registrarChegada("PAC-003", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(alta2.getCodigo(), Prioridade.ALTA);
        Atendimento alta3 = c.atendimentoService.registrarChegada("PAC-004", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(alta3.getCodigo(), Prioridade.ALTA);
        Atendimento alta4 = c.atendimentoService.registrarChegada("PAC-005", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(alta4.getCodigo(), Prioridade.ALTA);

        List<ItemFila> exibicao = c.atendimentoService.consultarFilaPorEspecialidade("ESP-001");
        verificarIgual(media.getCodigo(), exibicao.get(3).getAtendimento().getCodigo(),
                "Exibição da fila deve mostrar Média na 4ª posição pela política anti-inanição");

        for (int i = 0; i < 3; i++) {
            Atendimento chamado = c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
            c.atendimentoService.finalizarAtendimento(chamado.getCodigo(), "Ok");
        }
        Atendimento quarta = c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        verificarIgual(media.getCodigo(), quarta.getCodigo(),
                "4ª chamada com Baixa vazia e Alta contínua deve promover Média");
    }

    private static void testarBloqueioProfissionalEmDoisAtendimentos() {
        CenarioBase c = criarCenarioBase();
        Atendimento a1 = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(a1.getCodigo(), Prioridade.ALTA);
        Atendimento a2 = c.atendimentoService.registrarChegada("PAC-002", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(a2.getCodigo(), Prioridade.MEDIA);

        c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        exigirExcecao(RegraNegocioException.class,
                () -> c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001"),
                "Profissional já em atendimento não deve chamar segundo paciente simultaneamente");
    }

    private static void testarFilaVaziaEFinalizacaoInvalida() {
        CenarioBase c = criarCenarioBase();

        exigirExcecao(RegraNegocioException.class,
                () -> c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001"),
                "Chamar com fila vazia deve lançar RegraNegocioException");

        Atendimento at = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", null);
        exigirExcecao(RegraNegocioException.class,
                () -> c.atendimentoService.finalizarAtendimento(at.getCodigo(), "Tentativa inválida"),
                "Finalizar atendimento antes de estar em andamento deve falhar");
    }

    private static void testarAusenciasComRetornoEEncerramento() {
        CenarioBase c = criarCenarioBase();
        Paciente p1 = c.pacientes.obterPorIndice(0);
        Profissional drJoao = c.profissionais.obterPorIndice(0);
        Especialidade cardio = c.especialidades.obterPorIndice(0);

        Agendamento ag = new Agendamento(
                "AG-002", p1, drJoao, cardio, LocalDateTime.of(2026, 12, 19, 10, 0));
        c.agendamentos.inserirNoFim(ag);

        Atendimento at = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", "AG-002");
        c.atendimentoService.realizarTriagemEEnfileirar(at.getCodigo(), Prioridade.ALTA);

        c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        c.atendimentoService.registrarAusencia(at.getCodigo());
        verificarIgual(StatusAtendimento.AGUARDANDO_FILA, at.getStatus(), "1ª ausência deve devolver para a fila");
        verificarIgual(1, at.getQuantidadeAusencias(), "Deveria registrar 1 ausência");

        c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        c.atendimentoService.registrarAusencia(at.getCodigo());
        verificarIgual(StatusAtendimento.AUSENTE, at.getStatus(), "2ª ausência deve encerrar como AUSENTE");
        verificarIgual(StatusAgendamento.FALTOU, ag.getStatus(), "Agendamento deve ser marcado como FALTOU");
    }

    private static void testarHistoricoPacienteInativoEBusca() {
        CenarioBase c = criarCenarioBase();
        Atendimento at = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(at.getCodigo(), Prioridade.MEDIA);
        c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        c.atendimentoService.finalizarAtendimento(at.getCodigo(), "Atendido normalmente");

        Paciente p1 = c.pacientes.obterPorIndice(0);
        p1.inativar();

        List<Atendimento> historico = c.atendimentoService.consultarHistoricoPaciente("PAC-001");
        verificarIgual(1, historico.size(), "Histórico de paciente inativo deve permanecer consultável");

        List<Atendimento> busca = c.atendimentoService.buscarAtendimentos(
                LocalDate.of(2026, 12, 19),
                LocalDate.of(2026, 12, 19),
                "PRO-001",
                "ESP-001");
        verificarIgual(1, busca.size(), "Busca por período, profissional e especialidade deve retornar 1");
    }

    private static void testarPilhaHistoricoEDesfazer() {
        CenarioBase c = criarCenarioBase();
        Paciente p1 = c.pacientes.obterPorIndice(0);
        Profissional drJoao = c.profissionais.obterPorIndice(0);
        Especialidade cardio = c.especialidades.obterPorIndice(0);

        Paciente copia = p1.criarCopia();
        p1.atualizarDados("Ana Lima Editada", p1.getDataNascimento(), "79999998888", "Mãe");
        c.historicoService.registrarOperacao(
                TipoOperacao.ALTERACAO_PACIENTE,
                p1.getCodigo(),
                "Alteração de dados",
                true,
                null,
                copia);

        OperacaoHistorico desfeitaAlt = c.historicoService.desfazerUltimaOperacao();
        verificarIgual(TipoOperacao.ALTERACAO_PACIENTE, desfeitaAlt.getTipo(), "Deveria desfazer alteração");
        verificarIgual("Ana Lima", p1.getNome(), "Nome original do paciente deveria ser restaurado");

        Agendamento ag = new Agendamento(
                "AG-010", p1, drJoao, cardio, LocalDateTime.of(2026, 12, 20, 14, 0));
        c.agendamentos.inserirNoFim(ag);
        ag.cancelar("Imprevisto", c.relogio.agora());
        c.historicoService.registrarOperacao(
                TipoOperacao.CANCELAMENTO_CONSULTA,
                ag.getCodigo(),
                "Cancelamento de consulta",
                true,
                "Imprevisto",
                null);

        OperacaoHistorico desfeitaCanc = c.historicoService.desfazerUltimaOperacao();
        verificarIgual(TipoOperacao.CANCELAMENTO_CONSULTA, desfeitaCanc.getTipo(), "Deveria desfazer cancelamento");
        verificarIgual(StatusAgendamento.AGENDADO, ag.getStatus(), "Agendamento deveria voltar para AGENDADO");

        Atendimento at = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(at.getCodigo(), Prioridade.BAIXA);
        c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        c.atendimentoService.finalizarAtendimento(at.getCodigo(), "Encerrado");

        exigirExcecao(RegraNegocioException.class,
                () -> c.historicoService.desfazerUltimaOperacao(),
                "Finalização de atendimento não pode ser desfeita");
    }

    private static void testarRelatoriosIndicadoresECsv() {
        CenarioBase c = criarCenarioBase();
        Paciente p1 = c.pacientes.obterPorIndice(0);
        Paciente p2 = c.pacientes.obterPorIndice(1);
        Paciente p3 = c.pacientes.obterPorIndice(2);
        Profissional drJoao = c.profissionais.obterPorIndice(0);
        Especialidade cardio = c.especialidades.obterPorIndice(0);

        Agendamento ag1 = new Agendamento("AG-101", p1, drJoao, cardio, LocalDateTime.of(2026, 12, 19, 9, 0));
        Agendamento ag2 = new Agendamento("AG-102", p2, drJoao, cardio, LocalDateTime.of(2026, 12, 19, 10, 0));
        ag2.cancelar("Paciente desistiu", c.relogio.agora());
        Agendamento ag3 = new Agendamento("AG-103", p3, drJoao, cardio, LocalDateTime.of(2026, 12, 19, 11, 0));
        ag3.marcarConcluido();
        c.agendamentos.inserirNoFim(ag1);
        c.agendamentos.inserirNoFim(ag2);
        c.agendamentos.inserirNoFim(ag3);

        Atendimento at = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", null);
        c.relogio.avancarMinutos(10);
        c.atendimentoService.realizarTriagemEEnfileirar(at.getCodigo(), Prioridade.MEDIA);
        c.relogio.avancarMinutos(20);
        c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");

        RelatorioPeriodo rel = c.relatorioService.gerarRelatorioPeriodo(
                LocalDate.of(2026, 12, 19), LocalDate.of(2026, 12, 19));
        verificarIgual(1, rel.getConsultasAgendadas().size(), "Deveria haver 1 agendada");
        verificarIgual(1, rel.getConsultasRealizadas().size(), "Deveria haver 1 realizada");
        verificarIgual(1, rel.getConsultasCanceladas().size(), "Deveria haver 1 cancelada");

        IndicadoresClinica ind = c.relatorioService.gerarIndicadores();
        verificarIgual(5, ind.getTotalPacientesCadastrados(), "Deveria haver 5 pacientes");
        verificarVerdadeiro(ind.getTempoMedioEsperaMinutos() > 0.0, "Tempo médio deveria ser positivo");

        String csv = c.relatorioService.gerarCsvRelatorioPeriodo(
                LocalDate.of(2026, 12, 19), LocalDate.of(2026, 12, 19));
        verificarVerdadeiro(csv.contains("AG-101") && csv.contains("CANCELADA"), "CSV deve conter dados do período");
    }

    private static void testarRelatorioNaoAgendadoEEsperaEstimadaNaFila() {
        CenarioBase c = criarCenarioBase();
        RelatorioService relComRelogio = new RelatorioService(
                c.pacientes, c.especialidades, c.agendamentos, c.atendimentoService, c.relogio);

        Atendimento naFila = c.atendimentoService.registrarChegada("PAC-001", "ESP-001", null);
        c.atendimentoService.realizarTriagemEEnfileirar(naFila.getCodigo(), Prioridade.MEDIA);
        c.relogio.avancarMinutos(12);

        IndicadoresClinica indAguardando = relComRelogio.gerarIndicadores();
        verificarIgual(12.0, indAguardando.getTempoMedioEsperaMinutos(),
                "Espera estimada deve considerar pacientes aguardando na fila quando não há chamadas");

        Atendimento chamado = c.atendimentoService.chamarProximoPaciente("ESP-001", "PRO-001");
        c.atendimentoService.finalizarAtendimento(chamado.getCodigo(), "Encaixe concluído");

        LocalDate dia = LocalDate.of(2026, 12, 19);
        RelatorioPeriodo rel = relComRelogio.gerarRelatorioPeriodo(dia, dia);
        verificarIgual(1, rel.getAtendimentosNaoAgendadosRealizados().size(),
                "Relatório deve incluir atendimento não agendado finalizado");
        verificarIgual(1, rel.getTotalRealizadas(), "Total de realizadas deve somar agendadas e não agendadas");

        String csv = relComRelogio.gerarCsvRelatorioPeriodo(dia, dia);
        verificarVerdadeiro(csv.contains("REALIZADA_NAO_AGENDADA"),
                "CSV deve registrar atendimentos não agendados finalizados");
    }

    private static void verificarIgual(Object esperado, Object atual, String mensagem) {
        if (!Objects.equals(esperado, atual)) {
            throw new AssertionError(mensagem + " | Esperado: " + esperado + ", Atual: " + atual);
        }
    }

    private static void verificarVerdadeiro(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }

    private static void exigirExcecao(Class<? extends Throwable> tipoEsperado, Runnable acao, String mensagem) {
        try {
            acao.run();
        } catch (Throwable erro) {
            if (tipoEsperado.isInstance(erro)) {
                return;
            }
            throw new AssertionError(mensagem + " | Exceção inesperada: " + erro.getClass().getName(), erro);
        }
        throw new AssertionError(mensagem + " | Nenhuma exceção foi lançada.");
    }

    private static final class CenarioBase {
        private final ListaDuplamenteEncadeada<Paciente> pacientes;
        private final ListaDuplamenteEncadeada<Especialidade> especialidades;
        private final ListaDuplamenteEncadeada<Profissional> profissionais;
        private final ListaDuplamenteEncadeada<Agendamento> agendamentos;
        private final GeradorCodigo gerador;
        private final RelogioSimulado relogio;
        private final HistoricoService historicoService;
        private final AtendimentoService atendimentoService;
        private final RelatorioService relatorioService;

        private CenarioBase(
                ListaDuplamenteEncadeada<Paciente> pacientes,
                ListaDuplamenteEncadeada<Especialidade> especialidades,
                ListaDuplamenteEncadeada<Profissional> profissionais,
                ListaDuplamenteEncadeada<Agendamento> agendamentos,
                GeradorCodigo gerador,
                RelogioSimulado relogio,
                HistoricoService historicoService,
                AtendimentoService atendimentoService,
                RelatorioService relatorioService) {
            this.pacientes = pacientes;
            this.especialidades = especialidades;
            this.profissionais = profissionais;
            this.agendamentos = agendamentos;
            this.gerador = gerador;
            this.relogio = relogio;
            this.historicoService = historicoService;
            this.atendimentoService = atendimentoService;
            this.relatorioService = relatorioService;
        }
    }
}
