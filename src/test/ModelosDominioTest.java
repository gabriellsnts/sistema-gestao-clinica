package test;

import enums.Prioridade;
import enums.StatusAgendamento;
import enums.StatusAtendimento;
import enums.TipoOperacao;
import model.Agendamento;
import model.Atendimento;
import model.Especialidade;
import model.OperacaoHistorico;
import model.Paciente;
import model.Profissional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Testes unitários das entidades, enums e transições de estado dos pacotes model e enums.
 */
public class ModelosDominioTest {

    /**
     * Executa os testes das classes de domínio.
     *
     * @param args argumentos de linha de comando (não utilizados)
     */
    public static void main(String[] args) {
        testarEnumsDoDominio();
        testarEspecialidadeEProfissional();
        testarPacienteCopiaEInativacao();
        testarAgendamentoCicloDeVidaERegras();
        testarAtendimentoCicloCompletoEAusencias();
        testarOperacaoHistorico();

        System.out.println("Todos os testes dos modelos de domínio passaram com sucesso!");
    }

    private static void testarEnumsDoDominio() {
        verificarVerdadeiro(Prioridade.ALTA.getPeso() > Prioridade.MEDIA.getPeso(),
                "Prioridade ALTA deve ter peso maior que MEDIA");
        verificarVerdadeiro(Prioridade.MEDIA.getPeso() > Prioridade.BAIXA.getPeso(),
                "Prioridade MEDIA deve ter peso maior que BAIXA");
        verificarIgual("Alta", Prioridade.ALTA.toString(), "Descrição de Prioridade.ALTA incorreta");

        verificarVerdadeiro(StatusAgendamento.AGENDADO.ocupaHorario(), "AGENDADO deve ocupar horário");
        verificarVerdadeiro(!StatusAgendamento.CANCELADO.ocupaHorario(), "CANCELADO não deve ocupar horário");
        verificarVerdadeiro(!StatusAgendamento.CONCLUIDO.ocupaHorario(), "CONCLUIDO não deve ocupar horário");
        verificarVerdadeiro(!StatusAgendamento.FALTOU.ocupaHorario(), "FALTOU não deve ocupar horário");

        verificarIgual("Em atendimento", StatusAtendimento.EM_ATENDIMENTO.toString(),
                "Descrição de EM_ATENDIMENTO incorreta");
        verificarIgual("Cancelamento de consulta", TipoOperacao.CANCELAMENTO_CONSULTA.toString(),
                "Descrição de TipoOperacao incorreta");
    }

    private static void testarEspecialidadeEProfissional() {
        Especialidade cardio = new Especialidade("ESP-01", " Cardiologia ", "   ");
        verificarIgual("ESP-01", cardio.getCodigo(), "Código deve ser preservado com trim");
        verificarIgual("Cardiologia", cardio.getNome(), "Nome deve remover espaços extras");
        verificarIgual(null, cardio.getDescricao(), "Descrição em branco deve virar null");
        verificarVerdadeiro(cardio.isAtiva(), "Especialidade deve nascer ativa");

        cardio.atualizarDados("Cardiologia Clínica", "Consultas e triagem");
        verificarIgual("Cardiologia Clínica", cardio.getNome(), "Nome atualizado incorreto");
        verificarIgual("Consultas e triagem", cardio.getDescricao(), "Descrição atualizada incorreta");
        cardio.inativar();
        verificarVerdadeiro(!cardio.isAtiva(), "Especialidade deve ficar inativa");
        cardio.reativar();
        verificarVerdadeiro(cardio.isAtiva(), "Especialidade deve voltar a ficar ativa");

        verificarExcecao(IllegalArgumentException.class, () -> new Especialidade(" ", "Pediatria", null),
                "Código em branco deve ser recusado");
        verificarExcecao(IllegalArgumentException.class, () -> new Especialidade("ESP-02", "", null),
                "Nome em branco deve ser recusado");

        Profissional medico = new Profissional("PROF-01", "Dr. Carlos", cardio);
        verificarVerdadeiro(medico.isDisponivel(), "Profissional deve iniciar disponível");
        medico.alterarDisponibilidade(false);
        verificarVerdadeiro(!medico.isDisponivel(), "Disponibilidade deve poder ser alterada");

        Especialidade neuro = new Especialidade("ESP-02", "Neurologia", null);
        medico.atualizarDados("Dr. Carlos Alberto", neuro);
        verificarIgual("Dr. Carlos Alberto", medico.getNome(), "Nome do profissional não atualizado");
        verificarIgual(neuro, medico.getEspecialidade(), "Especialidade do profissional não atualizada");

        verificarExcecao(IllegalArgumentException.class, () -> new Profissional("PROF-02", "Dra. Ana", null),
                "Profissional sem especialidade deve lançar exceção");
    }

    private static void testarPacienteCopiaEInativacao() {
        LocalDate nascimento = LocalDate.of(1998, 5, 14);
        Paciente paciente = new Paciente("PAC-001", "Maria Souza", nascimento, "(79) 99999-0001", "  ");

        verificarIgual("PAC-001", paciente.getCodigo(), "Código do paciente incorreto");
        verificarIgual(null, paciente.getContatoEmergencia(), "Contato opcional em branco deve virar null");
        verificarVerdadeiro(paciente.isAtivo(), "Paciente deve nascer ativo");

        Paciente retratoAntes = paciente.criarCopia();
        paciente.atualizarDados("Maria Souza Lima", nascimento, "(79) 99999-0002", "João (79) 98888-0000");
        paciente.inativar();

        verificarIgual("Maria Souza", retratoAntes.getNome(), "Cópia deve preservar nome anterior");
        verificarIgual(null, retratoAntes.getContatoEmergencia(), "Cópia deve preservar contato anterior");
        verificarVerdadeiro(retratoAntes.isAtivo(), "Cópia deve preservar status ativo anterior");

        verificarIgual("Maria Souza Lima", paciente.getNome(), "Nome atualizado não aplicado");
        verificarIgual("João (79) 98888-0000", paciente.getContatoEmergencia(), "Contato de emergência não atualizado");
        verificarVerdadeiro(!paciente.isAtivo(), "Paciente deve estar inativo");

        paciente.reativar();
        verificarVerdadeiro(paciente.isAtivo(), "Paciente reativado deve voltar a ficar ativo");

        verificarExcecao(IllegalArgumentException.class,
                () -> new Paciente("", "Teste", nascimento, "7999999", null),
                "Paciente sem código deve falhar");
        verificarExcecao(IllegalArgumentException.class,
                () -> new Paciente("PAC-002", "Teste", null, "7999999", null),
                "Paciente sem data de nascimento deve falhar");
        verificarExcecao(IllegalArgumentException.class,
                () -> new Paciente("PAC-002", "Teste", nascimento, " ", null),
                "Paciente sem telefone deve falhar");
    }

    private static void testarAgendamentoCicloDeVidaERegras() {
        Especialidade pediatria = new Especialidade("ESP-10", "Pediatria", null);
        Especialidade ortopedia = new Especialidade("ESP-20", "Ortopedia", null);
        Profissional draBeatriz = new Profissional("PROF-10", "Dra. Beatriz", pediatria);
        Paciente lucas = new Paciente("PAC-10", "Lucas", LocalDate.of(2016, 3, 20), "(79) 99111-2222", null);

        LocalDateTime horarioOriginal = LocalDateTime.of(2026, 12, 20, 14, 0);
        LocalDateTime momentoAcao = LocalDateTime.of(2026, 12, 16, 10, 30);

        verificarExcecao(IllegalArgumentException.class,
                () -> new Agendamento("AG-ERR", lucas, draBeatriz, ortopedia, horarioOriginal),
                "Não deve aceitar agendamento com especialidade diferente da do profissional");

        Agendamento agendamento = new Agendamento("AG-01", lucas, draBeatriz, pediatria, horarioOriginal);
        verificarIgual(StatusAgendamento.AGENDADO, agendamento.getStatus(), "Status inicial deve ser AGENDADO");
        verificarVerdadeiro(agendamento.ocupaHorario(), "Agendamento ativo deve ocupar horário");

        LocalDateTime novoHorario = LocalDateTime.of(2026, 12, 21, 15, 0);
        agendamento.reagendar(novoHorario, momentoAcao, "Pedido da família");
        verificarIgual(novoHorario, agendamento.getDataHora(), "Data/hora remarcada não atualizada");
        verificarIgual("Pedido da família", agendamento.getMotivoUltimaAlteracao(), "Motivo da remarcação incorreto");
        verificarIgual(momentoAcao, agendamento.getDataHoraUltimaAlteracao(), "Timestamp da alteração incorreto");

        verificarExcecao(IllegalArgumentException.class,
                () -> agendamento.cancelar(" ", momentoAcao),
                "Cancelamento sem motivo deve lançar exceção");

        agendamento.cancelar("Viagem de última hora", momentoAcao);
        verificarIgual(StatusAgendamento.CANCELADO, agendamento.getStatus(), "Status deve virar CANCELADO");
        verificarVerdadeiro(!agendamento.ocupaHorario(), "Agendamento cancelado não deve ocupar horário");
        verificarIgual("Viagem de última hora", agendamento.getMotivoCancelamento(), "Motivo de cancelamento incorreto");

        verificarExcecao(IllegalStateException.class,
                () -> agendamento.reagendar(horarioOriginal, momentoAcao, "Tentativa inválida"),
                "Não deve permitir remarcar agendamento cancelado");
        verificarExcecao(IllegalStateException.class,
                () -> agendamento.cancelar("Duplicado", momentoAcao),
                "Não deve permitir cancelar duas vezes");

        agendamento.reabrirAgendamento();
        verificarIgual(StatusAgendamento.AGENDADO, agendamento.getStatus(), "Reabrir deve voltar para AGENDADO");
        verificarIgual(null, agendamento.getMotivoCancelamento(), "Motivo de cancelamento deve ser limpo ao reabrir");

        agendamento.marcarConcluido();
        verificarIgual(StatusAgendamento.CONCLUIDO, agendamento.getStatus(), "Status deve ser CONCLUIDO");
        verificarExcecao(IllegalStateException.class, agendamento::reabrirAgendamento,
                "Não deve reabrir agendamento concluído");

        Agendamento agendamentoFalta = new Agendamento("AG-02", lucas, draBeatriz, pediatria, horarioOriginal);
        agendamentoFalta.marcarFalta();
        verificarIgual(StatusAgendamento.FALTOU, agendamentoFalta.getStatus(), "Status deve ser FALTOU");
    }

    private static void testarAtendimentoCicloCompletoEAusencias() {
        Especialidade clinicaGeral = new Especialidade("ESP-30", "Clínica Geral", null);
        Especialidade dermatologia = new Especialidade("ESP-31", "Dermatologia", null);
        Profissional drJoao = new Profissional("PROF-30", "Dr. João", clinicaGeral);
        Profissional draPaula = new Profissional("PROF-31", "Dra. Paula", dermatologia);
        Paciente ana = new Paciente("PAC-30", "Ana Clara", LocalDate.of(1990, 8, 10), "(79) 98888-1111", null);

        LocalDateTime chegada = LocalDateTime.of(2026, 12, 16, 8, 0);
        LocalDateTime entradaFila = LocalDateTime.of(2026, 12, 16, 8, 5);
        LocalDateTime chamada = LocalDateTime.of(2026, 12, 16, 8, 25);
        LocalDateTime termino = LocalDateTime.of(2026, 12, 16, 8, 45);

        // Atendimento não agendado (encaixe)
        Atendimento encaixe = new Atendimento("AT-01", ana, clinicaGeral, null, chegada);
        verificarVerdadeiro(!encaixe.isAgendado(), "Sem agendamento deve marcar isAgendado() como false");
        verificarIgual(StatusAtendimento.CHEGADA_REGISTRADA, encaixe.getStatus(), "Status inicial incorreto");
        verificarVerdadeiro(encaixe.calcularTempoEsperaMinutos().isEmpty(), "Sem chamada não há tempo de espera");

        // Cenário obrigatório: não permitir finalizar antes de estar em atendimento
        verificarExcecao(IllegalStateException.class,
                () -> encaixe.finalizar(termino, "Tentativa prematura"),
                "Não deve permitir finalizar atendimento que ainda não está em andamento");

        // Triagem e entrada na fila
        verificarExcecao(IllegalArgumentException.class,
                () -> encaixe.registrarTriagemEEntradaNaFila(Prioridade.MEDIA, chegada.minusMinutes(1)),
                "Entrada na fila anterior à chegada deve falhar");
        encaixe.registrarTriagemEEntradaNaFila(Prioridade.ALTA, entradaFila);
        verificarIgual(StatusAtendimento.AGUARDANDO_FILA, encaixe.getStatus(), "Status após triagem incorreto");
        verificarIgual(Prioridade.ALTA, encaixe.getPrioridade(), "Prioridade não registrada");

        // Não deve chamar com profissional de outra especialidade
        verificarExcecao(IllegalArgumentException.class,
                () -> encaixe.iniciarAtendimento(draPaula, chamada),
                "Não deve iniciar atendimento com profissional de outra especialidade");

        encaixe.iniciarAtendimento(drJoao, chamada);
        verificarIgual(StatusAtendimento.EM_ATENDIMENTO, encaixe.getStatus(), "Status deve ser EM_ATENDIMENTO");
        verificarIgual(25L, encaixe.calcularTempoEsperaMinutos().getAsLong(), "Espera deve ser 25 minutos");

        // Simula ausência com retorno à fila e nova chamada
        encaixe.registrarAusenciaComRetornoAFila();
        verificarIgual(1, encaixe.getQuantidadeAusencias(), "Ausência deve incrementar contador");
        verificarIgual(StatusAtendimento.AGUARDANDO_FILA, encaixe.getStatus(), "Retorno deve voltar para fila");
        verificarVerdadeiro(encaixe.calcularTempoEsperaMinutos().isEmpty(), "Chamada limpa ao retornar à fila");

        LocalDateTime segundaChamada = LocalDateTime.of(2026, 12, 16, 8, 35);
        encaixe.iniciarAtendimento(drJoao, segundaChamada);
        encaixe.finalizar(termino, "Atendimento administrativo concluído com sucesso.");
        verificarIgual(StatusAtendimento.FINALIZADO, encaixe.getStatus(), "Status deve ser FINALIZADO");
        verificarIgual(termino, encaixe.getDataHoraTermino(), "Horário de término incorreto");

        // Atendimento vinculado a agendamento encerrado por ausência definitiva
        Agendamento agendamento = new Agendamento("AG-30", ana, drJoao, clinicaGeral, chegada.plusMinutes(30));
        Atendimento agendado = new Atendimento("AT-02", ana, clinicaGeral, agendamento, chegada);
        verificarVerdadeiro(agendado.isAgendado(), "Com agendamento deve marcar isAgendado() como true");
        agendado.registrarTriagemEEntradaNaFila(Prioridade.BAIXA, entradaFila);
        agendado.encerrarPorAusencia(termino);
        verificarIgual(StatusAtendimento.AUSENTE, agendado.getStatus(), "Status deve ser AUSENTE");
        verificarIgual(1, agendado.getQuantidadeAusencias(), "Contador de ausência deve ser 1");
    }

    private static void testarOperacaoHistorico() {
        LocalDateTime agora = LocalDateTime.of(2026, 12, 16, 9, 0);
        Paciente copiaPaciente = new Paciente(
                "PAC-50", "Roberto", LocalDate.of(1985, 1, 10), "(79) 99000-0000", null);

        OperacaoHistorico operacaoReversivel = new OperacaoHistorico(
                "OP-01",
                TipoOperacao.ALTERACAO_PACIENTE,
                agora,
                "Alteração de telefone do paciente PAC-50",
                "PAC-50",
                true,
                null,
                copiaPaciente);

        verificarVerdadeiro(operacaoReversivel.isReversivel(), "Operação deve ser reversível");
        verificarIgual(null, operacaoReversivel.getMotivo(), "Motivo opcional nulo esperado");
        verificarIgual(copiaPaciente, operacaoReversivel.getEstadoAnterior(), "Snapshot anterior preservado");

        OperacaoHistorico finalizacao = new OperacaoHistorico(
                "OP-02",
                TipoOperacao.FINALIZACAO_ATENDIMENTO,
                agora,
                "Finalização do atendimento AT-01",
                "AT-01",
                false,
                null,
                null);
        verificarVerdadeiro(!finalizacao.isReversivel(), "Finalização deve ser irreversível");

        verificarExcecao(IllegalArgumentException.class,
                () -> new OperacaoHistorico(
                        "OP-ERR",
                        TipoOperacao.FINALIZACAO_ATENDIMENTO,
                        agora,
                        "Tentativa inválida",
                        "AT-01",
                        true,
                        null,
                        null),
                "Finalização de atendimento nunca pode ser criada como reversível");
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
