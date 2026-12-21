package ui;

import enums.PerfilAcesso;
import enums.Prioridade;
import exception.RegraNegocioException;
import model.Atendimento;
import model.OperacaoHistorico;
import service.AtendimentoService;
import service.AtendimentoService.ItemFila;
import service.AutenticacaoService;
import service.HistoricoService;
import service.RelatorioService;
import service.RelatorioService.IndicadoresClinica;
import service.RelatorioService.RelatorioPeriodo;
import util.FormatadorDataHora;
import util.RelogioSimulado;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Interface de console para o fluxo de atendimento, filas, histórico/desfazer e relatórios (RF13–RF28).
 */
public class MenuAtendimentoConsole {

    private final Scanner scanner;
    private final AtendimentoService atendimentoService;
    private final HistoricoService historicoService;
    private final RelatorioService relatorioService;
    private final RelogioSimulado relogio;
    private final AutenticacaoService autenticacaoService;

    /**
     * Inicializa o menu sem controle de perfil de acesso (acesso livre).
     *
     * @param scanner            leitor compartilhado de console
     * @param atendimentoService serviço de atendimentos e filas
     * @param historicoService   serviço de pilha de histórico e desfazer
     * @param relatorioService   serviço de relatórios e indicadores
     * @param relogio            relógio simulado do sistema
     */
    public MenuAtendimentoConsole(
            Scanner scanner,
            AtendimentoService atendimentoService,
            HistoricoService historicoService,
            RelatorioService relatorioService,
            RelogioSimulado relogio) {
        this(scanner, atendimentoService, historicoService, relatorioService, relogio, null);
    }

    /**
     * Inicializa o menu com controle opcional de permissões por perfil.
     *
     * @param scanner             leitor compartilhado de console
     * @param atendimentoService  serviço de atendimentos e filas
     * @param historicoService    serviço de pilha de histórico e desfazer
     * @param relatorioService    serviço de relatórios e indicadores
     * @param relogio             relógio simulado do sistema
     * @param autenticacaoService serviço de autenticação (pode ser nulo)
     */
    public MenuAtendimentoConsole(
            Scanner scanner,
            AtendimentoService atendimentoService,
            HistoricoService historicoService,
            RelatorioService relatorioService,
            RelogioSimulado relogio,
            AutenticacaoService autenticacaoService) {
        if (scanner == null || atendimentoService == null || historicoService == null
                || relatorioService == null || relogio == null) {
            throw new IllegalArgumentException("As dependências do MenuAtendimentoConsole são obrigatórias.");
        }
        this.scanner = scanner;
        this.atendimentoService = atendimentoService;
        this.historicoService = historicoService;
        this.relatorioService = relatorioService;
        this.relogio = relogio;
        this.autenticacaoService = autenticacaoService;
    }

    /**
     * Exibe o loop interativo do módulo de atendimento, filas, histórico e relatórios.
     */
    public void exibirMenu() {
        int opcao = -1;
        while (opcao != 0) {
            System.out.println("\n============================================================");
            System.out.println("  ATENDIMENTO, FILAS, HISTÓRICO E RELATÓRIOS | " + relogio.formatarAgora());
            System.out.println("============================================================");
            System.out.println("1. Registrar chegada do paciente (RF13)");
            System.out.println("2. Realizar triagem e inserir na fila (RF14-RF15)");
            System.out.println("3. Exibir fila de espera por especialidade (RF17)");
            System.out.println("4. Chamar próximo paciente (RF18)");
            System.out.println("5. Registrar ausência na chamada (RF19)");
            System.out.println("6. Finalizar atendimento (RF20)");
            System.out.println("7. Consultar histórico de atendimentos de paciente (RF21)");
            System.out.println("8. Buscar atendimentos por período/profissional/especialidade (RF22)");
            System.out.println("9. Consultar pilha de operações (RF23)");
            System.out.println("10. Desfazer última operação reversível (RF24)");
            System.out.println("11. Relatório de consultas e ausências por período (RF25)");
            System.out.println("12. Indicadores da clínica (RF26)");
            System.out.println("13. Exportar relatório de período em CSV (RF27)");
            System.out.println("14. Avançar relógio simulado (minutos)");
            System.out.println("0. Voltar");
            System.out.print("Escolha uma opção: ");

            opcao = lerInteiroSeguro();
            try {
                executarOpcao(opcao);
            } catch (RegraNegocioException | IllegalArgumentException | IllegalStateException erro) {
                System.out.println("Operação recusada: " + erro.getMessage());
            }
        }
    }

    private void executarOpcao(int opcao) {
        switch (opcao) {
            case 1:
                fluxoRegistrarChegada();
                break;
            case 2:
                fluxoTriagem();
                break;
            case 3:
                fluxoExibirFila();
                break;
            case 4:
                fluxoChamarProximo();
                break;
            case 5:
                fluxoRegistrarAusencia();
                break;
            case 6:
                fluxoFinalizarAtendimento();
                break;
            case 7:
                fluxoHistoricoPaciente();
                break;
            case 8:
                fluxoBuscarAtendimentos();
                break;
            case 9:
                fluxoConsultarPilhaHistorico();
                break;
            case 10:
                fluxoDesfazerOperacao();
                break;
            case 11:
                exigirPerfilCoordenacao();
                fluxoRelatorioPeriodo();
                break;
            case 12:
                exigirPerfilCoordenacao();
                fluxoIndicadores();
                break;
            case 13:
                exigirPerfilCoordenacao();
                fluxoExportarCsv();
                break;
            case 14:
                fluxoAvancarRelogio();
                break;
            case 0:
                System.out.println("Retornando...");
                break;
            default:
                System.out.println("Opção inválida. Tente novamente.");
                break;
        }
    }

    private void fluxoRegistrarChegada() {
        String codPaciente = lerTexto("Código do paciente: ");
        String codEspecialidade = lerTexto("Código da especialidade: ");
        String codAgendamento = lerTextoOpcional("Código do agendamento (Enter para não agendado): ");

        Atendimento atendimento = atendimentoService.registrarChegada(codPaciente, codEspecialidade, codAgendamento);
        System.out.println("Chegada registrada com sucesso: " + atendimento);
    }

    private void fluxoTriagem() {
        String codAtendimento = lerTexto("Código do atendimento: ");
        System.out.println("Prioridade: 1-Alta | 2-Média | 3-Baixa");
        System.out.print("Escolha a prioridade: ");
        int escolha = lerInteiroSeguro();
        Prioridade prioridade;
        if (escolha == 1) {
            prioridade = Prioridade.ALTA;
        } else if (escolha == 2) {
            prioridade = Prioridade.MEDIA;
        } else if (escolha == 3) {
            prioridade = Prioridade.BAIXA;
        } else {
            throw new IllegalArgumentException("Opção de prioridade inválida.");
        }

        Atendimento atualizado = atendimentoService.realizarTriagemEEnfileirar(codAtendimento, prioridade);
        System.out.println("Triagem registrada e paciente inserido na fila: " + atualizado);
    }

    private void fluxoExibirFila() {
        String codEspecialidade = lerTexto("Código da especialidade: ");
        List<ItemFila> fila = atendimentoService.consultarFilaPorEspecialidade(codEspecialidade);
        if (fila.isEmpty()) {
            System.out.println("A fila desta especialidade está vazia.");
            return;
        }
        System.out.println("--- Fila de Espera ---");
        for (ItemFila item : fila) {
            Atendimento a = item.getAtendimento();
            System.out.println(item.getPosicao() + "º | " + a.getCodigo()
                    + " | Paciente: " + a.getPaciente().getNome()
                    + " | Chegada: " + FormatadorDataHora.formatarDataHora(a.getDataHoraChegada())
                    + " | Prioridade: " + a.getPrioridade().getDescricao()
                    + " | Especialidade: " + a.getEspecialidade().getNome());
        }
    }

    private void fluxoChamarProximo() {
        String codEspecialidade = lerTexto("Código da especialidade: ");
        String codProfissional = lerTexto("Código do profissional que vai atender: ");
        Atendimento chamado = atendimentoService.chamarProximoPaciente(codEspecialidade, codProfissional);
        System.out.println("Paciente chamado: " + chamado.getPaciente().getNome()
                + " | Atendimento: " + chamado.getCodigo()
                + " | Profissional: " + chamado.getProfissional().getNome());
    }

    private void fluxoRegistrarAusencia() {
        String codAtendimento = lerTexto("Código do atendimento: ");
        Atendimento atualizado = atendimentoService.registrarAusencia(codAtendimento);
        System.out.println("Ausência registrada. Novo status: " + atualizado.getStatus().getDescricao()
                + " (Total de ausências: " + atualizado.getQuantidadeAusencias() + ")");
    }

    private void fluxoFinalizarAtendimento() {
        String codAtendimento = lerTexto("Código do atendimento: ");
        String observacao = lerTexto("Observação administrativa de encerramento: ");
        Atendimento finalizado = atendimentoService.finalizarAtendimento(codAtendimento, observacao);
        System.out.println("Atendimento finalizado: " + finalizado.getCodigo()
                + " | Término: " + FormatadorDataHora.formatarDataHora(finalizado.getDataHoraTermino()));
    }

    private void fluxoHistoricoPaciente() {
        String codPaciente = lerTexto("Código do paciente: ");
        List<Atendimento> historico = atendimentoService.consultarHistoricoPaciente(codPaciente);
        if (historico.isEmpty()) {
            System.out.println("Nenhum atendimento registrado para este paciente.");
            return;
        }
        System.out.println("--- Histórico de Atendimentos ---");
        for (Atendimento a : historico) {
            System.out.println(a);
        }
    }

    private void fluxoBuscarAtendimentos() {
        String inicioTxt = lerTextoOpcional("Data inicial (dd/MM/aaaa, Enter para ignorar): ");
        String fimTxt = lerTextoOpcional("Data final (dd/MM/aaaa, Enter para ignorar): ");
        String codProf = lerTextoOpcional("Código do profissional (Enter para todos): ");
        String codEsp = lerTextoOpcional("Código da especialidade (Enter para todas): ");

        LocalDate inicio = inicioTxt == null ? null : FormatadorDataHora.lerData(inicioTxt);
        LocalDate fim = fimTxt == null ? null : FormatadorDataHora.lerData(fimTxt);

        List<Atendimento> resultados = atendimentoService.buscarAtendimentos(inicio, fim, codProf, codEsp);
        if (resultados.isEmpty()) {
            System.out.println("Nenhum atendimento encontrado para os filtros informados.");
            return;
        }
        for (Atendimento a : resultados) {
            System.out.println(a);
        }
    }

    private void fluxoConsultarPilhaHistorico() {
        List<OperacaoHistorico> operacoes = historicoService.listarHistorico();
        if (operacoes.isEmpty()) {
            System.out.println("Nenhuma operação registrada na pilha de histórico.");
            return;
        }
        String codigoTopo = historicoService.consultarUltimaOperacaoOpcional()
                .map(OperacaoHistorico::getCodigo)
                .orElse(null);

        System.out.println("--- Histórico de Operações (mais recente primeiro) ---");
        for (OperacaoHistorico op : operacoes) {
            StringBuilder linha = new StringBuilder(op.toString());
            if (op.getCodigo().equals(codigoTopo)) {
                linha.append(" [TOPO DA PILHA]");
            }
            if (historicoService.foiDesfeita(op.getCodigo())) {
                linha.append(" [DESFEITA]");
            }
            System.out.println(linha);
        }
    }

    private void fluxoDesfazerOperacao() {
        Optional<OperacaoHistorico> ultima = historicoService.consultarUltimaOperacaoOpcional();
        if (ultima.isEmpty()) {
            System.out.println("Não há operações registradas para desfazer.");
            return;
        }
        OperacaoHistorico op = ultima.get();
        System.out.println("Operação no topo: " + op);
        if (!op.isReversivel()) {
            System.out.println("Esta operação é irreversível e não pode ser desfeita.");
            return;
        }
        String confirmacao = lerTexto("Deseja realmente desfazer esta operação? (S/N): ");
        if (!confirmacao.equalsIgnoreCase("S")) {
            System.out.println("Desfazer cancelado pelo usuário.");
            return;
        }
        OperacaoHistorico desfeita = historicoService.desfazerUltimaOperacao();
        System.out.println("Operação desfeita com sucesso: " + desfeita.getCodigo());
    }

    private void fluxoRelatorioPeriodo() {
        LocalDate inicio = FormatadorDataHora.lerData(lerTexto("Data inicial (dd/MM/aaaa): "));
        LocalDate fim = FormatadorDataHora.lerData(lerTexto("Data final (dd/MM/aaaa): "));
        RelatorioPeriodo relatorio = relatorioService.gerarRelatorioPeriodo(inicio, fim);
        System.out.println(relatorio.formatarTexto());
    }

    private void fluxoIndicadores() {
        IndicadoresClinica indicadores = relatorioService.gerarIndicadores();
        System.out.println(indicadores.formatarTexto());
    }

    private void fluxoExportarCsv() {
        LocalDate inicio = FormatadorDataHora.lerData(lerTexto("Data inicial (dd/MM/aaaa): "));
        LocalDate fim = FormatadorDataHora.lerData(lerTexto("Data final (dd/MM/aaaa): "));
        String caminho = lerTexto("Caminho do arquivo CSV (ex.: relatorio.csv): ");
        Path salvo = relatorioService.exportarRelatorioPeriodoCsv(inicio, fim, Path.of(caminho));
        System.out.println("Relatório exportado com sucesso para: " + salvo.toAbsolutePath());
    }

    private void fluxoAvancarRelogio() {
        System.out.print("Quantos minutos deseja avançar no relógio simulado? ");
        int minutos = lerInteiroSeguro();
        relogio.avancarMinutos(minutos);
        System.out.println("Relógio atualizado para: " + relogio.formatarAgora());
    }

    private void exigirPerfilCoordenacao() {
        if (autenticacaoService != null) {
            autenticacaoService.exigirPermissao(PerfilAcesso.COORDENACAO);
        }
    }

    private String lerTexto(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private String lerTextoOpcional(String prompt) {
        System.out.print(prompt);
        String valor = scanner.nextLine().trim();
        return valor.isEmpty() ? null : valor;
    }

    private int lerInteiroSeguro() {
        String entrada = scanner.nextLine().trim();
        try {
            return Integer.parseInt(entrada);
        } catch (NumberFormatException erro) {
            return -1;
        }
    }
}
