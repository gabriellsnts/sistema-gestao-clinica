package ui;

import exception.RegraNegocioException;
import model.Especialidade;
import model.Profissional;
import service.EspecialidadeService;
import service.ProfissionalService;
import util.GeradorCodigo;

import java.util.List;
import java.util.Scanner;

/**
 * Menu de console para o gerenciamento de profissionais e associação com especialidades (RF06 e RF07).
 */
public class MenuProfissional {

    private final ProfissionalService profissionalService;
    private final EspecialidadeService especialidadeService;
    private final MenuEspecialidade menuEspecialidade;
    private final GeradorCodigo geradorCodigo;
    private final Scanner scanner;

    /**
     * Inicializa o menu de profissionais.
     *
     * @param profissionalService  serviço de profissionais
     * @param especialidadeService serviço de especialidades
     * @param menuEspecialidade    submenu de especialidades
     * @param geradorCodigo        gerador de códigos
     * @param scanner              leitor de entradas do usuário
     */
    public MenuProfissional(
            ProfissionalService profissionalService,
            EspecialidadeService especialidadeService,
            MenuEspecialidade menuEspecialidade,
            GeradorCodigo geradorCodigo,
            Scanner scanner) {
        if (profissionalService == null || especialidadeService == null
                || menuEspecialidade == null || geradorCodigo == null || scanner == null) {
            throw new IllegalArgumentException("As dependências do MenuProfissional são obrigatórias.");
        }
        this.profissionalService = profissionalService;
        this.especialidadeService = especialidadeService;
        this.menuEspecialidade = menuEspecialidade;
        this.geradorCodigo = geradorCodigo;
        this.scanner = scanner;
    }

    /**
     * Exibe o menu de profissionais até o usuário escolher voltar.
     */
    public void exibir() {
        int opcao = -1;
        while (opcao != 0) {
            System.out.println("\n===== MENU DE PROFISSIONAIS E ESPECIALIDADES =====");
            System.out.println("1 - Cadastrar profissional (RF06)");
            System.out.println("2 - Associar/alterar especialidade de profissional (RF07)");
            System.out.println("3 - Alterar disponibilidade do profissional (RF06)");
            System.out.println("4 - Consultar profissional por código");
            System.out.println("5 - Pesquisar profissionais por nome");
            System.out.println("6 - Listar todos os profissionais");
            System.out.println("7 - Listar profissionais por especialidade");
            System.out.println("8 - Gerenciar especialidades (RF07)");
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
                associarEspecialidade();
                break;
            case 3:
                alterarDisponibilidade();
                break;
            case 4:
                consultarPorCodigo();
                break;
            case 5:
                pesquisarPorNome();
                break;
            case 6:
                listarTodos();
                break;
            case 7:
                listarPorEspecialidade();
                break;
            case 8:
                menuEspecialidade.exibir();
                break;
            case 0:
                System.out.println("Voltando ao menu principal...");
                break;
            default:
                System.out.println("Opção inválida. Escolha um número do menu.");
        }
    }

    private void cadastrar() {
        System.out.println("\n--- CADASTRAR PROFISSIONAL ---");
        List<Especialidade> ativas = especialidadeService.listarAtivas();
        if (ativas.isEmpty()) {
            System.out.println("Cadastre ao menos uma especialidade ativa antes de cadastrar um profissional.");
            return;
        }

        System.out.println("Especialidades disponíveis:");
        ativas.forEach(e -> System.out.println("  " + e));

        System.out.print("Código único (ou Enter para gerar automático): ");
        String codigo = scanner.nextLine().trim();
        if (codigo.isEmpty()) {
            codigo = geradorCodigo.gerarProximo("PRO");
            System.out.println("Código gerado: " + codigo);
        } else {
            sincronizarCodigoManual("PRO", codigo);
        }

        System.out.print("Nome do profissional: ");
        String nome = scanner.nextLine();

        System.out.print("Código da especialidade: ");
        String codigoEsp = scanner.nextLine();

        System.out.print("Está disponível para atendimento? (S/N) [S]: ");
        String resp = scanner.nextLine().trim();
        boolean disponivel = resp.isEmpty() || resp.equalsIgnoreCase("S");

        Profissional profissional = profissionalService.cadastrarProfissional(
                codigo, nome, codigoEsp, disponivel);
        System.out.println("Profissional cadastrado com sucesso: " + profissional);
    }

    private void associarEspecialidade() {
        System.out.println("\n--- ASSOCIAR ESPECIALIDADE AO PROFISSIONAL ---");
        System.out.print("Código do profissional: ");
        String codigoProf = scanner.nextLine();

        List<Especialidade> ativas = especialidadeService.listarAtivas();
        if (ativas.isEmpty()) {
            System.out.println("Nenhuma especialidade ativa disponível.");
            return;
        }
        System.out.println("Especialidades ativas:");
        ativas.forEach(e -> System.out.println("  " + e));

        System.out.print("Código da especialidade a associar: ");
        String codigoEsp = scanner.nextLine();

        Profissional atualizado = profissionalService.associarEspecialidade(codigoProf, codigoEsp);
        System.out.println("Especialidade associada com sucesso: " + atualizado);
    }

    private void alterarDisponibilidade() {
        System.out.println("\n--- ALTERAR DISPONIBILIDADE ---");
        System.out.print("Código do profissional: ");
        String codigo = scanner.nextLine();

        Profissional atual = profissionalService.buscarPorCodigo(codigo);
        System.out.println("Situação atual: " + atual);
        System.out.print("Marcar como disponível? (S/N): ");
        String resp = scanner.nextLine().trim();
        if (!resp.equalsIgnoreCase("S") && !resp.equalsIgnoreCase("N")) {
            throw new IllegalArgumentException("Responda apenas com S ou N.");
        }
        boolean disponivel = resp.equalsIgnoreCase("S");

        Profissional atualizado = profissionalService.alterarDisponibilidade(atual.getCodigo(), disponivel);
        System.out.println("Disponibilidade atualizada: " + atualizado);
    }

    private void consultarPorCodigo() {
        System.out.print("Código do profissional: ");
        Profissional profissional = profissionalService.buscarPorCodigo(scanner.nextLine());
        System.out.println("  " + profissional);
    }

    private void pesquisarPorNome() {
        System.out.print("Nome ou trecho: ");
        List<Profissional> lista = profissionalService.pesquisarPorNome(scanner.nextLine());
        if (lista.isEmpty()) {
            System.out.println("Nenhum profissional encontrado.");
            return;
        }
        lista.forEach(p -> System.out.println("  " + p));
    }

    private void listarTodos() {
        List<Profissional> lista = profissionalService.listarTodos();
        if (lista.isEmpty()) {
            System.out.println("Nenhum profissional cadastrado.");
            return;
        }
        System.out.println("\n--- PROFISSIONAIS CADASTRADOS ---");
        lista.forEach(p -> System.out.println("  " + p));
    }

    private void listarPorEspecialidade() {
        System.out.print("Código da especialidade: ");
        List<Profissional> lista = profissionalService.listarPorEspecialidade(scanner.nextLine());
        if (lista.isEmpty()) {
            System.out.println("Nenhum profissional vinculado a esta especialidade.");
            return;
        }
        lista.forEach(p -> System.out.println("  " + p));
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

    private int lerInteiro() {
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException erro) {
            return -1;
        }
    }
}
