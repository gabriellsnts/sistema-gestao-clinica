package ui;

import exception.RegraNegocioException;
import model.Especialidade;
import service.EspecialidadeService;
import util.GeradorCodigo;

import java.util.List;
import java.util.Scanner;

/**
 * Menu de console para gerenciamento de especialidades da clínica (RF07).
 */
public class MenuEspecialidade {

    private final EspecialidadeService especialidadeService;
    private final GeradorCodigo geradorCodigo;
    private final Scanner scanner;

    /**
     * Inicializa o menu de especialidades.
     *
     * @param especialidadeService serviço de especialidades
     * @param geradorCodigo        gerador de códigos para sugestão automática
     * @param scanner              leitor de entradas do usuário
     */
    public MenuEspecialidade(
            EspecialidadeService especialidadeService,
            GeradorCodigo geradorCodigo,
            Scanner scanner) {
        if (especialidadeService == null || geradorCodigo == null || scanner == null) {
            throw new IllegalArgumentException("As dependências do MenuEspecialidade são obrigatórias.");
        }
        this.especialidadeService = especialidadeService;
        this.geradorCodigo = geradorCodigo;
        this.scanner = scanner;
    }

    /**
     * Exibe o menu de especialidades até o usuário escolher voltar.
     */
    public void exibir() {
        int opcao = -1;
        while (opcao != 0) {
            System.out.println("\n===== MENU DE ESPECIALIDADES =====");
            System.out.println("1 - Cadastrar especialidade (RF07)");
            System.out.println("2 - Consultar especialidade por código");
            System.out.println("3 - Pesquisar especialidades por nome");
            System.out.println("4 - Listar todas as especialidades");
            System.out.println("5 - Atualizar especialidade");
            System.out.println("6 - Inativar especialidade");
            System.out.println("7 - Reativar especialidade");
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
                consultarPorCodigo();
                break;
            case 3:
                pesquisarPorNome();
                break;
            case 4:
                listarTodas();
                break;
            case 5:
                atualizar();
                break;
            case 6:
                inativar();
                break;
            case 7:
                reativar();
                break;
            case 0:
                System.out.println("Voltando...");
                break;
            default:
                System.out.println("Opção inválida. Escolha um número do menu.");
        }
    }

    private void cadastrar() {
        System.out.println("\n--- CADASTRAR ESPECIALIDADE ---");
        System.out.print("Código único (ou Enter para gerar automático): ");
        String codigo = scanner.nextLine().trim();
        if (codigo.isEmpty()) {
            codigo = geradorCodigo.gerarProximo("ESP");
            System.out.println("Código gerado: " + codigo);
        } else {
            sincronizarCodigoManual("ESP", codigo);
        }

        System.out.print("Nome da especialidade: ");
        String nome = scanner.nextLine();

        System.out.print("Descrição (opcional): ");
        String descricao = scanner.nextLine();

        Especialidade especialidade = especialidadeService.cadastrarEspecialidade(codigo, nome, descricao);
        System.out.println("Especialidade cadastrada com sucesso: " + especialidade);
    }

    private void consultarPorCodigo() {
        System.out.print("Código da especialidade: ");
        Especialidade esp = especialidadeService.buscarPorCodigo(scanner.nextLine());
        exibirDetalhes(esp);
    }

    private void pesquisarPorNome() {
        System.out.print("Nome ou trecho: ");
        List<Especialidade> lista = especialidadeService.pesquisarPorNome(scanner.nextLine());
        if (lista.isEmpty()) {
            System.out.println("Nenhuma especialidade encontrada.");
            return;
        }
        lista.forEach(this::exibirDetalhes);
    }

    private void listarTodas() {
        List<Especialidade> lista = especialidadeService.listarTodas();
        if (lista.isEmpty()) {
            System.out.println("Nenhuma especialidade cadastrada.");
            return;
        }
        System.out.println("\n--- ESPECIALIDADES CADASTRADAS ---");
        lista.forEach(this::exibirDetalhes);
    }

    private void atualizar() {
        System.out.print("Código da especialidade: ");
        Especialidade atual = especialidadeService.buscarPorCodigo(scanner.nextLine());

        System.out.print("Novo nome [" + atual.getNome() + "]: ");
        String nome = scanner.nextLine().trim();
        if (nome.isEmpty()) {
            nome = atual.getNome();
        }

        String descAtual = atual.getDescricao() == null ? "-" : atual.getDescricao();
        System.out.print("Nova descrição [" + descAtual + "] (digite '-' para limpar): ");
        String desc = scanner.nextLine().trim();
        String novaDescricao;
        if (desc.isEmpty()) {
            novaDescricao = atual.getDescricao();
        } else if ("-".equals(desc)) {
            novaDescricao = null;
        } else {
            novaDescricao = desc;
        }

        Especialidade atualizada = especialidadeService.atualizarEspecialidade(
                atual.getCodigo(), nome, novaDescricao);
        System.out.println("Especialidade atualizada: " + atualizada);
    }

    private void inativar() {
        System.out.print("Código da especialidade a inativar: ");
        Especialidade inativada = especialidadeService.inativarEspecialidade(scanner.nextLine());
        System.out.println("Especialidade inativada: " + inativada);
    }

    private void reativar() {
        System.out.print("Código da especialidade a reativar: ");
        Especialidade reativada = especialidadeService.reativarEspecialidade(scanner.nextLine());
        System.out.println("Especialidade reativada: " + reativada);
    }

    private void exibirDetalhes(Especialidade esp) {
        String desc = esp.getDescricao() == null ? "-" : esp.getDescricao();
        System.out.println("  " + esp + " | Descrição: " + desc);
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
