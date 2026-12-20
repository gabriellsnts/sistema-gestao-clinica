
package test;

import enums.StatusAgendamento;
import model.Paciente;
import model.Profissional;
import model.Especialidade;
import model.Agendamento;
import model.OperacaoHistorico;
import service.AgendamentoService;
import service.HistoricoService;
import structures.ListaDuplamenteEncadeada;
import structures.Pilha;
import ui.MenuAgendamento;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Testa as funcionalidades do menu de agendamentos,
 * incluindo o registro e o desfazer de operações.
 */
public class MenuAgendamentoTeste {

    public static void main(String[] args) {

        // Cria listas fictícias para representar os dados da clínica.
        List<Paciente> pacientes = new ArrayList<>();
        List<Profissional> profissionais = new ArrayList<>();
        List<Especialidade> especialidades = new ArrayList<>();

        // Cria uma especialidade para o profissional do teste.
        Especialidade cardio =
                new Especialidade("ESP-01", "Cardiologia", null);

        // Cria um paciente fictício.
        Paciente paciente = new Paciente(
                "PAC-001",
                "Maria Souza",
                LocalDate.of(1998, 5, 14),
                "(79) 99999-0001",
                null
        );

        // Cria um profissional vinculado à especialidade.
        Profissional profissional =
                new Profissional("PROF-01", "Dr. Carlos", cardio);

        // Adiciona os dados às listas.
        pacientes.add(paciente);
        profissionais.add(profissional);
        especialidades.add(cardio);

        // Cria a lista duplamente encadeada de agendamentos.
        ListaDuplamenteEncadeada<Agendamento> agendamentos =
                new ListaDuplamenteEncadeada<>();

        // Compartilha o gerador de códigos entre os serviços.
        GeradorCodigo geradorCodigo = new GeradorCodigo();

        // Utiliza o mesmo relógio simulado nos dois serviços.
        RelogioSimulado relogio = new RelogioSimulado(
                LocalDateTime.of(2026, 12, 18, 19, 0)
        );

        // Cria a pilha responsável pelo armazenamento do histórico.
        Pilha<OperacaoHistorico> pilhaHistorico = new Pilha<>();

        // Inicializa o serviço de histórico.
        HistoricoService historicoService = new HistoricoService(
                pilhaHistorico,
                geradorCodigo,
                relogio
        );

        // Inicializa o serviço de agendamento conectado ao histórico.
        AgendamentoService service = new AgendamentoService(
                agendamentos,
                geradorCodigo,
                relogio,
                historicoService
        );

        // Simula o usuario realizando um agendamento,
        // desfazendo a operação e listando os registros.
        String entradas =
                "1\n" +
                        "PAC-001\n" +
                        "PROF-01\n" +
                        "25/12/2026 09:00\n" +
                        "6\n" +
                        "S\n" +
                        "5\n" +
                        "0\n";

        // Cria um Scanner com as entradas simuladas.
        Scanner scanner = new Scanner(entradas);

        // Inicializa o menu com as dependências necessárias.
        MenuAgendamento menu = new MenuAgendamento(
                service,
                pacientes,
                profissionais,
                especialidades,
                scanner
        );

        // Executa o menu com as entradas simuladas.
        menu.exibir();

        // Verifica se o agendamento foi mantido na lista.
        if (service.listarTodos().size() != 1) {
            throw new AssertionError(
                    "O registro do agendamento não foi preservado."
            );
        }

        // Verifica se o agendamento recebeu o estado DESFEITO.
        Agendamento resultado = service.listarTodos().get(0);

        if (resultado.getStatus() != StatusAgendamento.DESFEITO) {
            throw new AssertionError(
                    "O desfazer do agendamento não foi realizado corretamente."
            );
        }

        // Verifica se a operação foi retirada da pilha após o desfazer.
        if (!historicoService.estaVazio()) {
            throw new AssertionError(
                    "A operação desfeita permaneceu no topo do histórico."
            );
        }

        System.out.println(
                "Teste aprovado: agendamento realizado, desfeito e preservado na lista!"
        );
    }
}
