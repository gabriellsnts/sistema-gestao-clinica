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
import util.RelogioSimulado;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;

/**
 * Gera relatórios por período (RF25), indicadores operacionais (RF26)
 * e exportação de relatórios em CSV (RF27).
 */
public class RelatorioService {

    private final ListaDuplamenteEncadeada<Paciente> pacientes;
    private final ListaDuplamenteEncadeada<Especialidade> especialidades;
    private final ListaDuplamenteEncadeada<Agendamento> agendamentos;
    private final AtendimentoService atendimentoService;
    private final RelogioSimulado relogio;

    /**
     * Inicializa o serviço de relatórios sem relógio simulado auxiliar.
     *
     * @param pacientes          lista de pacientes
     * @param especialidades     lista de especialidades
     * @param agendamentos       lista de agendamentos
     * @param atendimentoService serviço de atendimentos
     */
    public RelatorioService(
            ListaDuplamenteEncadeada<Paciente> pacientes,
            ListaDuplamenteEncadeada<Especialidade> especialidades,
            ListaDuplamenteEncadeada<Agendamento> agendamentos,
            AtendimentoService atendimentoService) {
        this(pacientes, especialidades, agendamentos, atendimentoService, null);
    }

    /**
     * Inicializa o serviço de relatórios com relógio simulado para estimar espera
     * dos pacientes que ainda aguardam na fila quando nenhuma chamada foi realizada.
     *
     * @param pacientes          lista de pacientes
     * @param especialidades     lista de especialidades
     * @param agendamentos       lista de agendamentos
     * @param atendimentoService serviço de atendimentos
     * @param relogio            relógio simulado opcional (pode ser nulo)
     * @throws IllegalArgumentException se alguma dependência obrigatória for nula
     */
    public RelatorioService(
            ListaDuplamenteEncadeada<Paciente> pacientes,
            ListaDuplamenteEncadeada<Especialidade> especialidades,
            ListaDuplamenteEncadeada<Agendamento> agendamentos,
            AtendimentoService atendimentoService,
            RelogioSimulado relogio) {
        if (pacientes == null || especialidades == null || agendamentos == null || atendimentoService == null) {
            throw new IllegalArgumentException("As dependências do RelatorioService são obrigatórias.");
        }
        this.pacientes = pacientes;
        this.especialidades = especialidades;
        this.agendamentos = agendamentos;
        this.atendimentoService = atendimentoService;
        this.relogio = relogio;
    }

    /**
     * RF25 - Gera o relatório de consultas agendadas, realizadas (agendadas e não agendadas),
     * canceladas e pacientes ausentes em um período.
     *
     * @param dataInicio data inicial do período
     * @param dataFim    data final do período
     * @return relatório consolidado do período
     * @throws RegraNegocioException se as datas forem nulas ou a final for anterior à inicial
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
        List<Atendimento> naoAgendadosRealizados = new ArrayList<>();
        for (Atendimento atendimento : atendimentoService.listarTodosAtendimentos()) {
            LocalDate data = atendimento.getDataHoraChegada().toLocalDate();
            if (data.isBefore(dataInicio) || data.isAfter(dataFim)) {
                continue;
            }
            if (atendimento.getStatus() == StatusAtendimento.AUSENTE) {
                ausentes.add(atendimento);
            } else if (!atendimento.isAgendado() && atendimento.getStatus() == StatusAtendimento.FINALIZADO) {
                naoAgendadosRealizados.add(atendimento);
            }
        }

        return new RelatorioPeriodo(
                dataInicio,
                dataFim,
                agendadas,
                realizadas,
                naoAgendadosRealizados,
                canceladas,
                ausentes);
    }

    /**
     * RF26 - Calcula indicadores de pacientes cadastrados, atendimentos por especialidade,
     * fila de espera e tempo médio de espera estimado.
     *
     * @return indicadores consolidados da clínica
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
        long somaEsperaFilaAtual = 0;
        int totalNaFila = 0;

        for (Atendimento atendimento : atendimentoService.listarTodosAtendimentos()) {
            String nomeEsp = atendimento.getEspecialidade().getNome();
            atendimentosPorEspecialidade.put(nomeEsp, atendimentosPorEspecialidade.getOrDefault(nomeEsp, 0) + 1);

            OptionalLong espera = atendimento.calcularTempoEsperaMinutos();
            if (espera.isPresent()) {
                somaEsperaMinutos += espera.getAsLong();
                totalComChamada++;
            } else if (relogio != null && atendimento.getStatus() == StatusAtendimento.AGUARDANDO_FILA) {
                long minutosAguardando = Duration.between(
                        atendimento.getDataHoraChegada(), relogio.agora()).toMinutes();
                somaEsperaFilaAtual += Math.max(0L, minutosAguardando);
                totalNaFila++;
            }
        }

        double tempoMedioEspera;
        if (totalComChamada > 0) {
            tempoMedioEspera = (double) somaEsperaMinutos / totalComChamada;
        } else if (totalNaFila > 0) {
            tempoMedioEspera = (double) somaEsperaFilaAtual / totalNaFila;
        } else {
            tempoMedioEspera = 0.0;
        }

        return new IndicadoresClinica(
                totalPacientes,
                totalAtivos,
                atendimentosPorEspecialidade,
                atendimentoService.contarTotalPacientesNaFila(),
                filaPorEspecialidade,
                tempoMedioEspera);
    }

    /**
     * Monta o conteúdo textual CSV do relatório do período (separado por ponto e vírgula).
     *
     * @param dataInicio data inicial do período
     * @param dataFim    data final do período
     * @return texto CSV pronto para gravação ou visualização
     */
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
        for (Atendimento at : relatorio.getAtendimentosNaoAgendadosRealizados()) {
            String nomeProf = at.getProfissional() != null ? at.getProfissional().getNome() : "-";
            String detalhe = at.getObservacaoAdministrativa() != null ? at.getObservacaoAdministrativa() : "-";
            adicionarLinhaAtendimentoCsv(csv, "REALIZADA_NAO_AGENDADA", at, nomeProf, detalhe);
        }
        for (Agendamento a : relatorio.getConsultasCanceladas()) {
            String motivo = a.getMotivoCancelamento() != null ? a.getMotivoCancelamento() : "-";
            adicionarLinhaAgendamentoCsv(csv, "CANCELADA", a, motivo);
        }
        for (Atendimento at : relatorio.getPacientesAusentes()) {
            String nomeProf = at.getProfissional() != null ? at.getProfissional().getNome() : "-";
            adicionarLinhaAtendimentoCsv(csv, "AUSENTE", at, nomeProf, "Ausencias: " + at.getQuantidadeAusencias());
        }

        return csv.toString();
    }

    /**
     * RF27 - Exporta o relatório do período em arquivo CSV UTF-8 separado por ponto e vírgula.
     *
     * @param dataInicio     data inicial do período
     * @param dataFim        data final do período
     * @param caminhoArquivo caminho do arquivo CSV de destino
     * @return caminho salvo no disco
     * @throws RegraNegocioException se o caminho for nulo ou ocorrer erro ao gravar o arquivo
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

    private void adicionarLinhaAtendimentoCsv(
            StringBuilder csv,
            String categoria,
            Atendimento atendimento,
            String nomeProfissional,
            String detalhe) {
        csv.append(categoria).append(';')
                .append(escaparCsv(atendimento.getCodigo())).append(';')
                .append(FormatadorDataHora.formatarDataHora(atendimento.getDataHoraChegada())).append(';')
                .append(escaparCsv(atendimento.getPaciente().getNome())).append(';')
                .append(escaparCsv(nomeProfissional)).append(';')
                .append(escaparCsv(atendimento.getEspecialidade().getNome())).append(';')
                .append(escaparCsv(detalhe))
                .append('\n');
    }

    private String escaparCsv(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace(";", ",").replace("\n", " ").replace("\r", " ");
    }

    /**
     * Resultado consolidado do relatório gerencial por período.
     */
    public static final class RelatorioPeriodo {

        private final LocalDate dataInicio;
        private final LocalDate dataFim;
        private final List<Agendamento> consultasAgendadas;
        private final List<Agendamento> consultasRealizadas;
        private final List<Atendimento> atendimentosNaoAgendadosRealizados;
        private final List<Agendamento> consultasCanceladas;
        private final List<Atendimento> pacientesAusentes;

        private RelatorioPeriodo(
                LocalDate dataInicio,
                LocalDate dataFim,
                List<Agendamento> consultasAgendadas,
                List<Agendamento> consultasRealizadas,
                List<Atendimento> atendimentosNaoAgendadosRealizados,
                List<Agendamento> consultasCanceladas,
                List<Atendimento> pacientesAusentes) {
            this.dataInicio = dataInicio;
            this.dataFim = dataFim;
            this.consultasAgendadas = List.copyOf(consultasAgendadas);
            this.consultasRealizadas = List.copyOf(consultasRealizadas);
            this.atendimentosNaoAgendadosRealizados = List.copyOf(atendimentosNaoAgendadosRealizados);
            this.consultasCanceladas = List.copyOf(consultasCanceladas);
            this.pacientesAusentes = List.copyOf(pacientesAusentes);
        }

        /**
         * Retorna a data inicial do período analisado.
         *
         * @return data inicial
         */
        public LocalDate getDataInicio() {
            return dataInicio;
        }

        /**
         * Retorna a data final do período analisado.
         *
         * @return data final
         */
        public LocalDate getDataFim() {
            return dataFim;
        }

        /**
         * Retorna as consultas com status AGENDADO no período.
         *
         * @return lista imutável de agendadas
         */
        public List<Agendamento> getConsultasAgendadas() {
            return consultasAgendadas;
        }

        /**
         * Retorna as consultas agendadas concluídas no período.
         *
         * @return lista imutável de consultas realizadas
         */
        public List<Agendamento> getConsultasRealizadas() {
            return consultasRealizadas;
        }

        /**
         * Retorna os atendimentos não agendados que foram finalizados no período.
         *
         * @return lista imutável de atendimentos não agendados realizados
         */
        public List<Atendimento> getAtendimentosNaoAgendadosRealizados() {
            return atendimentosNaoAgendadosRealizados;
        }

        /**
         * Retorna o total de atendimentos realizados no período (agendados + não agendados).
         *
         * @return quantidade total realizada
         */
        public int getTotalRealizadas() {
            return consultasRealizadas.size() + atendimentosNaoAgendadosRealizados.size();
        }

        /**
         * Retorna as consultas canceladas no período.
         *
         * @return lista imutável de canceladas
         */
        public List<Agendamento> getConsultasCanceladas() {
            return consultasCanceladas;
        }

        /**
         * Retorna os atendimentos encerrados por ausência no período.
         *
         * @return lista imutável de ausentes
         */
        public List<Atendimento> getPacientesAusentes() {
            return pacientesAusentes;
        }

        /**
         * Formata um resumo legível do relatório para exibição no console.
         *
         * @return texto formatado do relatório
         */
        public String formatarTexto() {
            StringBuilder sb = new StringBuilder();
            sb.append("Relatório do período ")
                    .append(FormatadorDataHora.formatarData(dataInicio))
                    .append(" a ")
                    .append(FormatadorDataHora.formatarData(dataFim))
                    .append('\n');
            sb.append("- Consultas agendadas: ").append(consultasAgendadas.size()).append('\n');
            sb.append("- Consultas realizadas: ").append(getTotalRealizadas())
                    .append(" (Agendadas: ").append(consultasRealizadas.size())
                    .append(" | Não agendadas: ").append(atendimentosNaoAgendadosRealizados.size()).append(")\n");
            sb.append("- Consultas canceladas: ").append(consultasCanceladas.size()).append('\n');
            sb.append("- Pacientes ausentes: ").append(pacientesAusentes.size());
            return sb.toString();
        }
    }

    /**
     * Resultado consolidado dos indicadores operacionais da clínica.
     */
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

        /**
         * Retorna o total de pacientes cadastrados (ativos e inativos).
         *
         * @return total de pacientes
         */
        public int getTotalPacientesCadastrados() {
            return totalPacientesCadastrados;
        }

        /**
         * Retorna o total de pacientes com cadastro ativo.
         *
         * @return pacientes ativos
         */
        public int getTotalPacientesAtivos() {
            return totalPacientesAtivos;
        }

        /**
         * Retorna a quantidade de atendimentos agrupada por especialidade.
         *
         * @return mapa imutável de nome da especialidade para quantidade
         */
        public Map<String, Integer> getAtendimentosPorEspecialidade() {
            return atendimentosPorEspecialidade;
        }

        /**
         * Retorna o total de pacientes aguardando em fila em todas as especialidades.
         *
         * @return total na fila
         */
        public int getTotalPacientesNaFila() {
            return totalPacientesNaFila;
        }

        /**
         * Retorna a quantidade de pacientes aguardando na fila por especialidade.
         *
         * @return mapa imutável de nome da especialidade para quantidade em fila
         */
        public Map<String, Integer> getFilaPorEspecialidade() {
            return filaPorEspecialidade;
        }

        /**
         * Retorna o tempo médio de espera estimado em minutos.
         *
         * @return média em minutos
         */
        public double getTempoMedioEsperaMinutos() {
            return tempoMedioEsperaMinutos;
        }

        /**
         * Formata os indicadores para exibição no console.
         *
         * @return texto formatado com os indicadores
         */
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
