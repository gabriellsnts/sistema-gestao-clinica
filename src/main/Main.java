
package main;

import model.Agendamento;
import model.Especialidade;
import model.OperacaoHistorico;
import model.Paciente;
import model.Profissional;

import service.AgendamentoService;
import service.HistoricoService;

import structures.ListaDuplamenteEncadeada;
import structures.Pilha;

import ui.MenuAgendamento;

import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Ponto de entrada do Sistema Integrado de Gestão de Atendimento em uma Clínica.
 *
 * Projeto da disciplina Algoritmos e Estruturas de Dados I (IFS).
 * Inicializa as estruturas, os serviços e o menu da aplicação.
 */
public class Main {

    /**
     * Método principal que inicia a execução da aplicação em modo console.
     *
     * @param args argumentos de linha de comando
     */
    public static void main(String[] args) {

        // Exibe o cabeçalho do sistema.
        System.out.println("============================================================");
        System.out.println("  Sistema Integrado de Gestão de Atendimento em uma Clínica ");
        System.out.println("============================================================");

        // Inicializa as estruturas de dados compartilhadas.
        ListaDuplamenteEncadeada<Agendamento> agendamentos =
                new ListaDuplamenteEncadeada<>();

        Pilha<OperacaoHistorico> pilhaHistorico =
                new Pilha<>();

        // Inicializa os componentes de apoio.
        GeradorCodigo geradorCodigo = new GeradorCodigo();

        RelogioSimulado relogio = new RelogioSimulado(
                LocalDateTime.now()
        );

        // Inicializa o serviço de histórico.
        HistoricoService historicoService = new HistoricoService(
                pilhaHistorico,
                geradorCodigo,
                relogio
        );

        // Inicializa o serviço de agendamentos.
        AgendamentoService agendamentoService = new AgendamentoService(
                agendamentos,
                geradorCodigo,
                relogio,
                historicoService
        );

        // Cria as listas compartilhadas de cadastros.
        List<Paciente> pacientes = new ArrayList<>();
        List<Profissional> profissionais = new ArrayList<>();
        List<Especialidade> especialidades = new ArrayList<>();

        // Inicializa o leitor de entradas do usuário.
        Scanner scanner = new Scanner(System.in);

        // Inicializa o menu de agendamentos.
        MenuAgendamento menuAgendamento = new MenuAgendamento(
                agendamentoService,
                pacientes,
                profissionais,
                especialidades,
                scanner
        );

        System.out.println("\nSistema iniciado com sucesso!");

        // Exibe o menu de agendamentos.
        menuAgendamento.exibir();

        System.out.println("\nSistema encerrado.");

        scanner.close();
    }
}
