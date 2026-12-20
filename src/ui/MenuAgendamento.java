
package ui;

import model.Agendamento;
import model.Especialidade;
import model.Paciente;
import model.Profissional;
import service.AgendamentoService;
import structures.ListaDuplamenteEncadeada;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/**
 * Menu responsável pela interação com o módulo de agendamentos.
 *
 * Disponibiliza funcionalidades de agendamento, consulta,
 * reagendamento, cancelamento, listagem e desfazer operações.
 */
public class MenuAgendamento {

    private final AgendamentoService service;
    private final List<Paciente> pacientes;
    private final List<Profissional> profissionais;
    private final List<Especialidade> especialidades;
    private final ListaDuplamenteEncadeada<Paciente> listaPacientes;
    private final ListaDuplamenteEncadeada<Profissional> listaProfissionais;
    private final Scanner scanner;

    // Formato utilizado para leitura de datas e horários.
    private final DateTimeFormatter formato =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /**
     * Inicializa o menu de agendamentos.
     *
     * @param service serviço responsável pelos agendamentos
     * @param pacientes lista de pacientes cadastrados
     * @param profissionais lista de profissionais cadastrados
     * @param especialidades lista de especialidades cadastradas
     * @param scanner leitor de entradas do usuário
     */
    public MenuAgendamento(
            AgendamentoService service,
            List<Paciente> pacientes,
            List<Profissional> profissionais,
            List<Especialidade> especialidades,
            Scanner scanner) {

        if (service == null || pacientes == null
                || profissionais == null || especialidades == null
                || scanner == null) {
            throw new IllegalArgumentException(
                    "As dependências do menu são obrigatórias.");
        }

        this.service = service;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.especialidades = especialidades;
        this.listaPacientes = null;
        this.listaProfissionais = null;
        this.scanner = scanner;
    }

    /**
     * Inicializa o menu de agendamentos integrado às listas duplamente encadeadas do sistema.
     *
     * @param service        serviço responsável pelos agendamentos
     * @param pacientes      lista duplamente encadeada de pacientes
     * @param profissionais  lista duplamente encadeada de profissionais
     * @param especialidades lista duplamente encadeada de especialidades
     * @param scanner        leitor de entradas do usuário
     */
    public MenuAgendamento(
            AgendamentoService service,
            ListaDuplamenteEncadeada<Paciente> pacientes,
            ListaDuplamenteEncadeada<Profissional> profissionais,
            ListaDuplamenteEncadeada<Especialidade> especialidades,
            Scanner scanner) {

        if (service == null || pacientes == null
                || profissionais == null || especialidades == null
                || scanner == null) {
            throw new IllegalArgumentException(
                    "As dependências do menu são obrigatórias.");
        }

        this.service = service;
        this.pacientes = null;
        this.profissionais = null;
        this.especialidades = null;
        this.listaPacientes = pacientes;
        this.listaProfissionais = profissionais;
        this.scanner = scanner;
    }

    /**
     * Exibe o menu principal de agendamentos e direciona
     * o usuário para a funcionalidade escolhida.
     */
    public void exibir() {
        int opcao;

        do {
            System.out.println("\n===== MENU DE AGENDAMENTOS =====");
            System.out.println("1 - Agendar consulta");
            System.out.println("2 - Consultar agenda");
            System.out.println("3 - Reagendar consulta");
            System.out.println("4 - Cancelar consulta");
            System.out.println("5 - Listar agendamentos");
            System.out.println("6 - Desfazer última operação");
            System.out.println("0 - Voltar");
            System.out.print("Escolha: ");

            opcao = lerInteiro();

            try {
                switch (opcao) {
                    case 1:
                        agendar();
                        break;
                    case 2:
                        consultarAgenda();
                        break;
                    case 3:
                        reagendar();
                        break;
                    case 4:
                        cancelar();
                        break;
                    case 5:
                        listarTodos();
                        break;
                    case 6:
                        desfazerUltimaOperacao();
                        break;
                    case 0:
                        System.out.println("Voltando...");
                        break;
                    default:
                        System.out.println("Opção inválida.");
                }
            } catch (RuntimeException erro) {
                System.out.println("Erro: " + erro.getMessage());
            }

        } while (opcao != 0);
    }

    /**
     * RF08 - Realiza o agendamento de uma consulta.
     *
     * Solicita os dados do paciente, profissional, data e horário,
     * encaminhando as informações ao serviço de agendamento.
     */
    private void agendar() {
        System.out.println("\n--- NOVO AGENDAMENTO ---");

        System.out.print("Código do paciente: ");
        Paciente paciente = buscarPaciente(scanner.nextLine());

        System.out.print("Código do profissional: ");
        Profissional profissional =
                buscarProfissional(scanner.nextLine());

        System.out.print("Data e horário (dd/MM/yyyy HH:mm): ");
        LocalDateTime dataHora;

        try {
            dataHora = LocalDateTime.parse(scanner.nextLine(), formato);
        } catch (DateTimeParseException erro) {
            throw new IllegalArgumentException(
                    "Data inválida! Digite no formato dd/MM/yyyy HH:mm.");
        }

        Agendamento agendamento = service.agendar(
                paciente,
                profissional,
                profissional.getEspecialidade(),
                dataHora
        );

        System.out.println("Agendamento realizado!");
        System.out.println(agendamento);
    }

    /**
     * RF10 - Consulta a agenda de um profissional em determinada data.
     *
     * Solicita o código do profissional e a data desejada,
     * exibindo os agendamentos encontrados.
     */
    private void consultarAgenda() {
        System.out.println("\n--- CONSULTAR AGENDA ---");

        System.out.print("Código do profissional: ");
        Profissional profissional =
                buscarProfissional(scanner.nextLine());

        System.out.print("Data (dd/MM/yyyy): ");
        LocalDate data;

        try {
            data = LocalDate.parse(
                    scanner.nextLine(),
                    DateTimeFormatter.ofPattern("dd/MM/yyyy")
            );
        } catch (DateTimeParseException erro) {
            throw new IllegalArgumentException(
                    "Data inválida! Digite no formato dd/MM/yyyy.");
        }

        List<Agendamento> agenda = service.consultarAgenda(
                profissional,
                profissional.getEspecialidade(),
                data
        );

        if (agenda.isEmpty()) {
            System.out.println("Nenhum agendamento encontrado.");
            return;
        }

        agenda.forEach(System.out::println);
    }

    /**
     * RF11 - Realiza o reagendamento de uma consulta.
     *
     * Solicita o código do agendamento, a nova data, o horário
     * e o motivo da alteração.
     */
    private void reagendar() {
        System.out.println("\n--- REAGENDAR CONSULTA ---");

        System.out.print("Código do agendamento: ");
        String codigo = scanner.nextLine();

        System.out.print("Nova data e horário (dd/MM/yyyy HH:mm): ");

        LocalDateTime novaDataHora;

        try {
            novaDataHora = LocalDateTime.parse(
                    scanner.nextLine(),
                    formato
            );
        } catch (DateTimeParseException erro) {
            throw new IllegalArgumentException(
                    "Data inválida! Digite no formato dd/MM/yyyy HH:mm.");
        }

        System.out.print("Motivo da alteração: ");
        String motivo = scanner.nextLine();

        Agendamento agendamento =
                service.reagendar(codigo, novaDataHora, motivo);

        System.out.println("Agendamento alterado!");
        System.out.println(agendamento);
    }

    /**
     * RF12 - Realiza o cancelamento de uma consulta.
     *
     * Solicita o código do agendamento e o motivo do cancelamento,
     * encaminhando as informações ao serviço responsável.
     */
    private void cancelar() {
        System.out.println("\n--- CANCELAR CONSULTA ---");

        System.out.print("Código do agendamento: ");
        String codigo = scanner.nextLine();

        System.out.print("Motivo do cancelamento: ");
        String motivo = scanner.nextLine();

        Agendamento agendamento = service.cancelar(codigo, motivo);

        System.out.println("Agendamento cancelado!");
        System.out.println(agendamento);
    }

    /**
     * Exibe todos os agendamentos cadastrados no sistema.
     *
     * Caso não existam registros, informa ao usuário.
     */
    private void listarTodos() {
        List<Agendamento> agendamentos = service.listarTodos();

        if (agendamentos.isEmpty()) {
            System.out.println("Não existem agendamentos.");
            return;
        }

        agendamentos.forEach(System.out::println);
    }

    /**
     * RF24 - Solicita confirmação antes de desfazer a última operação.
     *
     * Exibe os dados da operação mais recente e solicita autorização
     * ao usuário para executar a reversão.
     */
    private void desfazerUltimaOperacao() {

        // Consulta a operação mais recente registrada no histórico.
        var ultimaOperacao = service.consultarUltimaOperacao();
// Verifica se existe alguma operação disponível para desfazer.
        if (ultimaOperacao == null) {
            System.out.println("Não existem operações disponíveis para desfazer.");
            return;
        }
        System.out.println("\n--- DESFAZER ÚLTIMA OPERAÇÃO ---");
        System.out.println(ultimaOperacao);

        // Solicita confirmação do usuário antes de executar a reversão.
        System.out.print("Deseja realmente desfazer esta operação? (S/N): ");

        String resposta = scanner.nextLine().trim();

        // Verifica se o usuário autorizou o desfazer.
        boolean confirmar = resposta.equalsIgnoreCase("S");

        // Mantém o histórico inalterado caso não haja confirmação.
        if (!confirmar) {
            System.out.println("Operação de desfazer cancelada.");
            return;
        }

        // Executa a reversão da última operação confirmada.
        boolean desfeito = service.desfazerUltimaOperacao(true);

        if (desfeito) {
            System.out.println("Operação desfeita com sucesso!");
        }
    }

    /**
     * Localiza um paciente pelo código informado.
     *
     * @param codigo código de identificação do paciente
     * @return paciente encontrado
     * @throws IllegalArgumentException se o paciente não for encontrado
     */
    private Paciente buscarPaciente(String codigo) {
        String codigoNormalizado = codigo.trim();
        if (listaPacientes != null) {
            return listaPacientes.buscarPrimeiro(p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado))
                    .orElseThrow(() -> new IllegalArgumentException("Paciente não encontrado."));
        }
        return pacientes.stream()
                .filter(p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Paciente não encontrado."));
    }

    /**
     * Localiza um profissional pelo código informado.
     *
     * @param codigo código de identificação do profissional
     * @return profissional encontrado
     * @throws IllegalArgumentException se o profissional não for encontrado
     */
    private Profissional buscarProfissional(String codigo) {
        String codigoNormalizado = codigo.trim();
        if (listaProfissionais != null) {
            return listaProfissionais.buscarPrimeiro(p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado))
                    .orElseThrow(() -> new IllegalArgumentException("Profissional não encontrado."));
        }
        return profissionais.stream()
                .filter(p -> p.getCodigo().equalsIgnoreCase(codigoNormalizado))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Profissional não encontrado."));
    }

    /**
     * Lê uma opção numérica digitada pelo usuário.
     *
     * @return número informado ou -1 caso a entrada seja inválida
     */
    private int lerInteiro() {
        try {
            return Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException erro) {
            return -1;
        }
    }
}
