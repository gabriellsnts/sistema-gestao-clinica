package main;

import exception.RegraNegocioException;
import model.Agendamento;
import model.Especialidade;
import model.Paciente;
import model.Profissional;
import model.Usuario;
import service.AgendamentoService;
import service.AtendimentoService;
import service.AutenticacaoService;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Scanner;

/**
 * Ponto de entrada do Sistema Integrado de Gestão de Atendimento em uma Clínica.
 *
 * Projeto da disciplina Algoritmos e Estruturas de Dados I (IFS).
 * Inicializa as estruturas, os serviços e o menu principal da aplicação (RF28).
 */
public class Main {

    private Main() {
    }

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
        RelogioSimulado relogio = new RelogioSimulado(LocalDateTime.now().withSecond(0).withNano(0));
        AutenticacaoService autenticacaoService = new AutenticacaoService();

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
                atendimentoService,
                relogio);

        Scanner scanner = new Scanner(System.in);

        // Serviços temporários sem auditoria para que os dados iniciais não ocupem a pilha de desfazer.
        EspecialidadeService seedEspecialidade = new EspecialidadeService(especialidades);
        ProfissionalService seedProfissional = new ProfissionalService(profissionais, especialidades);
        PacienteService seedPaciente = new PacienteService(pacientes);
        AgendamentoService seedAgendamento = new AgendamentoService(agendamentos, geradorCodigo, relogio);

        carregarDadosDemonstracao(
                seedEspecialidade,
                seedProfissional,
                seedPaciente,
                seedAgendamento,
                geradorCodigo,
                relogio);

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
                relogio,
                autenticacaoService);

        System.out.println("\nSistema iniciado com sucesso (dados de demonstração carregados)!");
        executarSessaoAutenticada(
                scanner,
                relogio,
                autenticacaoService,
                menuPaciente,
                menuProfissional,
                menuEspecialidade,
                menuAgendamento,
                menuAtendimento);

        System.out.println("\nSistema encerrado.");
        scanner.close();
    }

    private static void carregarDadosDemonstracao(
            EspecialidadeService especialidadeService,
            ProfissionalService profissionalService,
            PacienteService pacienteService,
            AgendamentoService agendamentoService,
            GeradorCodigo geradorCodigo,
            RelogioSimulado relogio) {
        Especialidade cardio = especialidadeService.cadastrarEspecialidade(
                geradorCodigo.gerarProximo("ESP"),
                "Cardiologia",
                "Consultas e acompanhamento cardiológico");
        especialidadeService.cadastrarEspecialidade(
                geradorCodigo.gerarProximo("ESP"),
                "Pediatria",
                "Atendimento clínico infantil");

        Profissional drJoao = profissionalService.cadastrarProfissional(
                geradorCodigo.gerarProximo("PRO"),
                "Dr. João Silva",
                cardio.getCodigo());
        profissionalService.cadastrarProfissional(
                geradorCodigo.gerarProximo("PRO"),
                "Dra. Maria Costa",
                "ESP-002");

        Paciente ana = pacienteService.cadastrarPaciente(
                geradorCodigo.gerarProximo("PAC"),
                "Ana Lima",
                LocalDate.of(1990, 5, 10),
                "79999990001",
                "Carlos Lima (79999991111)");
        pacienteService.cadastrarPaciente(
                geradorCodigo.gerarProximo("PAC"),
                "Bruno Souza",
                LocalDate.of(1985, 3, 20),
                "79999990002",
                null);
        pacienteService.cadastrarPaciente(
                geradorCodigo.gerarProximo("PAC"),
                "Carla Dias",
                LocalDate.of(1995, 8, 15),
                "79999990003",
                null);

        agendamentoService.agendar(
                ana,
                drJoao,
                cardio,
                relogio.agora().plusHours(1));
    }

    private static void executarSessaoAutenticada(
            Scanner scanner,
            RelogioSimulado relogio,
            AutenticacaoService autenticacaoService,
            MenuPaciente menuPaciente,
            MenuProfissional menuProfissional,
            MenuEspecialidade menuEspecialidade,
            MenuAgendamento menuAgendamento,
            MenuAtendimentoConsole menuAtendimento) {
        boolean executando = true;
        while (executando) {
            if (autenticacaoService.getUsuarioLogado().isEmpty()) {
                boolean logado = realizarLoginConsole(scanner, autenticacaoService);
                if (!logado) {
                    executando = false;
                    continue;
                }
            }

            executando = exibirMenuPrincipal(
                    scanner,
                    relogio,
                    autenticacaoService,
                    menuPaciente,
                    menuProfissional,
                    menuEspecialidade,
                    menuAgendamento,
                    menuAtendimento);
        }
    }

    private static boolean realizarLoginConsole(Scanner scanner, AutenticacaoService autenticacaoService) {
        while (true) {
            System.out.println("\n============================================================");
            System.out.println("  LOGIN DO SISTEMA (Perfis: recepcao / coordenacao | senha: 1234)");
            System.out.println("  Digite 'sair' no login para encerrar a aplicação.");
            System.out.println("============================================================");
            System.out.print("Login: ");
            String login = scanner.nextLine().trim();
            if (login.equalsIgnoreCase("sair")) {
                return false;
            }
            System.out.print("Senha: ");
            String senha = scanner.nextLine().trim();

            try {
                Usuario usuario = autenticacaoService.autenticar(login, senha);
                System.out.println("Bem-vindo(a), " + usuario + "!");
                return true;
            } catch (RegraNegocioException erro) {
                System.out.println("Falha na autenticação: " + erro.getMessage());
            }
        }
    }

    private static boolean exibirMenuPrincipal(
            Scanner scanner,
            RelogioSimulado relogio,
            AutenticacaoService autenticacaoService,
            MenuPaciente menuPaciente,
            MenuProfissional menuProfissional,
            MenuEspecialidade menuEspecialidade,
            MenuAgendamento menuAgendamento,
            MenuAtendimentoConsole menuAtendimento) {
        int opcao = -1;
        while (opcao != 0) {
            String perfilAtual = autenticacaoService.getUsuarioLogado()
                    .map(Usuario::toString)
                    .orElse("Sem sessão");
            System.out.println("\n============================================================");
            System.out.println("  MENU PRINCIPAL | " + relogio.formatarAgora());
            System.out.println("  Usuário: " + perfilAtual);
            System.out.println("============================================================");
            System.out.println("1 - Pacientes (Cadastro, consulta, listagem, inativação)");
            System.out.println("2 - Profissionais (Cadastro, disponibilidade, especialidade)");
            System.out.println("3 - Especialidades (Cadastro e gerenciamento)");
            System.out.println("4 - Agendamentos (Consultas, agenda, reagendamento, cancelamento)");
            System.out.println("5 - Atendimento, Filas, Histórico e Relatórios");
            System.out.println("6 - Trocar usuário (Logout)");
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
                case 6:
                    autenticacaoService.encerrarSessao();
                    System.out.println("Sessão encerrada.");
                    return true;
                case 0:
                    return false;
                default:
                    System.out.println("Opção inválida. Escolha um número do menu.");
            }
        }
        return false;
    }
}
