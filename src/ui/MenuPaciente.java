package ui;

import exception.RegraNegocioException;
import model.Paciente;
import service.PacienteService;
import structures.ListaDuplamenteEncadeada.NavegadorBidirecional;
import util.FormatadorDataHora;
import util.GeradorCodigo;

import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

/**
 * Menu de console para o gerenciamento de pacientes (RF01 a RF05).
 */
public class MenuPaciente {

    private final PacienteService pacienteService;
    private final GeradorCodigo geradorCodigo;
    private final Scanner scanner;

    /**
     * Inicializa o menu de pacientes.
     *
     * @param pacienteService serviço de cadastro de pacientes
     * @param geradorCodigo   gerador de códigos para sugestão automática opcional
     * @param scanner         leitor de entradas do usuário
     */
    public MenuPaciente(
            PacienteService pacienteService,
            GeradorCodigo geradorCodigo,
            Scanner scanner) {
        if (pacienteService == null || geradorCodigo == null || scanner == null) {
            throw new IllegalArgumentException("As dependências do MenuPaciente são obrigatórias.");
        }
        this.pacienteService = pacienteService;
        this.geradorCodigo = geradorCodigo;
        this.scanner = scanner;
    }

    /**
     * Exibe o menu de pacientes até o usuário escolher voltar.
     */
    public void exibir() {
        int opcao = -1;
        while (opcao != 0) {
            System.out.println("\n===== MENU DE PACIENTES =====");
            System.out.println("1 - Cadastrar paciente (RF01)");
            System.out.println("2 - Alterar dados do paciente (RF02)");
            System.out.println("3 - Consultar paciente por código (RF03)");
            System.out.println("4 - Pesquisar pacientes por nome (RF03)");
            System.out.println("5 - Listar pacientes (primeiro ao último) (RF04)");
            System.out.println("6 - Listar pacientes (último ao primeiro) (RF04)");
            System.out.println("7 - Navegar na lista nos dois sentidos (RF04)");
            System.out.println("8 - Inativar cadastro de paciente (RF05)");
            System.out.println("0 - Voltar");
            System.out.print("Escolha: ");

            opcao = lerInteiro();
            try {
                executarOpcao(opcao);
            } catch (RegraNegocioException | IllegalArgumentException erro) {
                System.out.println("Operação recusada: " + erro.getMessage());
            }
        }
    }

    private void executarOpcao(int opcao) {
        switch (opcao) {
            case 1:
                cadastrar();
                break;
            case 2:
                alterar();
                break;
            case 3:
                consultarPorCodigo();
                break;
            case 4:
                pesquisarPorNome();
                break;
            case 5:
                listar(true);
                break;
            case 6:
                listar(false);
                break;
            case 7:
                navegarBidirecional();
                break;
            case 8:
                inativar();
                break;
            case 0:
                System.out.println("Voltando ao menu principal...");
                break;
            default:
                System.out.println("Opção inválida. Escolha um número do menu.");
        }
    }

    private void cadastrar() {
        System.out.println("\n--- CADASTRAR PACIENTE ---");
        System.out.print("Código único (ou Enter para gerar automático): ");
        String codigo = scanner.nextLine().trim();
        if (codigo.isEmpty()) {
            codigo = geradorCodigo.gerarProximo("PAC");
            System.out.println("Código gerado: " + codigo);
        } else {
            sincronizarCodigoManual("PAC", codigo);
        }

        System.out.print("Nome completo: ");
        String nome = scanner.nextLine();

        System.out.print("Data de nascimento (dd/MM/aaaa): ");
        LocalDate dataNascimento = FormatadorDataHora.lerData(scanner.nextLine());

        System.out.print("Telefone fictício: ");
        String telefone = scanner.nextLine();

        System.out.print("Contato de emergência (opcional, Enter para omitir): ");
        String contatoEmergencia = scanner.nextLine();

        Paciente cadastrado = pacienteService.cadastrarPaciente(
                codigo, nome, dataNascimento, telefone, contatoEmergencia);
        System.out.println("Paciente cadastrado com sucesso!");
        exibirDetalhes(cadastrado);
    }

    private void alterar() {
        System.out.println("\n--- ALTERAR DADOS DO PACIENTE ---");
        System.out.print("Código do paciente: ");
        String codigo = scanner.nextLine();

        Paciente atual = pacienteService.buscarPorCodigo(codigo);
        System.out.println("Cadastro atual:");
        exibirDetalhes(atual);
        System.out.println("Informe os novos dados (Enter mantém o valor atual):");

        System.out.print("Nome [" + atual.getNome() + "]: ");
        String nome = lerComPadrao(atual.getNome());

        String dataAtual = FormatadorDataHora.formatarData(atual.getDataNascimento());
        System.out.print("Data de nascimento (dd/MM/aaaa) [" + dataAtual + "]: ");
        String textoData = scanner.nextLine().trim();
        LocalDate dataNascimento = textoData.isEmpty()
                ? atual.getDataNascimento()
                : FormatadorDataHora.lerData(textoData);

        System.out.print("Telefone [" + atual.getTelefone() + "]: ");
        String telefone = lerComPadrao(atual.getTelefone());

        String emergenciaAtual = atual.getContatoEmergencia() == null ? "-" : atual.getContatoEmergencia();
        System.out.print("Contato de emergência [" + emergenciaAtual + "] (digite '-' para limpar): ");
        String textoEmergencia = scanner.nextLine().trim();
        String contatoEmergencia;
        if (textoEmergencia.isEmpty()) {
            contatoEmergencia = atual.getContatoEmergencia();
        } else if ("-".equals(textoEmergencia)) {
            contatoEmergencia = null;
        } else {
            contatoEmergencia = textoEmergencia;
        }

        System.out.print("Motivo da alteração (opcional, Enter para omitir): ");
        String motivo = scanner.nextLine();

        Paciente atualizado = pacienteService.alterarDadosPaciente(
                atual.getCodigo(), nome, dataNascimento, telefone, contatoEmergencia, motivo);
        System.out.println("Dados cadastrais atualizados com sucesso!");
        exibirDetalhes(atualizado);
    }

    private void consultarPorCodigo() {
        System.out.println("\n--- CONSULTAR PACIENTE POR CÓDIGO ---");
        System.out.print("Código do paciente: ");
        Paciente paciente = pacienteService.buscarPorCodigo(scanner.nextLine());
        exibirDetalhes(paciente);
    }

    private void pesquisarPorNome() {
        System.out.println("\n--- PESQUISAR PACIENTES POR NOME ---");
        System.out.print("Nome ou trecho: ");
        List<Paciente> encontrados = pacienteService.pesquisarPorNome(scanner.nextLine());
        if (encontrados.isEmpty()) {
            System.out.println("Nenhum paciente encontrado para o termo informado.");
            return;
        }
        System.out.println("Encontrados " + encontrados.size() + " paciente(s):");
        for (Paciente paciente : encontrados) {
            exibirDetalhes(paciente);
        }
    }

    private void listar(boolean primeiroAoUltimo) {
        String titulo = primeiroAoUltimo
                ? "--- PACIENTES (ORDEM DE INCLUSÃO: PRIMEIRO AO ÚLTIMO) ---"
                : "--- PACIENTES (ORDEM INVERSA: ÚLTIMO AO PRIMEIRO) ---";
        System.out.println("\n" + titulo);

        List<Paciente> lista = primeiroAoUltimo
                ? pacienteService.listarDoPrimeiroAoUltimo()
                : pacienteService.listarDoUltimoAoPrimeiro();

        if (lista.isEmpty()) {
            System.out.println("Nenhum paciente cadastrado.");
            return;
        }
        for (int i = 0; i < lista.size(); i++) {
            System.out.println((i + 1) + ". " + lista.get(i)
                    + " | Nasc: " + FormatadorDataHora.formatarData(lista.get(i).getDataNascimento()));
        }
    }

    private void navegarBidirecional() {
        int total = pacienteService.quantidadeTotal();
        if (total == 0) {
            System.out.println("Nenhum paciente cadastrado para navegação.");
            return;
        }

        NavegadorBidirecional<Paciente> navegador = pacienteService.criarNavegadorDoInicio();
        boolean navegando = true;
        while (navegando) {
            Paciente atual = navegador.atual();
            int posicao = navegador.indiceAtual() + 1;

            System.out.println("\n--- NAVEGAÇÃO BIDIRECIONAL [" + posicao + "/" + total + "] ---");
            exibirDetalhes(atual);
            System.out.println("[P] Próximo | [A] Anterior | [I] Primeiro | [U] Último | [S] Sair");
            System.out.print("Comando: ");
            String comando = scanner.nextLine().trim().toUpperCase();

            switch (comando) {
                case "P":
                    if (navegador.temProximo()) {
                        navegador.avancar();
                    } else {
                        System.out.println("Você já está no último paciente da lista.");
                    }
                    break;
                case "A":
                    if (navegador.temAnterior()) {
                        navegador.voltar();
                    } else {
                        System.out.println("Você já está no primeiro paciente da lista.");
                    }
                    break;
                case "I":
                    navegador = pacienteService.criarNavegadorDoInicio();
                    break;
                case "U":
                    navegador = pacienteService.criarNavegadorDoFim();
                    break;
                case "S":
                    navegando = false;
                    break;
                default:
                    System.out.println("Comando inválido.");
            }
        }
    }

    private void inativar() {
        System.out.println("\n--- INATIVAR PACIENTE ---");
        System.out.print("Código do paciente: ");
        String codigo = scanner.nextLine();
        System.out.print("Motivo da inativação (opcional): ");
        String motivo = scanner.nextLine();

        Paciente inativado = pacienteService.inativarPaciente(codigo, motivo);
        System.out.println("Paciente inativado com sucesso (histórico preservado):");
        exibirDetalhes(inativado);
    }

    private void exibirDetalhes(Paciente paciente) {
        String emergencia = paciente.getContatoEmergencia() == null
                ? "Não informado"
                : paciente.getContatoEmergencia();
        System.out.println("  Código: " + paciente.getCodigo()
                + " | Nome: " + paciente.getNome()
                + " | Nasc: " + FormatadorDataHora.formatarData(paciente.getDataNascimento())
                + " | Tel: " + paciente.getTelefone()
                + " | Emergência: " + emergencia
                + " | Status: " + (paciente.isAtivo() ? "Ativo" : "Inativo"));
    }

    private void sincronizarCodigoManual(String prefixo, String codigo) {
        String esperado = prefixo.toUpperCase() + "-";
        String normalizado = codigo.trim().toUpperCase();
        if (normalizado.startsWith(esperado)) {
            try {
                int numero = Integer.parseInt(normalizado.substring(esperado.length()));
                if (numero > 0) {
                    geradorCodigo.sincronizarContador(prefixo, numero);
                }
            } catch (NumberFormatException ignorado) {
                // Código manual fora do padrão numérico não altera o contador automático.
            }
        }
    }

    private String lerComPadrao(String padrao) {
        String entrada = scanner.nextLine().trim();
        return entrada.isEmpty() ? padrao : entrada;
    }

    private int lerInteiro() {
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException erro) {
            return -1;
        }
    }
}
