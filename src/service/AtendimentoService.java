package service;

import enums.Prioridade;
import enums.StatusAgendamento;
import enums.StatusAtendimento;
import enums.TipoOperacao;
import exception.EntidadeNaoEncontradaException;
import exception.RegraNegocioException;
import model.Agendamento;
import model.Atendimento;
import model.Especialidade;
import model.Paciente;
import model.Profissional;
import structures.Fila;
import structures.ListaDuplamenteEncadeada;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gerencia o fluxo de atendimento da clínica (RF13 a RF22): chegada, triagem,
 * filas por especialidade com política anti-inanição, chamada, ausências,
 * finalização e consulta de histórico.
 */
public class AtendimentoService {

    /** Número máximo de chamadas prioritárias consecutivas antes de promover prioridade menor. */
    public static final int MAX_CHAMADAS_PRIORITARIAS_SEM_BAIXA = 3;

    /** Quantidade de ausências na chamada que encerra definitivamente o atendimento. */
    public static final int LIMITE_AUSENCIAS_PARA_ENCERRAR = 2;

    private final ListaDuplamenteEncadeada<Paciente> pacientes;
    private final ListaDuplamenteEncadeada<Especialidade> especialidades;
    private final ListaDuplamenteEncadeada<Profissional> profissionais;
    private final ListaDuplamenteEncadeada<Agendamento> agendamentos;
    private final HistoricoService historicoService;
    private final GeradorCodigo geradorCodigo;
    private final RelogioSimulado relogio;

    private final ListaDuplamenteEncadeada<Atendimento> atendimentos;
    private final Map<String, FilaEspecialidade> filasPorEspecialidade;

    /**
     * Inicializa o serviço de atendimento conectado às listas compartilhadas e ao histórico.
     *
     * @param pacientes        lista de pacientes
     * @param especialidades   lista de especialidades
     * @param profissionais    lista de profissionais
     * @param agendamentos     lista de agendamentos
     * @param historicoService serviço de histórico de operações
     * @param geradorCodigo    gerador de códigos sequenciais
     * @param relogio          relógio simulado do sistema
     * @throws IllegalArgumentException se alguma dependência for nula
     */
    public AtendimentoService(
            ListaDuplamenteEncadeada<Paciente> pacientes,
            ListaDuplamenteEncadeada<Especialidade> especialidades,
            ListaDuplamenteEncadeada<Profissional> profissionais,
            ListaDuplamenteEncadeada<Agendamento> agendamentos,
            HistoricoService historicoService,
            GeradorCodigo geradorCodigo,
            RelogioSimulado relogio) {
        if (pacientes == null || especialidades == null || profissionais == null
                || agendamentos == null || historicoService == null
                || geradorCodigo == null || relogio == null) {
            throw new IllegalArgumentException("As dependências do AtendimentoService são obrigatórias.");
        }
        this.pacientes = pacientes;
        this.especialidades = especialidades;
        this.profissionais = profissionais;
        this.agendamentos = agendamentos;
        this.historicoService = historicoService;
        this.geradorCodigo = geradorCodigo;
        this.relogio = relogio;
        this.atendimentos = new ListaDuplamenteEncadeada<>();
        this.filasPorEspecialidade = new HashMap<>();
    }

    /**
     * RF13 - Registra a chegada do paciente, vinculando a um agendamento opcional.
     *
     * @param codigoPaciente      código do paciente
     * @param codigoEspecialidade código da especialidade ou setor
     * @param codigoAgendamento   código do agendamento, ou null/vazio para atendimento não agendado
     * @return atendimento criado com status CHEGADA_REGISTRADA
     * @throws RegraNegocioException se o paciente/especialidade estiver inativo ou houver vínculo inválido
     */
    public Atendimento registrarChegada(String codigoPaciente, String codigoEspecialidade, String codigoAgendamento) {
        Paciente paciente = buscarPaciente(codigoPaciente);
        if (!paciente.isAtivo()) {
            throw new RegraNegocioException("Paciente inativo não pode registrar nova chegada para atendimento.");
        }

        boolean jaPossuiAtendimentoAtivo = atendimentos.contem(a ->
                a.getPaciente().equals(paciente) && estaAtivoNoFluxo(a.getStatus()));
        if (jaPossuiAtendimentoAtivo) {
            throw new RegraNegocioException("O paciente já possui um atendimento ativo ou aguardando na fila.");
        }

        Especialidade especialidade = buscarEspecialidade(codigoEspecialidade);
        if (!especialidade.isAtiva()) {
            throw new RegraNegocioException("Não é possível registrar chegada para uma especialidade inativa.");
        }

        Agendamento agendamento = null;
        if (codigoAgendamento != null && !codigoAgendamento.trim().isEmpty()) {
            agendamento = buscarAgendamento(codigoAgendamento.trim());
            if (agendamento.getStatus() != StatusAgendamento.AGENDADO) {
                throw new RegraNegocioException(
                        "Apenas agendamentos com status Agendado podem ser vinculados à chegada.");
            }
            if (!agendamento.getPaciente().equals(paciente)) {
                throw new RegraNegocioException("O agendamento informado pertence a outro paciente.");
            }
            if (!agendamento.getEspecialidade().equals(especialidade)) {
                throw new RegraNegocioException("O agendamento informado é de outra especialidade.");
            }
            Agendamento agendamentoSelecionado = agendamento;
            boolean agendamentoJaVinculado = atendimentos.contem(a ->
                    agendamentoSelecionado.equals(a.getAgendamento()));
            if (agendamentoJaVinculado) {
                throw new RegraNegocioException("Este agendamento já foi vinculado a outro atendimento.");
            }
        }

        String codigo = geradorCodigo.gerarProximo("AT");
        Atendimento atendimento = new Atendimento(codigo, paciente, especialidade, agendamento, relogio.agora());
        atendimentos.inserirNoFim(atendimento);

        historicoService.registrarOperacao(
                TipoOperacao.MUDANCA_ESTADO_ATENDIMENTO,
                atendimento.getCodigo(),
                "Chegada registrada para " + paciente.getNome() + " em " + especialidade.getNome(),
                false,
                null,
                null);

        return atendimento;
    }

    /**
     * RF14 e RF15 - Classifica a prioridade na triagem e insere o paciente na fila da especialidade.
     *
     * @param codigoAtendimento código do atendimento com chegada registrada
     * @param prioridade        prioridade administrativa (ALTA, MEDIA ou BAIXA)
     * @return atendimento atualizado com status AGUARDANDO_FILA
     * @throws RegraNegocioException se a prioridade for nula, o status for inválido ou o paciente já estiver em fila
     */
    public Atendimento realizarTriagemEEnfileirar(String codigoAtendimento, Prioridade prioridade) {
        if (prioridade == null) {
            throw new RegraNegocioException("A prioridade da triagem é obrigatória.");
        }
        Atendimento atendimento = buscarAtendimento(codigoAtendimento);
        if (atendimento.getStatus() != StatusAtendimento.CHEGADA_REGISTRADA) {
            throw new RegraNegocioException(
                    "Só é possível realizar triagem para atendimento com chegada registrada.");
        }
        if (pacienteJaEstaEmFila(atendimento.getPaciente())) {
            throw new RegraNegocioException("O paciente já está aguardando em uma fila de atendimento.");
        }

        atendimento.registrarTriagemEEntradaNaFila(prioridade, relogio.agora());
        FilaEspecialidade fila = obterOuCriarFila(atendimento.getEspecialidade().getCodigo());
        fila.enfileirar(atendimento);

        historicoService.registrarOperacao(
                TipoOperacao.MUDANCA_ESTADO_ATENDIMENTO,
                atendimento.getCodigo(),
                "Triagem concluída (" + prioridade.getDescricao() + ") e entrada na fila de "
                        + atendimento.getEspecialidade().getNome(),
                false,
                null,
                null);

        return atendimento;
    }

    /**
     * RF17 - Lista a fila da especialidade na ordem real de chamada, considerando a política anti-inanição.
     *
     * @param codigoEspecialidade código da especialidade
     * @return lista imutável de itens com posição e atendimento
     */
    public List<ItemFila> consultarFilaPorEspecialidade(String codigoEspecialidade) {
        Especialidade especialidade = buscarEspecialidade(codigoEspecialidade);
        FilaEspecialidade fila = filasPorEspecialidade.get(normalizarChaveFila(especialidade.getCodigo()));
        if (fila == null || fila.estaVazia()) {
            return List.of();
        }

        List<Atendimento> ordenados = fila.listarNaOrdemDeChamada();
        List<ItemFila> itens = new ArrayList<>(ordenados.size());
        for (int i = 0; i < ordenados.size(); i++) {
            itens.add(new ItemFila(i + 1, ordenados.get(i)));
        }
        return List.copyOf(itens);
    }

    /**
     * RF16 e RF18 - Chama o próximo paciente da especialidade respeitando prioridade e anti-inanição.
     * Regra: um profissional não pode ficar com dois atendimentos em andamento ao mesmo tempo.
     *
     * @param codigoEspecialidade código da especialidade
     * @param codigoProfissional  código do profissional que vai atender
     * @return atendimento chamado com status EM_ATENDIMENTO
     * @throws RegraNegocioException se a fila estiver vazia, o profissional for incompatível ou já estiver atendendo
     */
    public Atendimento chamarProximoPaciente(String codigoEspecialidade, String codigoProfissional) {
        Especialidade especialidade = buscarEspecialidade(codigoEspecialidade);
        Profissional profissional = buscarProfissional(codigoProfissional);

        if (!profissional.isDisponivel()) {
            throw new RegraNegocioException("O profissional " + profissional.getNome() + " está indisponível.");
        }
        if (!profissional.getEspecialidade().equals(especialidade)) {
            throw new RegraNegocioException(
                    "O profissional " + profissional.getNome() + " não atua na especialidade "
                            + especialidade.getNome() + ".");
        }

        boolean profissionalOcupado = atendimentos.contem(a ->
                a.getStatus() == StatusAtendimento.EM_ATENDIMENTO
                        && profissional.equals(a.getProfissional()));
        if (profissionalOcupado) {
            throw new RegraNegocioException(
                    "O profissional " + profissional.getNome() + " já possui um paciente em atendimento.");
        }

        FilaEspecialidade fila = filasPorEspecialidade.get(normalizarChaveFila(especialidade.getCodigo()));
        if (fila == null || fila.estaVazia()) {
            throw new RegraNegocioException(
                    "A fila de espera da especialidade " + especialidade.getNome() + " está vazia.");
        }

        Atendimento proximo = fila.desenfileirarProximo();
        proximo.iniciarAtendimento(profissional, relogio.agora());

        historicoService.registrarOperacao(
                TipoOperacao.MUDANCA_ESTADO_ATENDIMENTO,
                proximo.getCodigo(),
                "Paciente " + proximo.getPaciente().getNome() + " chamado por " + profissional.getNome(),
                false,
                null,
                null);

        return proximo;
    }

    /**
     * RF19 - Registra ausência na chamada: retorna à fila na 1ª tentativa e encerra como AUSENTE na 2ª.
     *
     * @param codigoAtendimento código do atendimento em chamada
     * @return atendimento atualizado
     * @throws RegraNegocioException se o paciente não estiver com status EM_ATENDIMENTO
     */
    public Atendimento registrarAusencia(String codigoAtendimento) {
        Atendimento atendimento = buscarAtendimento(codigoAtendimento);
        if (atendimento.getStatus() != StatusAtendimento.EM_ATENDIMENTO) {
            throw new RegraNegocioException(
                    "A ausência na chamada só pode ser registrada quando o paciente está em atendimento.");
        }

        int novasAusencias = atendimento.getQuantidadeAusencias() + 1;
        if (novasAusencias < LIMITE_AUSENCIAS_PARA_ENCERRAR) {
            atendimento.registrarAusenciaComRetornoAFila();
            obterOuCriarFila(atendimento.getEspecialidade().getCodigo()).enfileirar(atendimento);

            historicoService.registrarOperacao(
                    TipoOperacao.MUDANCA_ESTADO_ATENDIMENTO,
                    atendimento.getCodigo(),
                    "Ausência registrada (" + novasAusencias + "); paciente retornou à fila",
                    false,
                    null,
                    null);
        } else {
            atendimento.encerrarPorAusencia(relogio.agora());
            if (atendimento.getAgendamento() != null
                    && atendimento.getAgendamento().getStatus() == StatusAgendamento.AGENDADO) {
                atendimento.getAgendamento().marcarFalta();
            }

            historicoService.registrarOperacao(
                    TipoOperacao.MUDANCA_ESTADO_ATENDIMENTO,
                    atendimento.getCodigo(),
                    "Chamada encerrada por ausência após " + novasAusencias + " tentativas",
                    false,
                    null,
                    null);
        }

        return atendimento;
    }

    /**
     * RF20 - Finaliza um atendimento em andamento registrando observação administrativa.
     *
     * @param codigoAtendimento        código do atendimento em andamento
     * @param observacaoAdministrativa observação administrativa obrigatória
     * @return atendimento finalizado
     * @throws RegraNegocioException se o atendimento não estiver EM_ATENDIMENTO ou a observação estiver vazia
     */
    public Atendimento finalizarAtendimento(String codigoAtendimento, String observacaoAdministrativa) {
        Atendimento atendimento = buscarAtendimento(codigoAtendimento);
        if (atendimento.getStatus() != StatusAtendimento.EM_ATENDIMENTO) {
            throw new RegraNegocioException(
                    "Só é possível finalizar um atendimento que esteja em andamento.");
        }
        if (observacaoAdministrativa == null || observacaoAdministrativa.trim().isEmpty()) {
            throw new RegraNegocioException("A observação administrativa de encerramento é obrigatória.");
        }

        atendimento.finalizar(relogio.agora(), observacaoAdministrativa);
        if (atendimento.getAgendamento() != null
                && atendimento.getAgendamento().getStatus() == StatusAgendamento.AGENDADO) {
            atendimento.getAgendamento().marcarConcluido();
        }

        historicoService.registrarOperacao(
                TipoOperacao.FINALIZACAO_ATENDIMENTO,
                atendimento.getCodigo(),
                "Atendimento finalizado para " + atendimento.getPaciente().getNome(),
                false,
                null,
                null);

        return atendimento;
    }

    /**
     * RF21 - Consulta o histórico de atendimentos de um paciente (inclusive inativo) em ordem cronológica.
     *
     * @param codigoPaciente código único do paciente
     * @return lista imutável ordenada pela data/hora de chegada
     */
    public List<Atendimento> consultarHistoricoPaciente(String codigoPaciente) {
        Paciente paciente = buscarPaciente(codigoPaciente);
        List<Atendimento> encontrados = new ArrayList<>(atendimentos.buscarTodos(a -> a.getPaciente().equals(paciente)));
        encontrados.sort(Comparator.comparing(Atendimento::getDataHoraChegada));
        return List.copyOf(encontrados);
    }

    /**
     * RF22 - Pesquisa atendimentos aplicando filtros opcionais de período, profissional e especialidade.
     *
     * @param dataInicio          data inicial do período (ou null para ignorar)
     * @param dataFim             data final do período (ou null para ignorar)
     * @param codigoProfissional  código do profissional (ou null para todos)
     * @param codigoEspecialidade código da especialidade (ou null para todas)
     * @return lista imutável ordenada cronologicamente
     * @throws RegraNegocioException se a data final for anterior à data inicial
     */
    public List<Atendimento> buscarAtendimentos(
            LocalDate dataInicio,
            LocalDate dataFim,
            String codigoProfissional,
            String codigoEspecialidade) {
        if (dataInicio != null && dataFim != null && dataFim.isBefore(dataInicio)) {
            throw new RegraNegocioException("A data final do período não pode ser anterior à data inicial.");
        }

        String profFiltro = normalizarFiltro(codigoProfissional);
        String espFiltro = normalizarFiltro(codigoEspecialidade);

        List<Atendimento> filtrados = new ArrayList<>();
        for (Atendimento atendimento : atendimentos.listarDoPrimeiroAoUltimo()) {
            LocalDate dataChegada = atendimento.getDataHoraChegada().toLocalDate();
            if (dataInicio != null && dataChegada.isBefore(dataInicio)) {
                continue;
            }
            if (dataFim != null && dataChegada.isAfter(dataFim)) {
                continue;
            }
            if (profFiltro != null) {
                if (atendimento.getProfissional() == null
                        || !atendimento.getProfissional().getCodigo().equalsIgnoreCase(profFiltro)) {
                    continue;
                }
            }
            if (espFiltro != null && !atendimento.getEspecialidade().getCodigo().equalsIgnoreCase(espFiltro)) {
                continue;
            }
            filtrados.add(atendimento);
        }

        filtrados.sort(Comparator.comparing(Atendimento::getDataHoraChegada));
        return List.copyOf(filtrados);
    }

    /**
     * Lista todos os atendimentos registrados em ordem de inclusão.
     *
     * @return lista imutável de atendimentos
     */
    public List<Atendimento> listarTodosAtendimentos() {
        return atendimentos.listarDoPrimeiroAoUltimo();
    }

    /**
     * Conta quantos pacientes estão aguardando na fila de uma especialidade.
     *
     * @param codigoEspecialidade código da especialidade
     * @return quantidade de pacientes aguardando
     */
    public int contarPacientesNaFila(String codigoEspecialidade) {
        if (codigoEspecialidade == null || codigoEspecialidade.trim().isEmpty()) {
            return 0;
        }
        FilaEspecialidade fila = filasPorEspecialidade.get(normalizarChaveFila(codigoEspecialidade));
        return fila == null ? 0 : fila.tamanhoTotal();
    }

    /**
     * Conta o total de pacientes aguardando nas filas de todas as especialidades.
     *
     * @return total geral em espera
     */
    public int contarTotalPacientesNaFila() {
        int total = 0;
        for (FilaEspecialidade fila : filasPorEspecialidade.values()) {
            total += fila.tamanhoTotal();
        }
        return total;
    }

    /**
     * Localiza um atendimento pelo código único.
     *
     * @param codigoAtendimento código do atendimento
     * @return atendimento encontrado
     * @throws EntidadeNaoEncontradaException se não existir atendimento com o código
     */
    public Atendimento buscarAtendimentoPorCodigo(String codigoAtendimento) {
        return buscarAtendimento(codigoAtendimento);
    }

    private boolean pacienteJaEstaEmFila(Paciente paciente) {
        for (FilaEspecialidade fila : filasPorEspecialidade.values()) {
            if (fila.contemPaciente(paciente)) {
                return true;
            }
        }
        return false;
    }

    private FilaEspecialidade obterOuCriarFila(String codigoEspecialidade) {
        return filasPorEspecialidade.computeIfAbsent(
                normalizarChaveFila(codigoEspecialidade),
                chave -> new FilaEspecialidade());
    }

    private String normalizarChaveFila(String codigoEspecialidade) {
        return codigoEspecialidade.trim().toUpperCase();
    }

    private boolean estaAtivoNoFluxo(StatusAtendimento status) {
        return status == StatusAtendimento.CHEGADA_REGISTRADA
                || status == StatusAtendimento.AGUARDANDO_FILA
                || status == StatusAtendimento.EM_ATENDIMENTO;
    }

    private Paciente buscarPaciente(String codigo) {
        String id = exigirCodigo(codigo, "Paciente");
        return pacientes.buscarPrimeiro(p -> p.getCodigo().equalsIgnoreCase(id))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Paciente", id));
    }

    private Especialidade buscarEspecialidade(String codigo) {
        String id = exigirCodigo(codigo, "Especialidade");
        return especialidades.buscarPrimeiro(e -> e.getCodigo().equalsIgnoreCase(id))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Especialidade", id));
    }

    private Profissional buscarProfissional(String codigo) {
        String id = exigirCodigo(codigo, "Profissional");
        return profissionais.buscarPrimeiro(p -> p.getCodigo().equalsIgnoreCase(id))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Profissional", id));
    }

    private Agendamento buscarAgendamento(String codigo) {
        String id = exigirCodigo(codigo, "Agendamento");
        return agendamentos.buscarPrimeiro(a -> a.getCodigo().equalsIgnoreCase(id))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Agendamento", id));
    }

    private Atendimento buscarAtendimento(String codigo) {
        String id = exigirCodigo(codigo, "Atendimento");
        return atendimentos.buscarPrimeiro(a -> a.getCodigo().equalsIgnoreCase(id))
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Atendimento", id));
    }

    private String exigirCodigo(String codigo, String entidade) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new RegraNegocioException("O código de " + entidade + " é obrigatório.");
        }
        return codigo.trim();
    }

    private String normalizarFiltro(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        return valor.trim();
    }

    /**
     * Representa um atendimento na fila com sua posição efetiva de chamada.
     */
    public static final class ItemFila {

        private final int posicao;
        private final Atendimento atendimento;

        private ItemFila(int posicao, Atendimento atendimento) {
            this.posicao = posicao;
            this.atendimento = atendimento;
        }

        /**
         * Retorna a posição real de chamada na fila (começando em 1).
         *
         * @return posição na fila
         */
        public int getPosicao() {
            return posicao;
        }

        /**
         * Retorna o atendimento correspondente a esta posição.
         *
         * @return atendimento na fila
         */
        public Atendimento getAtendimento() {
            return atendimento;
        }
    }

    /**
     * Agrupa três filas FIFO (ALTA, MEDIA, BAIXA) por especialidade com proteção anti-inanição:
     * promove BAIXA após 3 chamadas prioritárias e também promove MEDIA após 3 chamadas ALTA
     * consecutivas quando BAIXA não está pendente de promoção.
     */
    private static final class FilaEspecialidade {

        private final Fila<Atendimento> filaAlta = new Fila<>();
        private final Fila<Atendimento> filaMedia = new Fila<>();
        private final Fila<Atendimento> filaBaixa = new Fila<>();
        private int chamadasPrioritariasDesdeUltimaBaixa = 0;
        private int chamadasAltaDesdeUltimaMedia = 0;

        private void enfileirar(Atendimento atendimento) {
            switch (atendimento.getPrioridade()) {
                case ALTA:
                    filaAlta.enfileirar(atendimento);
                    break;
                case MEDIA:
                    filaMedia.enfileirar(atendimento);
                    break;
                case BAIXA:
                    filaBaixa.enfileirar(atendimento);
                    break;
            }
        }

        private Atendimento desenfileirarProximo() {
            if (!filaBaixa.estaVazia() && chamadasPrioritariasDesdeUltimaBaixa >= MAX_CHAMADAS_PRIORITARIAS_SEM_BAIXA) {
                chamadasPrioritariasDesdeUltimaBaixa = 0;
                return filaBaixa.desenfileirar();
            }
            if (!filaMedia.estaVazia() && chamadasAltaDesdeUltimaMedia >= MAX_CHAMADAS_PRIORITARIAS_SEM_BAIXA) {
                chamadasAltaDesdeUltimaMedia = 0;
                if (!filaBaixa.estaVazia()) {
                    chamadasPrioritariasDesdeUltimaBaixa++;
                }
                return filaMedia.desenfileirar();
            }
            if (!filaAlta.estaVazia()) {
                if (!filaBaixa.estaVazia()) {
                    chamadasPrioritariasDesdeUltimaBaixa++;
                }
                if (!filaMedia.estaVazia()) {
                    chamadasAltaDesdeUltimaMedia++;
                }
                return filaAlta.desenfileirar();
            }
            if (!filaMedia.estaVazia()) {
                chamadasAltaDesdeUltimaMedia = 0;
                if (!filaBaixa.estaVazia()) {
                    chamadasPrioritariasDesdeUltimaBaixa++;
                }
                return filaMedia.desenfileirar();
            }
            chamadasPrioritariasDesdeUltimaBaixa = 0;
            chamadasAltaDesdeUltimaMedia = 0;
            return filaBaixa.desenfileirar();
        }

        private List<Atendimento> listarNaOrdemDeChamada() {
            List<Atendimento> alta = new ArrayList<>(filaAlta.listarElementos());
            List<Atendimento> media = new ArrayList<>(filaMedia.listarElementos());
            List<Atendimento> baixa = new ArrayList<>(filaBaixa.listarElementos());

            List<Atendimento> resultado = new ArrayList<>(alta.size() + media.size() + baixa.size());
            int idxAlta = 0;
            int idxMedia = 0;
            int idxBaixa = 0;
            int contadorPrioritarias = chamadasPrioritariasDesdeUltimaBaixa;
            int contadorAltaMedia = chamadasAltaDesdeUltimaMedia;

            while (idxAlta < alta.size() || idxMedia < media.size() || idxBaixa < baixa.size()) {
                boolean temAlta = idxAlta < alta.size();
                boolean temMedia = idxMedia < media.size();
                boolean temBaixa = idxBaixa < baixa.size();

                if (temBaixa && contadorPrioritarias >= MAX_CHAMADAS_PRIORITARIAS_SEM_BAIXA) {
                    resultado.add(baixa.get(idxBaixa++));
                    contadorPrioritarias = 0;
                } else if (temMedia && contadorAltaMedia >= MAX_CHAMADAS_PRIORITARIAS_SEM_BAIXA) {
                    resultado.add(media.get(idxMedia++));
                    contadorAltaMedia = 0;
                    if (temBaixa) {
                        contadorPrioritarias++;
                    }
                } else if (temAlta) {
                    resultado.add(alta.get(idxAlta++));
                    if (temBaixa) {
                        contadorPrioritarias++;
                    }
                    if (temMedia) {
                        contadorAltaMedia++;
                    }
                } else if (temMedia) {
                    resultado.add(media.get(idxMedia++));
                    contadorAltaMedia = 0;
                    if (temBaixa) {
                        contadorPrioritarias++;
                    }
                } else {
                    resultado.add(baixa.get(idxBaixa++));
                    contadorPrioritarias = 0;
                    contadorAltaMedia = 0;
                }
            }

            return resultado;
        }

        private boolean contemPaciente(Paciente paciente) {
            return filaAlta.contem(a -> a.getPaciente().equals(paciente))
                    || filaMedia.contem(a -> a.getPaciente().equals(paciente))
                    || filaBaixa.contem(a -> a.getPaciente().equals(paciente));
        }

        private int tamanhoTotal() {
            return filaAlta.tamanho() + filaMedia.tamanho() + filaBaixa.tamanho();
        }

        private boolean estaVazia() {
            return filaAlta.estaVazia() && filaMedia.estaVazia() && filaBaixa.estaVazia();
        }
    }
}
