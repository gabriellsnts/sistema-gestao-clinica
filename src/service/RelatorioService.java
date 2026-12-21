package service;

import enums.StatusAgendamento;
import enums.StatusAtendimento;
import exception.RegraNegocioException;
import model.Agendamento;
import model.Atendimento;
import model.Especialidade;
import model.Paciente;
import structures.ListaDuplamenteEncadeada;
import util.FormatadorDataHora;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;

/**
 * Serviço responsável pela geração de relatórios gerenciais por período (RF25),
 * indicadores operacionais da clínica (RF26) e exportação em CSV (RF27).
 */
public class RelatorioService {

    private final ListaDuplamenteEncadeada<Paciente> pacientes;
    private final ListaDuplamenteEncadeada<Especialidade> especialidades;
    private final ListaDuplamenteEncadeada<Agendamento> agendamentos;
    private final AtendimentoService atendimentoService;

    public RelatorioService(
            ListaDuplamenteEncadeada<Paciente> pacientes,
            ListaDuplamenteEncadeada<Especialidade> especialidades,
            ListaDuplamenteEncadeada<Agendamento> agendamentos,
            AtendimentoService atendimentoService) {
        if (pacientes == null || especialidades == null || agendamentos == null || atendimentoService == null) {
            throw new IllegalArgumentException("As dependências do RelatorioService são obrigatórias.");
        }
        this.pacientes = pacientes;
        this.especialidades = especialidades;
        this.agendamentos = agendamentos;
        this.atendimentoService = atendimentoService;
    }

    /**
     * RF25 - Gera o relatório de consultas agendadas, realizadas, canceladas e pacientes ausentes no período.
     */
    public RelatorioPeriodo gerarRelatorioPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio == null || dataFim == null) {
            throw new RegraNegocioException("As datas inicial e final do relatório são obrigatórias.");
        }
        if (dataFim.isBefore(dataInicio)) {
            throw new RegraNegocioException("A data final do relatório não pode ser anterior à data inicial.");
        }

        List<Agendamento> agendadas = new ArrayList<>();
        List<Agendamento> realizadas = new ArrayList<>();
        List<Agendamento> canceladas = new ArrayList<>();

        for (Agendamento agendamento : agendamentos.listarDoPrimeiroAoUltimo()) {
            LocalDate data = agendamento.getDataHora().toLocalDate();
            if (data.isBefore(dataInicio) || data.isAfter(dataFim)) {
                continue;
            }
            if (agendamento.getStatus() == StatusAgendamento.AGENDADO) {
                agendadas.add(agendamento);
            } else if (agendamento.getStatus() == StatusAgendamento.CONCLUIDO) {
                realizadas.add(agendamento);
            } else if (agendamento.getStatus() == StatusAgendamento.CANCELADO) {
                canceladas.add(agendamento);
            }
        }

        List<Atendimento> ausentes = new ArrayList<>();
        for (Atendimento atendimento : atendimentoService.listarTodosAtendimentos()) {
            LocalDate data = atendimento.getDataHoraChegada().toLocalDate();
            if (data.isBefore(dataInicio) || data.isAfter(dataFim)) {
                continue;
            }
            if (atendimento.getStatus() == StatusAtendimento.AUSENTE) {
                ausentes.add(atendimento);
            }
        }

        return new RelatorioPeriodo(dataInicio, dataFim, agendadas, realizadas, canceladas, ausentes);
    }

    /**
     * RF26 - Calcula os indicadores atuais de pacientes, atendimentos por especialidade, filas e espera média.
     */
    public IndicadoresClinica gerarIndicadores() {
        int totalPacientes = pacientes.tamanho();
        int totalAtivos = 0;
        for (Paciente paciente : pacientes.listarDoPrimeiroAoUltimo()) {
            if (paciente.isAtivo()) {
                totalAtivos++;
            }
        }

        Map<String, Integer> atendimentosPorEspecialidade = new LinkedHashMap<>();
        Map<String, Integer> filaPorEspecialidade = new LinkedHashMap<>();

        for (Especialidade especialidade : especialidades.listarDoPrimeiroAoUltimo()) {
            atendimentosPorEspecialidade.put(especialidade.getNome(), 0);
            filaPorEspecialidade.put(
                    especialidade.getNome(),
                    atendimentoService.contarPacientesNaFila(especialidade.getCodigo()));
        }

        long somaEsperaMinutos = 0;
        int totalComChamada = 0;

        for (Atendimento atendimento : atendimentoService.listarTodosAtendimentos()) {
            String nomeEsp = atendimento.getEspecialidade().getNome();
            atendimentosPorEspecialidade.put(nomeEsp, atendimentosPorEspecialidade.getOrDefault(nomeEsp, 0) + 1);

            OptionalLong espera = atendimento.calcularTempoEsperaMinutos();
            if (espera.isPresent()) {
                somaEsperaMinutos += espera.getAsLong();
                totalComChamada++;
            }
        }

        double tempoMedioEspera = totalComChamada == 0 ? 0.0 : (double) somaEsperaMinutos / totalComChamada;

        return new IndicadoresClinica(
                totalPacientes,
                totalAtivos,
                atendimentosPorEspecialidade,
                atendimentoService.contarTotalPacientesNaFila(),
                filaPorEspecialidade,
                tempoMedioEspera);
    }

    public String gerarCsvRelatorioPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        RelatorioPeriodo relatorio = gerarRelatorioPeriodo(dataInicio, dataFim);
        StringBuilder csv = new StringBuilder();
        csv.append("categoria;codigo;data_hora;paciente;profissional;especialidade;status_ou_motivo\n");

        for (Agendamento a : relatorio.getConsultasAgendadas()) {
            adicionarLinhaAgendamentoCsv(csv, "AGENDADA", a, a.getStatus().getDescricao());
        }
        for (Agendamento a : relatorio.getConsultasRealizadas()) {
            adicionarLinhaAgendamentoCsv(csv, "REALIZADA", a, a.getStatus().getDescricao());
        }
        for (Agendamento a : relatorio.getConsultasCanceladas()) {
            String motivo = a.getMotivoCancelamento() != null ? a.getMotivoCancelamento() : "-";
            adicionarLinhaAgendamentoCsv(csv, "CANCELADA", a, motivo);
        }
        for (Atendimento at : relatorio.getPacientesAusentes()) {
            String nomeProf = at.getProfissional() != null ? at.getProfissional().getNome() : "-";
            csv.append("AUSENTE;")
                    .append(escaparCsv(at.getCodigo())).append(';')
                    .append(FormatadorDataHora.formatarDataHora(at.getDataHoraChegada())).append(';')
                    .append(escaparCsv(at.getPaciente().getNome())).append(';')
                    .append(escaparCsv(nomeProf)).append(';')
                    .append(escaparCsv(at.getEspecialidade().getNome())).append(';')
                    .append("Ausencias: ").append(at.getQuantidadeAusencias())
                    .append('\n');
        }

        return csv.toString();
    }

    /**
     * RF27 - Exporta o relatório do período em arquivo CSV UTF-8 separado por ponto e vírgula.
     */
    public Path exportarRelatorioPeriodoCsv(LocalDate dataInicio, LocalDate dataFim, Path caminhoArquivo) {
        if (caminhoArquivo == null) {
            throw new RegraNegocioException("O caminho do arquivo CSV é obrigatório.");
        }
        String conteudo = gerarCsvRelatorioPeriodo(dataInicio, dataFim);
        try {
            Path parent = caminhoArquivo.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(caminhoArquivo, conteudo, StandardCharsets.UTF_8);
            return caminhoArquivo;
        } catch (IOException erro) {
            throw new RegraNegocioException("Não foi possível exportar o relatório CSV: " + erro.getMessage(), erro);
        }
    }

    private void adicionarLinhaAgendamentoCsv(
            StringBuilder csv,
            String categoria,
            Agendamento agendamento,
            String detalhe) {
        csv.append(categoria).append(';')
                .append(escaparCsv(agendamento.getCodigo())).append(';')
                .append(FormatadorDataHora.formatarDataHora(agendamento.getDataHora())).append(';')
                .append(escaparCsv(agendamento.getPaciente().getNome())).append(';')
                .append(escaparCsv(agendamento.getProfissional().getNome())).append(';')
                .append(escaparCsv(agendamento.getEspecialidade().getNome())).append(';')
                .append(escaparCsv(detalhe))
                .append('\n');
    }

    private String escaparCsv(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace(";", ",").replace("\n", " ").replace("\r", " ");
    }

    public static final class RelatorioPeriodo {

        private final LocalDate dataInicio;
        private final LocalDate dataFim;
        private final List<Agendamento> consultasAgendadas;
        private final List<Agendamento> consultasRealizadas;
        private final List<Agendamento> consultasCanceladas;
        private final List<Atendimento> pacientesAusentes;

        private RelatorioPeriodo(
                LocalDate dataInicio,
                LocalDate dataFim,
                List<Agendamento> consultasAgendadas,
                List<Agendamento> consultasRealizadas,
                List<Agendamento> consultasCanceladas,
                List<Atendimento> pacientesAusentes) {
            this.dataInicio = dataInicio;
            this.dataFim = dataFim;
            this.consultasAgendadas = List.copyOf(consultasAgendadas);
            this.consultasRealizadas = List.copyOf(consultasRealizadas);
            this.consultasCanceladas = List.copyOf(consultasCanceladas);
            this.pacientesAusentes = List.copyOf(pacientesAusentes);
        }

        public LocalDate getDataInicio() {
            return dataInicio;
        }

        public LocalDate getDataFim() {
            return dataFim;
        }

        public List<Agendamento> getConsultasAgendadas() {
            return consultasAgendadas;
        }

        public List<Agendamento> getConsultasRealizadas() {
            return consultasRealizadas;
        }

        public List<Agendamento> getConsultasCanceladas() {
            return consultasCanceladas;
        }

        public List<Atendimento> getPacientesAusentes() {
            return pacientesAusentes;
        }

        public String formatarTexto() {
            StringBuilder sb = new StringBuilder();
            sb.append("Relatório do período ")
                    .append(FormatadorDataHora.formatarData(dataInicio))
                    .append(" a ")
                    .append(FormatadorDataHora.formatarData(dataFim))
                    .append('\n');
            sb.append("- Consultas agendadas: ").append(consultasAgendadas.size()).append('\n');
            sb.append("- Consultas realizadas: ").append(consultasRealizadas.size()).append('\n');
            sb.append("- Consultas canceladas: ").append(consultasCanceladas.size()).append('\n');
            sb.append("- Pacientes ausentes: ").append(pacientesAusentes.size());
            return sb.toString();
        }
    }

    public static final class IndicadoresClinica {

        private final int totalPacientesCadastrados;
        private final int totalPacientesAtivos;
        private final Map<String, Integer> atendimentosPorEspecialidade;
        private final int totalPacientesNaFila;
        private final Map<String, Integer> filaPorEspecialidade;
        private final double tempoMedioEsperaMinutos;

        private IndicadoresClinica(
                int totalPacientesCadastrados,
                int totalPacientesAtivos,
                Map<String, Integer> atendimentosPorEspecialidade,
                int totalPacientesNaFila,
                Map<String, Integer> filaPorEspecialidade,
                double tempoMedioEsperaMinutos) {
            this.totalPacientesCadastrados = totalPacientesCadastrados;
            this.totalPacientesAtivos = totalPacientesAtivos;
            this.atendimentosPorEspecialidade = Map.copyOf(atendimentosPorEspecialidade);
            this.totalPacientesNaFila = totalPacientesNaFila;
            this.filaPorEspecialidade = Map.copyOf(filaPorEspecialidade);
            this.tempoMedioEsperaMinutos = tempoMedioEsperaMinutos;
        }

        public int getTotalPacientesCadastrados() {
            return totalPacientesCadastrados;
        }

        public int getTotalPacientesAtivos() {
            return totalPacientesAtivos;
        }

        public Map<String, Integer> getAtendimentosPorEspecialidade() {
            return atendimentosPorEspecialidade;
        }

        public int getTotalPacientesNaFila() {
            return totalPacientesNaFila;
        }

        public Map<String, Integer> getFilaPorEspecialidade() {
            return filaPorEspecialidade;
        }

        public double getTempoMedioEsperaMinutos() {
            return tempoMedioEsperaMinutos;
        }

        public String formatarTexto() {
            StringBuilder sb = new StringBuilder();
            sb.append("Indicadores da Clínica\n");
            sb.append("- Total de pacientes cadastrados: ").append(totalPacientesCadastrados)
                    .append(" (Ativos: ").append(totalPacientesAtivos).append(")\n");
            sb.append("- Pacientes na fila de espera (total): ").append(totalPacientesNaFila).append('\n');
            sb.append("- Tempo médio de espera estimado: ")
                    .append(String.format(Locale.US, "%.1f min", tempoMedioEsperaMinutos)).append('\n');
            sb.append("- Atendimentos por especialidade:\n");
            for (Map.Entry<String, Integer> entry : atendimentosPorEspecialidade.entrySet()) {
                int naFila = filaPorEspecialidade.getOrDefault(entry.getKey(), 0);
                sb.append("  * ").append(entry.getKey())
                        .append(": ").append(entry.getValue())
                        .append(" atendimentos | ").append(naFila).append(" na fila\n");
            }
            return sb.toString().trim();
        }
    }
}
