package test;



import enums.StatusAgendamento;
import exception.RegraNegocioException;
import model.Agendamento;
import model.Especialidade;
import model.Paciente;
import model.Profissional;
import service.AgendamentoService;
import structures.ListaDuplamenteEncadeada;
import util.GeradorCodigo;
import util.RelogioSimulado;


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

    /**
     * Testes do serviço de agendamento.
     * Abrange os requisitos RF08, RF09, RF10, RF11 e RF12.
     */
    public class AgendamentoServiceTeste {

        public static void main(String[] args) {
            testarAgendamento();
            testarConflitoDeHorario();
            testarPacienteInativo();
            testarProfissionalIndisponivel();
            testarConsultaDeAgenda();
            testarReagendamento();
            testarCancelamento();
            testarEspecialidadeInativa();
            testarLiberacaoHorarioAposCancelamento();
            testarReagendamentoProfissionalIndisponivel();
            testarCancelamentoDuplicado();
            testarReagendamentoDeCancelado();
            testarConsultasPorFiltros();
            testarAgendamentoComDadosNulos();
            testarReagendamentoSemData();
            testarCancelamentoSemMotivo();


            System.out.println("Todos os testes do AgendamentoService passaram com sucesso!");
        }

        private static void testarAgendamento() {
            AgendamentoService service = criarService();

            Especialidade cardio = new Especialidade("ESP-01", "Cardiologia", null);
            Profissional profissional = new Profissional("PROF-01", "Dr. Carlos", cardio);
            Paciente paciente = criarPaciente("PAC-01", "Maria");

            LocalDateTime horario = LocalDateTime.of(2027, 1, 10, 9, 0);

            Agendamento agendamento = service.agendar(
                    paciente, profissional, cardio, horario
            );

            verificarIgual("AG-001", agendamento.getCodigo(),
                    "Código do agendamento incorreto");
            verificarIgual(StatusAgendamento.AGENDADO, agendamento.getStatus(),
                    "Agendamento deve iniciar com status AGENDADO");

            System.out.println("Teste de agendamento: OK");
        }

        private static void testarConflitoDeHorario() {
            AgendamentoService service = criarService();

            Especialidade cardio = new Especialidade("ESP-02", "Cardiologia", null);
            Profissional profissional = new Profissional("PROF-02", "Dr. João", cardio);

            Paciente paciente1 = criarPaciente("PAC-02", "Ana");
            Paciente paciente2 = criarPaciente("PAC-03", "Pedro");

            LocalDateTime horario = LocalDateTime.of(2027, 1, 10, 10, 0);

            service.agendar(paciente1, profissional, cardio, horario);

            verificarExcecao(RegraNegocioException.class,
                    () -> service.agendar(paciente2, profissional, cardio, horario),
                    "Não deve permitir dois agendamentos para o mesmo profissional no mesmo horário");

            System.out.println("Teste de conflito de horário: OK");
        }

        private static void testarPacienteInativo() {
            AgendamentoService service = criarService();

            Especialidade cardio = new Especialidade("ESP-03", "Cardiologia", null);
            Profissional profissional = new Profissional("PROF-03", "Dra. Ana", cardio);
            Paciente paciente = criarPaciente("PAC-04", "Lucas");

            paciente.inativar();

            verificarExcecao(RegraNegocioException.class,
                    () -> service.agendar(
                            paciente,
                            profissional,
                            cardio,
                            LocalDateTime.of(2027, 1, 11, 9, 0)
                    ),
                    "Não deve permitir agendamento para paciente inativo");

            System.out.println("Teste de paciente inativo: OK");
        }

        private static void testarProfissionalIndisponivel() {
            AgendamentoService service = criarService();

            Especialidade cardio = new Especialidade("ESP-04", "Cardiologia", null);
            Profissional profissional = new Profissional("PROF-04", "Dr. Paulo", cardio);
            Paciente paciente = criarPaciente("PAC-05", "João");

            profissional.alterarDisponibilidade(false);

            verificarExcecao(RegraNegocioException.class,
                    () -> service.agendar(
                            paciente,
                            profissional,
                            cardio,
                            LocalDateTime.of(2027, 1, 12, 9, 0)
                    ),
                    "Não deve permitir agendamento com profissional indisponível");

            System.out.println("Teste de profissional indisponível: OK");
        }

        private static void testarConsultaDeAgenda() {
            AgendamentoService service = criarService();

            Especialidade cardio = new Especialidade("ESP-05", "Cardiologia", null);
            Profissional profissional = new Profissional("PROF-05", "Dr. Carlos", cardio);

            Paciente paciente1 = criarPaciente("PAC-06", "Marcos");
            Paciente paciente2 = criarPaciente("PAC-07", "Carla");

            LocalDate data = LocalDate.of(2027, 1, 13);

            service.agendar(paciente1, profissional, cardio, data.atTime(9, 0));
            service.agendar(paciente2, profissional, cardio, data.atTime(10, 0));

            List<Agendamento> agenda = service.consultarAgenda(
                    profissional, cardio, data
            );

            verificarIgual(2, agenda.size(),
                    "A consulta da agenda deveria retornar dois agendamentos");

            System.out.println("Teste de consulta da agenda: OK");
        }

        private static void testarReagendamento() {
            AgendamentoService service = criarService();

            Especialidade cardio = new Especialidade("ESP-06", "Cardiologia", null);
            Profissional profissional = new Profissional("PROF-06", "Dra. Paula", cardio);

            Paciente paciente1 = criarPaciente("PAC-08", "Rafael");
            Paciente paciente2 = criarPaciente("PAC-09", "Bianca");

            LocalDateTime horario1 = LocalDateTime.of(2027, 1, 14, 9, 0);
            LocalDateTime horario2 = LocalDateTime.of(2027, 1, 14, 10, 0);

            Agendamento primeiro = service.agendar(
                    paciente1, profissional, cardio, horario1
            );

            service.agendar(paciente2, profissional, cardio, horario2);

            LocalDateTime novoHorario = LocalDateTime.of(2027, 1, 14, 11, 0);

            service.reagendar(primeiro.getCodigo(), novoHorario, "Solicitação do paciente");

            verificarIgual(novoHorario, primeiro.getDataHora(),
                    "O horário do agendamento não foi atualizado");

            verificarExcecao(RegraNegocioException.class,
                    () -> service.reagendar(
                            primeiro.getCodigo(), horario2, "Teste de conflito"
                    ),
                    "Não deve permitir reagendamento para horário ocupado");

            System.out.println("Teste de reagendamento: OK");
        }

        private static void testarCancelamento() {
            AgendamentoService service = criarService();

            Especialidade cardio = new Especialidade("ESP-07", "Cardiologia", null);
            Profissional profissional = new Profissional("PROF-07", "Dr. André", cardio);
            Paciente paciente = criarPaciente("PAC-10", "Fernanda");

            Agendamento agendamento = service.agendar(
                    paciente,
                    profissional,
                    cardio,
                    LocalDateTime.of(2027, 1, 15, 9, 0)
            );

            service.cancelar(agendamento.getCodigo(), "Paciente solicitou cancelamento");

            verificarIgual(StatusAgendamento.CANCELADO, agendamento.getStatus(),
                    "O status deveria ser CANCELADO");

            verificarIgual("Paciente solicitou cancelamento",
                    agendamento.getMotivoCancelamento(),
                    "O motivo do cancelamento não foi registrado");

            verificarIgual(LocalDateTime.of(2026, 12, 18, 19, 0),
                    agendamento.getDataHoraCancelamento(),
                    "A data e hora simuladas do cancelamento estão incorretas");

            System.out.println("Teste de cancelamento: OK");
        }

        private static AgendamentoService criarService() {
            ListaDuplamenteEncadeada<Agendamento> lista =
                    new ListaDuplamenteEncadeada<>();

            GeradorCodigo gerador = new GeradorCodigo();

            RelogioSimulado relogio = new RelogioSimulado(
                    LocalDateTime.of(2026, 12, 18, 19, 0)
            );

            return new AgendamentoService(lista, gerador, relogio);
        }

        private static Paciente criarPaciente(String codigo, String nome) {
            return new Paciente(
                    codigo,
                    nome,
                    LocalDate.of(1998, 5, 14),
                    "(79) 99999-0000",
                    null
            );
        }

        private static void verificarIgual(Object esperado, Object obtido, String mensagem) {
            if (!Objects.equals(esperado, obtido)) {
                throw new AssertionError(
                        mensagem + " | Esperado: " + esperado + " | Obtido: " + obtido
                );
            }
        }

        private static void verificarVerdadeiro(boolean condicao, String mensagem) {
            if (!condicao) {
                throw new AssertionError(mensagem);
            }
        }

        private static void verificarExcecao(
                Class<? extends Throwable> tipoEsperado,
                Runnable acao,
                String mensagem
        ) {
            try {
                acao.run();
            } catch (Throwable erro) {
                if (tipoEsperado.isInstance(erro)) {
                    return;
                }

                throw new AssertionError(
                        mensagem + " | Exceção esperada: "
                                + tipoEsperado.getSimpleName()
                                + " | Obtida: " + erro.getClass().getSimpleName(),
                        erro
                );
            }

            throw new AssertionError(mensagem + " | Nenhuma exceção foi lançada.");
        }
        private static void testarEspecialidadeInativa() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-08", "Cardiologia", null);

            Profissional profissional =
                    new Profissional("PROF-08", "Dr. Carlos", cardio);

            Paciente paciente = criarPaciente("PAC-11", "Mariana");

            cardio.inativar();

            verificarExcecao(RegraNegocioException.class,
                    () -> service.agendar(
                            paciente,
                            profissional,
                            cardio,
                            LocalDateTime.of(2027, 1, 16, 9, 0)
                    ),
                    "Não deve permitir agendamento em especialidade inativa");

            System.out.println("Teste de especialidade inativa: OK");
        }

        private static void testarLiberacaoHorarioAposCancelamento() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-09", "Cardiologia", null);

            Profissional profissional =
                    new Profissional("PROF-09", "Dr. Carlos", cardio);

            Paciente paciente1 = criarPaciente("PAC-12", "Mariana");
            Paciente paciente2 = criarPaciente("PAC-13", "Roberto");

            LocalDateTime horario =
                    LocalDateTime.of(2027, 1, 17, 9, 0);

            // Primeiro paciente agenda a consulta.
            Agendamento primeiro = service.agendar(
                    paciente1, profissional, cardio, horario
            );

            // Primeiro agendamento é cancelado.
            service.cancelar(
                    primeiro.getCodigo(),
                    "Paciente solicitou cancelamento"
            );

            // Segundo paciente ocupa o horário liberado.
            Agendamento segundo = service.agendar(
                    paciente2, profissional, cardio, horario
            );

            verificarIgual(StatusAgendamento.CANCELADO,
                    primeiro.getStatus(),
                    "O primeiro agendamento deveria estar cancelado");

            verificarIgual(StatusAgendamento.AGENDADO,
                    segundo.getStatus(),
                    "O segundo agendamento deveria estar confirmado");

            verificarIgual(horario, segundo.getDataHora(),
                    "O novo agendamento deveria ocupar o horário liberado");

            System.out.println(
                    "Teste de liberação de horário após cancelamento: OK"
            );
        }
        private static void testarReagendamentoProfissionalIndisponivel() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-10", "Cardiologia", null);

            Profissional profissional =
                    new Profissional("PROF-10", "Dr. Carlos", cardio);

            Paciente paciente = criarPaciente("PAC-14", "Mariana");

            Agendamento agendamento = service.agendar(
                    paciente,
                    profissional,
                    cardio,
                    LocalDateTime.of(2027, 1, 18, 9, 0)
            );

            profissional.alterarDisponibilidade(false);

            verificarExcecao(RegraNegocioException.class,
                    () -> service.reagendar(
                            agendamento.getCodigo(),
                            LocalDateTime.of(2027, 1, 18, 10, 0),
                            "Solicitação do paciente"
                    ),
                    "Não deve permitir reagendamento com profissional indisponível");

            System.out.println(
                    "Teste de reagendamento com profissional indisponível: OK"
            );
        }

        private static void testarCancelamentoDuplicado() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-30", "Cardiologia", null);

            Profissional profissional =
                    new Profissional("PROF-30", "Dr. Carlos", cardio);

            Paciente paciente = criarPaciente("PAC-30", "Mariana");

            Agendamento agendamento = service.agendar(
                    paciente,
                    profissional,
                    cardio,
                    LocalDateTime.of(2027, 1, 22, 9, 0)
            );

            service.cancelar(
                    agendamento.getCodigo(),
                    "Paciente solicitou cancelamento"
            );

            verificarExcecao(
                            IllegalStateException.class,
                    () -> service.cancelar(
                            agendamento.getCodigo(),
                            "Tentativa de cancelar novamente"
                    ),
                    "Não deve permitir cancelar um agendamento já cancelado"
            );

            System.out.println("Teste de cancelamento duplicado: OK");
        }
        private static void testarReagendamentoDeCancelado() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-31", "Cardiologia", null);

            Profissional profissional =
                    new Profissional("PROF-31", "Dr. Carlos", cardio);

            Paciente paciente = criarPaciente("PAC-31", "Mariana");

            Agendamento agendamento = service.agendar(
                    paciente,
                    profissional,
                    cardio,
                    LocalDateTime.of(2027, 1, 23, 9, 0)
            );

            service.cancelar(
                    agendamento.getCodigo(),
                    "Paciente solicitou cancelamento"
            );

            verificarExcecao(
                    IllegalStateException.class,
                    () -> service.reagendar(
                            agendamento.getCodigo(),
                            LocalDateTime.of(2027, 1, 23, 10, 0),
                            "Tentativa de reagendamento"
                    ),
                    "Não deve permitir reagendar uma consulta cancelada"
            );

            System.out.println("Teste de reagendamento de cancelado: OK");
        }
        private static void testarConsultasPorFiltros() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-40", "Cardiologia", null);

            Especialidade ortopedia =
                    new Especialidade("ESP-41", "Ortopedia", null);

            Profissional profissional1 =
                    new Profissional("PROF-40", "Dr. Carlos", cardio);

            Profissional profissional2 =
                    new Profissional("PROF-41", "Dra. Ana", ortopedia);

            Paciente paciente1 = criarPaciente("PAC-40", "Maria");
            Paciente paciente2 = criarPaciente("PAC-41", "João");
            Paciente paciente3 = criarPaciente("PAC-42", "Pedro");

            LocalDate data = LocalDate.of(2027, 1, 25);

            service.agendar(paciente1, profissional1, cardio, data.atTime(9, 0));
            service.agendar(paciente2, profissional1, cardio, data.atTime(10, 0));
            service.agendar(paciente3, profissional2, ortopedia, data.plusDays(1).atTime(9, 0));

            verificarIgual(
                    2,
                    service.consultarPorProfissional(profissional1).size(),
                    "Consulta por profissional deveria retornar dois agendamentos"
            );

            verificarIgual(
                    2,
                    service.consultarPorEspecialidade(cardio).size(),
                    "Consulta por especialidade deveria retornar dois agendamentos"
            );

            verificarIgual(
                    2,
                    service.consultarPorData(data).size(),
                    "Consulta por data deveria retornar dois agendamentos"
            );

            System.out.println("Teste de consultas por filtros: OK");
        }
        private static void testarAgendamentoComDadosNulos() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-50", "Cardiologia", null);

            Profissional profissional =
                    new Profissional("PROF-50", "Dr. Carlos", cardio);

            Paciente paciente = criarPaciente("PAC-50", "Maria");

            verificarExcecao(
                    IllegalArgumentException.class,
                    () -> service.agendar(
                            null,
                            profissional,
                            cardio,
                            LocalDateTime.of(2027, 1, 26, 9, 0)
                    ),
                    "Não deve permitir agendamento sem paciente"
            );

            verificarExcecao(
                    IllegalArgumentException.class,
                    () -> service.agendar(
                            paciente,
                            null,
                            cardio,
                            LocalDateTime.of(2027, 1, 26, 9, 0)
                    ),
                    "Não deve permitir agendamento sem profissional"
            );

            verificarExcecao(
                    IllegalArgumentException.class,
                    () -> service.agendar(
                            paciente,
                            profissional,
                            null,
                            LocalDateTime.of(2027, 1, 26, 9, 0)
                    ),
                    "Não deve permitir agendamento sem especialidade"
            );

            verificarExcecao(
                    IllegalArgumentException.class,
                    () -> service.agendar(
                            paciente,
                            profissional,
                            cardio,
                            null
                    ),
                    "Não deve permitir agendamento sem data e horário"
            );

            System.out.println("Teste de agendamento com dados nulos: OK");
        }
        private static void testarReagendamentoSemData() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-51", "Cardiologia", null);

            Profissional profissional =
                    new Profissional("PROF-51", "Dr. Carlos", cardio);

            Paciente paciente = criarPaciente("PAC-51", "Maria");

            Agendamento agendamento = service.agendar(
                    paciente,
                    profissional,
                    cardio,
                    LocalDateTime.of(2027, 1, 27, 9, 0)
            );

            verificarExcecao(
                    IllegalArgumentException.class,
                    () -> service.reagendar(
                            agendamento.getCodigo(),
                            null,
                            "Solicitação do paciente"
                    ),
                    "Não deve permitir reagendamento sem nova data e horário"
            );

            System.out.println("Teste de reagendamento sem data: OK");
        }

        private static void testarCancelamentoSemMotivo() {
            AgendamentoService service = criarService();

            Especialidade cardio =
                    new Especialidade("ESP-52", "Cardiologia", null);

            Profissional profissional =
                    new Profissional("PROF-52", "Dr. Carlos", cardio);

            Paciente paciente = criarPaciente("PAC-52", "Maria");

            Agendamento agendamento = service.agendar(
                    paciente,
                    profissional,
                    cardio,
                    LocalDateTime.of(2027, 1, 28, 9, 0)
            );

            // Teste 1: motivo nulo
            verificarExcecao(
                    IllegalArgumentException.class,
                    () -> service.cancelar(agendamento.getCodigo(), null),
                    "Não deve permitir cancelamento sem motivo (null)"
            );

            // Teste 2: motivo vazio
            verificarExcecao(
                    IllegalArgumentException.class,
                    () -> service.cancelar(agendamento.getCodigo(), ""),
                    "Não deve permitir cancelamento com motivo vazio"
            );

            // Teste 3: motivo contendo apenas espaços
            verificarExcecao(
                    IllegalArgumentException.class,
                    () -> service.cancelar(agendamento.getCodigo(), "   "),
                    "Não deve permitir cancelamento com motivo em branco"
            );

            System.out.println("Teste de cancelamento sem motivo: OK");
        }
    }