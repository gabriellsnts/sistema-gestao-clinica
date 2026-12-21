package test;

import enums.Prioridade;
import enums.TipoOperacao;
import exception.EntidadeNaoEncontradaException;
import exception.RegraNegocioException;
import model.Agendamento;
import model.Atendimento;
import model.Especialidade;
import model.Paciente;
import model.Profissional;
import service.AtendimentoService;
import service.EspecialidadeService;
import service.HistoricoService;
import service.PacienteService;
import service.ProfissionalService;
import structures.ListaDuplamenteEncadeada;
import util.GeradorCodigo;
import util.RelogioSimulado;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Testes unitários e de integração para os requisitos funcionais RF01 a RF07.
 */
public class CadastrosRF01aRF07Test {

    public static void main(String[] args) {
        testarRF01CadastroECodigoDuplicado();
        testarRF02AlteracaoPreservandoCodigoEDesfazer();
        testarRF03ConsultaPorCodigoEPesquisaPorNome();
        testarRF04ListagemOrdemInclusaoENavegacaoBidirecional();
        testarRF05InativacaoLogicaPreservandoHistorico();
        testarRF06CadastroProfissionalEDisponibilidade();
        testarRF07CadastroEspecialidadeEAssociacaoAoProfissional();

        System.out.println("Todos os testes de RF01 a RF07 passaram com sucesso!");
    }

    private static void testarRF01CadastroECodigoDuplicado() {
        ListaDuplamenteEncadeada<Paciente> pacientes = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Agendamento> agendamentos = new ListaDuplamenteEncadeada<>();
        GeradorCodigo gerador = new GeradorCodigo();
        RelogioSimulado relogio = new RelogioSimulado(LocalDateTime.of(2026, 12, 20, 10, 0));
        HistoricoService historico = new HistoricoService(pacientes, agendamentos, gerador, relogio);
        PacienteService service = new PacienteService(pacientes, historico);

        Paciente p1 = service.cadastrarPaciente(
                "PAC-001", "Ana Paula", LocalDate.of(1995, 5, 10), "(79) 99999-0001", "Maria (79) 98888-0001");
        Paciente p2 = service.cadastrarPaciente(
                "PAC-002", "Bruno Costa", LocalDate.of(1988, 3, 22), "(79) 99999-0002", null);

        verificar(p1.isAtivo(), "Paciente p1 deve iniciar ativo.");
        verificar(p2.getContatoEmergencia() == null, "Contato de emergência opcional deve aceitar nulo.");
        verificar(service.quantidadeTotal() == 2, "Devem existir 2 pacientes cadastrados.");
        verificar(historico.consultarUltimaOperacao().getTipo() == TipoOperacao.CADASTRO_PACIENTE,
                "Última operação deve ser CADASTRO_PACIENTE.");

        exigirExcecao(RegraNegocioException.class, () ->
                service.cadastrarPaciente("pac-001", "Duplicado", LocalDate.of(1990, 1, 1), "(79) 90000-0000", null),
                "Deve recusar cadastro com código duplicado (case-insensitive).");
    }

    private static void testarRF02AlteracaoPreservandoCodigoEDesfazer() {
        ListaDuplamenteEncadeada<Paciente> pacientes = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Agendamento> agendamentos = new ListaDuplamenteEncadeada<>();
        GeradorCodigo gerador = new GeradorCodigo();
        RelogioSimulado relogio = new RelogioSimulado(LocalDateTime.of(2026, 12, 20, 10, 0));
        HistoricoService historico = new HistoricoService(pacientes, agendamentos, gerador, relogio);
        PacienteService service = new PacienteService(pacientes, historico);

        service.cadastrarPaciente(
                "PAC-010", "Carlos Silva", LocalDate.of(1985, 7, 15), "(79) 91111-1111", "João");

        Paciente alterado = service.alterarDadosPaciente(
                "PAC-010",
                "Carlos Eduardo Silva",
                LocalDate.of(1985, 7, 16),
                "(79) 92222-2222",
                null,
                "Atualização cadastral");

        verificar("PAC-010".equals(alterado.getCodigo()), "Código único deve ser preservado na alteração.");
        verificar("Carlos Eduardo Silva".equals(alterado.getNome()), "Nome deve ser atualizado.");
        verificar(alterado.getContatoEmergencia() == null, "Contato de emergência deve ser atualizado para null.");
        verificar("Atualização cadastral".equals(historico.consultarUltimaOperacao().getMotivo()),
                "Motivo da alteração deve ser salvo no histórico.");

        historico.desfazerUltimaOperacao();
        Paciente restaurado = service.buscarPorCodigo("PAC-010");
        verificar("Carlos Silva".equals(restaurado.getNome()), "Desfazer deve restaurar o nome anterior.");
        verificar("(79) 91111-1111".equals(restaurado.getTelefone()), "Desfazer deve restaurar o telefone anterior.");
        verificar("João".equals(restaurado.getContatoEmergencia()),
                "Desfazer deve restaurar o contato de emergência anterior.");
    }

    private static void testarRF03ConsultaPorCodigoEPesquisaPorNome() {
        ListaDuplamenteEncadeada<Paciente> pacientes = new ListaDuplamenteEncadeada<>();
        PacienteService service = new PacienteService(pacientes);

        service.cadastrarPaciente("PAC-001", "Maria Oliveira", LocalDate.of(1992, 1, 5), "79999990001", null);
        service.cadastrarPaciente("PAC-002", "Mariana Santos", LocalDate.of(1994, 2, 10), "79999990002", null);
        service.cadastrarPaciente("PAC-003", "Pedro Lima", LocalDate.of(1980, 11, 20), "79999990003", null);

        Paciente encontrado = service.buscarPorCodigo("pac-002");
        verificar("Mariana Santos".equals(encontrado.getNome()), "Busca por código deve localizar paciente.");

        List<Paciente> porNome = service.pesquisarPorNome("maria");
        verificar(porNome.size() == 2, "Pesquisa por 'maria' deve retornar 2 pacientes.");
        verificar("PAC-001".equals(porNome.get(0).getCodigo()), "Primeiro resultado deve ser PAC-001.");
        verificar("PAC-002".equals(porNome.get(1).getCodigo()), "Segundo resultado deve ser PAC-002.");

        exigirExcecao(EntidadeNaoEncontradaException.class, () -> service.buscarPorCodigo("PAC-999"),
                "Deve lançar EntidadeNaoEncontradaException para código inexistente.");
    }

    private static void testarRF04ListagemOrdemInclusaoENavegacaoBidirecional() {
        ListaDuplamenteEncadeada<Paciente> pacientes = new ListaDuplamenteEncadeada<>();
        PacienteService service = new PacienteService(pacientes);

        service.cadastrarPaciente("PAC-001", "Primeiro", LocalDate.of(1990, 1, 1), "1111", null);
        service.cadastrarPaciente("PAC-002", "Segundo", LocalDate.of(1990, 1, 2), "2222", null);
        service.cadastrarPaciente("PAC-003", "Terceiro", LocalDate.of(1990, 1, 3), "3333", null);

        List<Paciente> ida = service.listarDoPrimeiroAoUltimo();
        List<Paciente> volta = service.listarDoUltimoAoPrimeiro();

        verificar(ida.size() == 3 && "PAC-001".equals(ida.get(0).getCodigo())
                && "PAC-003".equals(ida.get(2).getCodigo()), "Listagem direta deve manter ordem de inclusão.");
        verificar(volta.size() == 3 && "PAC-003".equals(volta.get(0).getCodigo())
                && "PAC-001".equals(volta.get(2).getCodigo()), "Listagem reversa deve inverter a ordem.");

        verificar("PAC-002".equals(service.obterPorIndice(1).getCodigo()),
                "Acesso por índice deve permitir navegação bidirecional.");

        ListaDuplamenteEncadeada.NavegadorBidirecional<Paciente> nav = service.criarNavegadorDoInicio();
        verificar("PAC-001".equals(nav.atual().getCodigo()), "Navegador do início deve abrir em PAC-001.");
        verificar("PAC-002".equals(nav.avancar().getCodigo()), "Avançar deve ir para PAC-002.");
        verificar("PAC-001".equals(nav.voltar().getCodigo()), "Voltar deve retornar para PAC-001.");

        ListaDuplamenteEncadeada.NavegadorBidirecional<Paciente> navFim = service.criarNavegadorDoFim();
        verificar("PAC-003".equals(navFim.atual().getCodigo()), "Navegador do fim deve abrir em PAC-003.");
        verificar("PAC-002".equals(navFim.voltar().getCodigo()), "Voltar pelo fim deve ir para PAC-002.");
    }

    private static void testarRF05InativacaoLogicaPreservandoHistorico() {
        ListaDuplamenteEncadeada<Paciente> pacientes = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Especialidade> especialidades = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Profissional> profissionais = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Agendamento> agendamentos = new ListaDuplamenteEncadeada<>();
        GeradorCodigo gerador = new GeradorCodigo();
        RelogioSimulado relogio = new RelogioSimulado(LocalDateTime.of(2026, 12, 20, 10, 0));
        HistoricoService historico = new HistoricoService(pacientes, agendamentos, gerador, relogio);

        PacienteService pacienteService = new PacienteService(pacientes, historico);
        EspecialidadeService especialidadeService = new EspecialidadeService(especialidades, historico);
        ProfissionalService profissionalService = new ProfissionalService(profissionais, especialidades, historico);
        AtendimentoService atendimentoService = new AtendimentoService(
                pacientes, especialidades, profissionais, agendamentos, historico, gerador, relogio);

        Paciente pac = pacienteService.cadastrarPaciente(
                "PAC-050", "Helena Souza", LocalDate.of(1975, 4, 12), "79999995050", null);
        especialidadeService.cadastrarEspecialidade("ESP-01", "Clínica Geral", null);
        profissionalService.cadastrarProfissional("PROF-01", "Dr. Marcos", "ESP-01", true);

        Atendimento at = atendimentoService.registrarChegada("PAC-050", "ESP-01", null);
        atendimentoService.realizarTriagemEEnfileirar(at.getCodigo(), Prioridade.MEDIA);
        atendimentoService.chamarProximoPaciente("ESP-01", "PROF-01");
        atendimentoService.finalizarAtendimento(at.getCodigo(), "Atendimento concluído.");

        pacienteService.inativarPaciente("PAC-050", "Solicitação do paciente");
        verificar(!pac.isAtivo(), "Paciente deve ficar inativo.");
        verificar(pacienteService.quantidadeTotal() == 1, "Remoção lógica não deve remover o nó da lista.");
        verificar(atendimentoService.consultarHistoricoPaciente("PAC-050").size() == 1,
                "Histórico de atendimentos do paciente inativo deve permanecer consultável.");

        exigirExcecao(RegraNegocioException.class, () -> pacienteService.inativarPaciente("PAC-050"),
                "Não deve permitir inativar paciente que já está inativo.");

        historico.desfazerUltimaOperacao();
        verificar(pac.isAtivo(), "Desfazer inativação deve reativar o paciente.");
    }

    private static void testarRF06CadastroProfissionalEDisponibilidade() {
        ListaDuplamenteEncadeada<Especialidade> especialidades = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Profissional> profissionais = new ListaDuplamenteEncadeada<>();
        EspecialidadeService espService = new EspecialidadeService(especialidades);
        ProfissionalService profService = new ProfissionalService(profissionais, especialidades);

        espService.cadastrarEspecialidade("ESP-01", "Cardiologia", "Coração");

        Profissional prof1 = profService.cadastrarProfissional("PROF-01", "Dr. João", "ESP-01", true);
        Profissional prof2 = profService.cadastrarProfissional("PROF-02", "Dra. Beatriz", "ESP-01", false);

        verificar(prof1.isDisponivel(), "prof1 deve estar disponível.");
        verificar(!prof2.isDisponivel(), "prof2 deve iniciar indisponível.");
        verificar(profService.listarDisponiveis().size() == 1, "Deve listar apenas 1 profissional disponível.");

        profService.alterarDisponibilidade("PROF-02", true);
        verificar(profService.listarDisponiveis().size() == 2,
                "Após alterar disponibilidade, ambos devem estar disponíveis.");

        exigirExcecao(RegraNegocioException.class, () ->
                profService.cadastrarProfissional("prof-01", "Outro", "ESP-01", true),
                "Não deve permitir código de profissional duplicado.");
    }

    private static void testarRF07CadastroEspecialidadeEAssociacaoAoProfissional() {
        ListaDuplamenteEncadeada<Especialidade> especialidades = new ListaDuplamenteEncadeada<>();
        ListaDuplamenteEncadeada<Profissional> profissionais = new ListaDuplamenteEncadeada<>();
        EspecialidadeService espService = new EspecialidadeService(especialidades);
        ProfissionalService profService = new ProfissionalService(profissionais, especialidades);

        Especialidade pediatria = espService.cadastrarEspecialidade("ESP-01", "Pediatria", "Infantil");
        Especialidade ortopedia = espService.cadastrarEspecialidade("ESP-02", "Ortopedia", "Ossos");
        Especialidade inativa = espService.cadastrarEspecialidade("ESP-03", "Dermatologia", null);
        espService.inativarEspecialidade("ESP-03");

        exigirExcecao(RegraNegocioException.class, () ->
                espService.cadastrarEspecialidade("esp-01", "Repetida", null),
                "Não deve permitir especialidade com código duplicado.");

        Profissional prof = profService.cadastrarProfissional("PROF-01", "Dr. Lucas", pediatria.getCodigo(), true);
        verificar("Pediatria".equals(prof.getEspecialidade().getNome()), "Especialidade inicial deve ser Pediatria.");

        profService.associarEspecialidade("PROF-01", ortopedia.getCodigo());
        verificar("Ortopedia".equals(prof.getEspecialidade().getNome()),
                "Associação deve atualizar a especialidade do profissional para Ortopedia.");
        verificar(profService.listarPorEspecialidade("ESP-02").size() == 1,
                "Deve localizar o profissional na nova especialidade.");

        exigirExcecao(RegraNegocioException.class, () ->
                profService.associarEspecialidade("PROF-01", inativa.getCodigo()),
                "Não deve permitir associar especialidade inativa.");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }

    private static void exigirExcecao(
            Class<? extends Throwable> tipoEsperado,
            Runnable acao,
            String mensagem) {
        try {
            acao.run();
        } catch (Throwable erro) {
            if (tipoEsperado.isInstance(erro)) {
                return;
            }
            throw new AssertionError(
                    mensagem + " Esperado " + tipoEsperado.getSimpleName()
                            + ", mas lançou " + erro.getClass().getSimpleName(),
                    erro);
        }
        throw new AssertionError(mensagem + " Nenhuma exceção foi lançada.");
    }
}
