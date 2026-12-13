package test;

import structures.Fila;
import structures.ListaDuplamenteEncadeada;
import structures.ListaDuplamenteEncadeada.NavegadorBidirecional;
import structures.Pilha;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Suíte de testes unitários sem dependências externas para validar contratos,
 * invariantes, casos de borda e exceções das três estruturas de dados do pacote {@code structures}.
 */
public class EstruturasDadosTest {

    /**
     * Registro mutável auxiliar para simular remoção lógica sem exclusão física do nó.
     */
    private static final class ItemSimulado {
        private final String codigo;
        private String nome;
        private boolean ativo;

        private ItemSimulado(String codigo, String nome) {
            this.codigo = codigo;
            this.nome = nome;
            this.ativo = true;
        }

        private String codigo() {
            return codigo;
        }

        private String nome() {
            return nome;
        }

        private boolean isAtivo() {
            return ativo;
        }

        private void inativar() {
            this.ativo = false;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof ItemSimulado outro)) {
                return false;
            }
            return ativo == outro.ativo
                    && Objects.equals(codigo, outro.codigo)
                    && Objects.equals(nome, outro.nome);
        }

        @Override
        public int hashCode() {
            return Objects.hash(codigo, nome, ativo);
        }
    }

    /**
     * Executa todos os cenários de teste das estruturas de dados.
     *
     * @param args argumentos de linha de comando (não utilizados)
     */
    public static void main(String[] args) {
        testarListaInsercaoBuscaAtualizacaoERemocaoLogica();
        testarListaPercursoNosDoisSentidosEImutabilidade();
        testarListaNavegadorBidirecional();
        testarListaExcecoesEValidacoes();

        testarFilaDisciplinaFifoEConsultas();
        testarFilaExcecoesEImutabilidade();

        testarPilhaDisciplinaLifoEConsultas();
        testarPilhaExcecoesEImutabilidade();

        System.out.println("Todos os testes das estruturas de dados passaram com sucesso!");
    }

    private static void testarListaInsercaoBuscaAtualizacaoERemocaoLogica() {
        ListaDuplamenteEncadeada<ItemSimulado> lista = new ListaDuplamenteEncadeada<>();
        verificarVerdadeiro(lista.estaVazia(), "Lista recém-criada deve estar vazia");
        verificarIgual(0, lista.tamanho(), "Tamanho inicial deve ser 0");

        ItemSimulado p1 = new ItemSimulado("P01", "Ana");
        ItemSimulado p2 = new ItemSimulado("P02", "Bruno");
        ItemSimulado p0 = new ItemSimulado("P00", "Zeca");

        lista.inserirNoFim(p1);
        lista.inserirNoFim(p2);
        lista.inserirNoInicio(p0);

        verificarVerdadeiro(!lista.estaVazia(), "Lista com elementos não deve estar vazia");
        verificarIgual(3, lista.tamanho(), "Tamanho esperado após 3 inserções é 3");
        verificarIgual(p0, lista.obterPorIndice(0), "inserirNoInicio deve posicionar no índice 0");
        verificarIgual(p1, lista.obterPorIndice(1), "Elemento no índice 1 incorreto");
        verificarIgual(p2, lista.obterPorIndice(2), "inserirNoFim deve posicionar no último índice");

        verificarVerdadeiro(lista.contem(i -> i.codigo().equals("P01")), "contem deve localizar P01");
        verificarVerdadeiro(!lista.contem(i -> i.codigo().equals("P99")), "contem não deve localizar P99");

        ItemSimulado encontrado = lista.buscarPrimeiro(i -> i.codigo().equals("P02"))
                .orElseThrow(() -> new AssertionError("P02 deveria ter sido encontrado"));
        verificarIgual("Bruno", encontrado.nome(), "Nome de P02 incorreto");

        List<ItemSimulado> filtrados = lista.buscarTodos(i -> i.nome().contains("a") || i.nome().contains("A"));
        verificarIgual(2, filtrados.size(), "buscarTodos deveria encontrar Zeca e Ana");

        ItemSimulado p1Atualizado = new ItemSimulado("P01", "Ana Silva");
        boolean atualizou = lista.atualizar(i -> i.codigo().equals("P01"), p1Atualizado);
        verificarVerdadeiro(atualizou, "atualizar deve retornar true quando encontrar o item");
        verificarIgual("Ana Silva", lista.obterPorIndice(1).nome(), "Nome atualizado não refletido");

        boolean naoAtualizou = lista.atualizar(i -> i.codigo().equals("P99"), p1Atualizado);
        verificarVerdadeiro(!naoAtualizou, "atualizar deve retornar false quando não encontrar");

        boolean inativou = lista.aplicarRemocaoLogica(i -> i.codigo().equals("P02"), ItemSimulado::inativar);
        verificarVerdadeiro(inativou, "Remoção lógica deve retornar true ao localizar elemento");
        verificarIgual(3, lista.tamanho(), "Remoção lógica não deve apagar fisicamente o nó da lista");
        verificarVerdadeiro(!lista.obterPorIndice(2).isAtivo(), "Elemento deve estar marcado como inativo");

        boolean naoInativou = lista.aplicarRemocaoLogica(i -> i.codigo().equals("P99"), ItemSimulado::inativar);
        verificarVerdadeiro(!naoInativou, "Remoção lógica deve retornar false para elemento inexistente");
    }

    private static void testarListaPercursoNosDoisSentidosEImutabilidade() {
        ListaDuplamenteEncadeada<String> lista = new ListaDuplamenteEncadeada<>();
        lista.inserirNoFim("Primeiro");
        lista.inserirNoFim("Segundo");
        lista.inserirNoFim("Terceiro");

        List<String> direto = lista.listarDoPrimeiroAoUltimo();
        List<String> inverso = lista.listarDoUltimoAoPrimeiro();

        verificarIgual(List.of("Primeiro", "Segundo", "Terceiro"), direto, "Percurso direto incorreto");
        verificarIgual(List.of("Terceiro", "Segundo", "Primeiro"), inverso, "Percurso reverso incorreto");

        verificarExcecao(UnsupportedOperationException.class, () -> direto.add("Quarto"),
                "Lista retornada pelo percurso direto deve ser imutável");
        verificarExcecao(UnsupportedOperationException.class, () -> inverso.add("Quarto"),
                "Lista retornada pelo percurso inverso deve ser imutável");
    }

    private static void testarListaNavegadorBidirecional() {
        ListaDuplamenteEncadeada<String> listaVazia = new ListaDuplamenteEncadeada<>();
        verificarExcecao(NoSuchElementException.class, listaVazia::criarNavegadorDoInicio,
                "Navegador do início em lista vazia deve lançar exceção");
        verificarExcecao(NoSuchElementException.class, listaVazia::criarNavegadorDoFim,
                "Navegador do fim em lista vazia deve lançar exceção");

        // Caso de borda: lista com 1 elemento
        ListaDuplamenteEncadeada<String> listaUnitaria = new ListaDuplamenteEncadeada<>();
        listaUnitaria.inserirNoFim("Unico");

        NavegadorBidirecional<String> navInicioUnit = listaUnitaria.criarNavegadorDoInicio();
        verificarIgual("Unico", navInicioUnit.atual(), "Elemento inicial incorreto na lista unitária");
        verificarIgual(0, navInicioUnit.indiceAtual(), "Índice inicial incorreto na lista unitária");
        verificarVerdadeiro(!navInicioUnit.temProximo(), "Lista unitária não deve ter próximo");
        verificarVerdadeiro(!navInicioUnit.temAnterior(), "Lista unitária não deve ter anterior");

        NavegadorBidirecional<String> navFimUnit = listaUnitaria.criarNavegadorDoFim();
        verificarIgual("Unico", navFimUnit.atual(), "Elemento final incorreto na lista unitária");
        verificarIgual(0, navFimUnit.indiceAtual(), "Índice final incorreto na lista unitária");
        verificarVerdadeiro(!navFimUnit.temProximo(), "Lista unitária pelo fim não deve ter próximo");
        verificarVerdadeiro(!navFimUnit.temAnterior(), "Lista unitária pelo fim não deve ter anterior");

        // Alternância constante de direção em lista com múltiplos elementos
        ListaDuplamenteEncadeada<String> lista = new ListaDuplamenteEncadeada<>();
        lista.inserirNoFim("A");
        lista.inserirNoFim("B");
        lista.inserirNoFim("C");
        lista.inserirNoFim("D");

        NavegadorBidirecional<String> nav = lista.criarNavegadorDoInicio();
        verificarIgual("A", nav.atual(), "Início deve ser A");
        verificarIgual(0, nav.indiceAtual(), "Índice de A deve ser 0");
        verificarVerdadeiro(!nav.temAnterior(), "Não há anterior antes de A");
        verificarVerdadeiro(nav.temProximo(), "Há próximo após A");

        verificarIgual("B", nav.avancar(), "Avançar de A deve ir para B");
        verificarIgual(1, nav.indiceAtual(), "Índice de B deve ser 1");

        // Inverte imediatamente (FRENTE -> TRAS): não pode repetir B!
        verificarIgual("A", nav.voltar(), "Voltar de B deve ir para A sem repetir B");
        verificarIgual(0, nav.indiceAtual(), "Índice de A após voltar deve ser 0");
        verificarVerdadeiro(!nav.temAnterior(), "Após voltar a A, não deve haver anterior");
        verificarVerdadeiro(nav.temProximo(), "Após voltar a A, deve haver próximo");

        // Inverte imediatamente (TRAS -> FRENTE): não pode repetir A!
        verificarIgual("B", nav.avancar(), "Avançar de A deve ir para B sem repetir A");
        verificarIgual("C", nav.avancar(), "Avançar de B deve ir para C");
        verificarIgual("D", nav.avancar(), "Avançar de C deve ir para D");
        verificarIgual(3, nav.indiceAtual(), "Índice de D deve ser 3");
        verificarVerdadeiro(!nav.temProximo(), "Em D não deve haver próximo");
        verificarVerdadeiro(nav.temAnterior(), "Em D deve haver anterior");

        verificarExcecao(NoSuchElementException.class, nav::avancar,
                "Avançar além do último elemento deve lançar exceção");

        verificarIgual("C", nav.voltar(), "Voltar de D deve ir para C");
        verificarIgual(2, nav.indiceAtual(), "Índice de C deve ser 2");

        // Navegação iniciando pelo último nó
        NavegadorBidirecional<String> navFim = lista.criarNavegadorDoFim();
        verificarIgual("D", navFim.atual(), "Navegador pelo fim deve iniciar em D");
        verificarIgual(3, navFim.indiceAtual(), "Índice inicial pelo fim deve ser 3");
        verificarVerdadeiro(!navFim.temProximo(), "Pelo fim, D não deve ter próximo");
        verificarVerdadeiro(navFim.temAnterior(), "Pelo fim, D deve ter anterior");
        verificarIgual("C", navFim.voltar(), "Voltar de D pelo fim deve ir para C");
        verificarIgual("D", navFim.avancar(), "Avançar de C pelo fim deve voltar para D");
    }

    private static void testarListaExcecoesEValidacoes() {
        ListaDuplamenteEncadeada<String> lista = new ListaDuplamenteEncadeada<>();
        lista.inserirNoFim("X");

        verificarExcecao(IllegalArgumentException.class, () -> lista.inserirNoFim(null),
                "inserirNoFim(null) deve lançar IllegalArgumentException");
        verificarExcecao(IllegalArgumentException.class, () -> lista.inserirNoInicio(null),
                "inserirNoInicio(null) deve lançar IllegalArgumentException");
        verificarExcecao(IllegalArgumentException.class, () -> lista.buscarPrimeiro(null),
                "buscarPrimeiro(null) deve lançar IllegalArgumentException");
        verificarExcecao(IllegalArgumentException.class, () -> lista.buscarTodos(null),
                "buscarTodos(null) deve lançar IllegalArgumentException");
        verificarExcecao(IllegalArgumentException.class, () -> lista.atualizar(null, "Y"),
                "atualizar com critério nulo deve lançar IllegalArgumentException");
        verificarExcecao(IllegalArgumentException.class, () -> lista.atualizar(s -> true, null),
                "atualizar com elemento nulo deve lançar IllegalArgumentException");
        verificarExcecao(IllegalArgumentException.class, () -> lista.aplicarRemocaoLogica(null, s -> {}),
                "aplicarRemocaoLogica com critério nulo deve lançar IllegalArgumentException");
        verificarExcecao(IllegalArgumentException.class, () -> lista.aplicarRemocaoLogica(s -> true, null),
                "aplicarRemocaoLogica com ação nula deve lançar IllegalArgumentException");
        verificarExcecao(IndexOutOfBoundsException.class, () -> lista.obterPorIndice(-1),
                "obterPorIndice(-1) deve lançar IndexOutOfBoundsException");
        verificarExcecao(IndexOutOfBoundsException.class, () -> lista.obterPorIndice(1),
                "obterPorIndice fora do limite deve lançar IndexOutOfBoundsException");
    }

    private static void testarFilaDisciplinaFifoEConsultas() {
        Fila<String> fila = new Fila<>();
        verificarVerdadeiro(fila.estaVazia(), "Fila nova deve estar vazia");
        verificarVerdadeiro(fila.consultarFrenteOpcional().isEmpty(), "Optional da frente deve ser vazio");

        fila.enfileirar("Paciente 1");
        fila.enfileirar("Paciente 2");
        fila.enfileirar("Paciente 3");

        verificarIgual(3, fila.tamanho(), "Tamanho da fila deve ser 3");
        verificarIgual("Paciente 1", fila.consultarFrente(), "Frente deve ser o primeiro enfileirado");
        verificarIgual("Paciente 1", fila.consultarFrenteOpcional().orElse(""), "Optional deve retornar frente");
        verificarVerdadeiro(fila.contem(s -> s.equals("Paciente 2")), "contem deve localizar Paciente 2");
        verificarVerdadeiro(!fila.contem(s -> s.equals("Paciente 9")), "contem não deve localizar inexistente");

        List<String> snapshot = fila.listarElementos();
        verificarIgual(List.of("Paciente 1", "Paciente 2", "Paciente 3"), snapshot,
                "listarElementos deve manter ordem FIFO sem remover elementos");
        verificarIgual(3, fila.tamanho(), "listarElementos não deve alterar tamanho da fila");

        verificarIgual("Paciente 1", fila.desenfileirar(), "1º desenfileirado deve ser Paciente 1");
        verificarIgual("Paciente 2", fila.desenfileirar(), "2º desenfileirado deve ser Paciente 2");
        verificarIgual("Paciente 3", fila.desenfileirar(), "3º desenfileirado deve ser Paciente 3");
        verificarVerdadeiro(fila.estaVazia(), "Fila deve ficar vazia após retirar todos");
    }

    private static void testarFilaExcecoesEImutabilidade() {
        Fila<String> fila = new Fila<>();

        verificarExcecao(IllegalArgumentException.class, () -> fila.enfileirar(null),
                "enfileirar(null) deve lançar IllegalArgumentException");
        verificarExcecao(IllegalArgumentException.class, () -> fila.contem(null),
                "contem(null) deve lançar IllegalArgumentException");
        verificarExcecao(NoSuchElementException.class, fila::desenfileirar,
                "desenfileirar em fila vazia deve lançar NoSuchElementException");
        verificarExcecao(NoSuchElementException.class, fila::consultarFrente,
                "consultarFrente em fila vazia deve lançar NoSuchElementException");

        fila.enfileirar("A");
        List<String> copia = fila.listarElementos();
        verificarExcecao(UnsupportedOperationException.class, () -> copia.add("B"),
                "Lista retornada por listarElementos deve ser imutável");
    }

    private static void testarPilhaDisciplinaLifoEConsultas() {
        Pilha<String> pilha = new Pilha<>();
        verificarVerdadeiro(pilha.estaVazia(), "Pilha nova deve estar vazia");
        verificarVerdadeiro(pilha.consultarTopoOpcional().isEmpty(), "Optional do topo deve ser vazio");

        pilha.empilhar("Op1: Cadastro");
        pilha.empilhar("Op2: Alteração");
        pilha.empilhar("Op3: Cancelamento");

        verificarIgual(3, pilha.tamanho(), "Tamanho da pilha deve ser 3");
        verificarIgual("Op3: Cancelamento", pilha.consultarTopo(), "Topo deve ser a operação mais recente");
        verificarIgual("Op3: Cancelamento", pilha.consultarTopoOpcional().orElse(""),
                "Optional do topo deve retornar Op3");

        List<String> topoParaBase = pilha.listarDoTopoParaBase();
        verificarIgual(List.of("Op3: Cancelamento", "Op2: Alteração", "Op1: Cadastro"), topoParaBase,
                "listarDoTopoParaBase deve listar da mais recente para a mais antiga");
        verificarIgual(3, pilha.tamanho(), "listarDoTopoParaBase não deve remover elementos");

        verificarIgual("Op3: Cancelamento", pilha.desempilhar(), "1º pop deve ser Op3");
        verificarIgual("Op2: Alteração", pilha.desempilhar(), "2º pop deve ser Op2");
        verificarIgual("Op1: Cadastro", pilha.desempilhar(), "3º pop deve ser Op1");
        verificarVerdadeiro(pilha.estaVazia(), "Pilha deve ficar vazia após desempilhar tudo");
    }

    private static void testarPilhaExcecoesEImutabilidade() {
        Pilha<String> pilha = new Pilha<>();

        verificarExcecao(IllegalArgumentException.class, () -> pilha.empilhar(null),
                "empilhar(null) deve lançar IllegalArgumentException");
        verificarExcecao(NoSuchElementException.class, pilha::desempilhar,
                "desempilhar em pilha vazia deve lançar NoSuchElementException");
        verificarExcecao(NoSuchElementException.class, pilha::consultarTopo,
                "consultarTopo em pilha vazia deve lançar NoSuchElementException");

        pilha.empilhar("Op1");
        List<String> copia = pilha.listarDoTopoParaBase();
        verificarExcecao(UnsupportedOperationException.class, () -> copia.add("Op2"),
                "Lista retornada por listarDoTopoParaBase deve ser imutável");
    }

    private static void verificarIgual(Object esperado, Object obtido, String mensagem) {
        if (!Objects.equals(esperado, obtido)) {
            throw new AssertionError(mensagem + " | Esperado: <" + esperado + "> | Obtido: <" + obtido + ">");
        }
    }

    private static void verificarVerdadeiro(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }

    private static void verificarExcecao(Class<? extends Throwable> tipoEsperado, Runnable acao, String mensagem) {
        try {
            acao.run();
        } catch (Throwable erro) {
            if (tipoEsperado.isInstance(erro)) {
                return;
            }
            throw new AssertionError(mensagem + " | Exceção esperada: " + tipoEsperado.getSimpleName()
                    + " | Obtida: " + erro.getClass().getSimpleName(), erro);
        }
        throw new AssertionError(mensagem + " | Nenhuma exceção foi lançada.");
    }
}
