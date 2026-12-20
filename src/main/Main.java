package main;

import model.Agendamento;
import model.Especialidade;
import model.Paciente;
import model.Profissional;
import service.AgendamentoService;
import service.AtendimentoService;
import service.EspecialidadeService;
import service.HistoricoService;
import service.PacienteService;
import service.ProfissionalService;
import service.RelatorioService;
import structures.ListaDuplamenteEncadeada;
import ui.MenuAgendamento;
import ui.MenuAtendimentoConsole;
import ui.MenuEspecialidade;
import ui.MenuPaciente;
import ui.MenuProfissional;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDateTime;
import java.util.Scanner;

/**
 * Ponto de entrada do Sistema Integrado de Gestão de Atendimento em uma Clínica.
 *
 * Projeto da disciplina Algoritmos e Estruturas de Dados I (IFS).
 * Inicializa as estruturas, os serviços e o menu principal da aplicação (RF28).
 */
public class Main {

    /**
     * Método principal que inicia a execução da aplicação em modo console.
     *
     * @param args argumentos de linha de comando
     */
    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println("  Sistema Integrado de Gestão de Atendimento em uma Clínica ");
        System.out.println("============================================================");

        ListaDuplamenteEncadeada<Paciente> pacientes = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Especialidade> especialidades = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Profissional> profissionais = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Agendamento> agendamentos = new ListaDuplamenteEncadeada<>();

        GeradorCodigo geradorCodigo = new GeradorCodigo();
        RelogioSimulado relogio = new RelogioSimulado(LocalDateTime.now());

        HistoricoService historicoService = new HistoricoService(
                pacientes,
                agendamentos,
                geradorCodigo,
                relogio);

        EspecialidadeService especialidadeService = new EspecialidadeService(
                especialidades,
                historicoService);

        ProfissionalService profissionalService = new ProfissionalService(
                profissionais,
                especialidades,
                historicoService);

        PacienteService pacienteService = new PacienteService(
                pacientes,
                historicoService);

        AgendamentoService agendamentoService = new AgendamentoService(
                agendamentos,
                geradorCodigo,
                relogio,
                historicoService);

        AtendimentoService atendimentoService = new AtendimentoService(
                pacientes,
                especialidades,
                profissionais,
                agendamentos,
                historicoService,
                geradorCodigo,
                relogio);

        RelatorioService relatorioService = new RelatorioService(
                pacientes,
                especialidades,
                agendamentos,
                atendimentoService);

        Scanner scanner = new Scanner(System.in);

        MenuPaciente menuPaciente = new MenuPaciente(pacienteService, geradorCodigo, scanner);
        MenuEspecialidade menuEspecialidade = new MenuEspecialidade(especialidadeService, geradorCodigo, scanner);
        MenuProfissional menuProfissional = new MenuProfissional(
                profissionalService,
                especialidadeService,
                menuEspecialidade,
                geradorCodigo,
                scanner);
        MenuAgendamento menuAgendamento = new MenuAgendamento(
                agendamentoService,
                pacientes,
                profissionais,
                especialidades,
                scanner);
        MenuAtendimentoConsole menuAtendimento = new MenuAtendimentoConsole(
                scanner,
                atendimentoService,
                historicoService,
                relatorioService,
                relogio);

        System.out.println("\nSistema iniciado com sucesso!");
        exibirMenuPrincipal(
                scanner,
                relogio,
                menuPaciente,
                menuProfissional,
                menuEspecialidade,
                menuAgendamento,
                menuAtendimento);

        System.out.println("\nSistema encerrado.");
        scanner.close();
    }

    private static void exibirMenuPrincipal(
            Scanner scanner,
            RelogioSimulado relogio,
            MenuPaciente menuPaciente,
            MenuProfissional menuProfissional,
            MenuEspecialidade menuEspecialidade,
            MenuAgendamento menuAgendamento,
            MenuAtendimentoConsole menuAtendimento) {
        int opcao = -1;
        while (opcao != 0) {
            System.out.println("\n============================================================");
            System.out.println("  MENU PRINCIPAL | " + relogio.formatarAgora());
            System.out.println("============================================================");
            System.out.println("1 - Pacientes (Cadastro, consulta, listagem, inativação)");
            System.out.println("2 - Profissionais (Cadastro, disponibilidade, especialidade)");
            System.out.println("3 - Especialidades (Cadastro e gerenciamento)");
            System.out.println("4 - Agendamentos (Consultas, agenda, reagendamento, cancelamento)");
            System.out.println("5 - Atendimento, Filas, Histórico e Relatórios");
            System.out.println("0 - Sair");
            System.out.print("Escolha uma opção: ");

            try {
                opcao = Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException erro) {
                opcao = -1;
            }

            switch (opcao) {
                case 1:
                    menuPaciente.exibir();
                    break;
                case 2:
                    menuProfissional.exibir();
                    break;
                case 3:
                    menuEspecialidade.exibir();
                    break;
                case 4:
                    menuAgendamento.exibir();
                    break;
                case 5:
                    menuAtendimento.exibirMenu();
                    break;
                case 0:
                    break;
                default:
                    System.out.println("Opção inválida. Escolha um número do menu.");
            }
        }
    }
}
