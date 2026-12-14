package structures;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Lista duplamente encadeada genérica para manter coleções ordenadas com navegação
 * nos dois sentidos (do início ao fim e do fim ao início).
 *
 * Usa LinkedList do próprio Java por baixo, mas expõe apenas as operações controladas
 * que o sistema precisa. Assim evitamos modificações soltas na lista e preservamos
 * duas regras básicas: não aceitar elementos nulos e nunca apagar nós fisicamente
 * quando a regra pedir apenas inativação lógica.
 *
 * @param <T> tipo dos elementos guardados na lista
 */
public class ListaDuplamenteEncadeada<T> {

    private final LinkedList<T> elementos;

    /**
     * Cria uma lista duplamente encadeada vazia.
     * Complexidade: O(1).
     */
    public ListaDuplamenteEncadeada() {
        this.elementos = new LinkedList<>();
    }

    /**
     * Adiciona um elemento no final da lista, mantendo a ordem de cadastro.
     * Complexidade: O(1).
     *
     * @param elemento item a ser inserido no fim da lista
     * @throws IllegalArgumentException se o elemento for nulo
     */
    public void inserirNoFim(T elemento) {
        validarNaoNulo(elemento, "Não é permitido inserir elemento nulo na lista.");
        elementos.addLast(elemento);
    }

    /**
     * Adiciona um elemento no início da lista.
     * Complexidade: O(1).
     *
     * @param elemento item a ser inserido no começo da lista
     * @throws IllegalArgumentException se o elemento for nulo
     */
    public void inserirNoInicio(T elemento) {
        validarNaoNulo(elemento, "Não é permitido inserir elemento nulo na lista.");
        elementos.addFirst(elemento);
    }

    /**
     * Procura e devolve o primeiro elemento que atender ao critério informado.
     * Complexidade: O(n), onde n é a quantidade de elementos na lista.
     *
     * @param criterio condição de busca aplicada do início para o fim
     * @return Optional com o primeiro elemento encontrado, ou vazio se ninguém atender
     * @throws IllegalArgumentException se o critério for nulo
     */
    public Optional<T> buscarPrimeiro(Predicate<T> criterio) {
        validarNaoNulo(criterio, "O critério de busca não pode ser nulo.");
        for (T elemento : elementos) {
            if (criterio.test(elemento)) {
                return Optional.of(elemento);
            }
        }
        return Optional.empty();
    }

    /**
     * Procura todos os elementos que atendem ao critério informado, mantendo a ordem da lista.
     * Complexidade: O(n).
     *
     * @param criterio condição de filtro aplicada a cada elemento
     * @return lista imutável com todos os elementos encontrados
     * @throws IllegalArgumentException se o critério for nulo
     */
    public List<T> buscarTodos(Predicate<T> criterio) {
        validarNaoNulo(criterio, "O critério de busca não pode ser nulo.");
        List<T> encontrados = new ArrayList<>();
        for (T elemento : elementos) {
            if (criterio.test(elemento)) {
                encontrados.add(elemento);
            }
        }
        return List.copyOf(encontrados);
    }

    /**
     * Verifica se existe ao menos um elemento que atende ao critério informado.
     * Complexidade: O(n) no pior caso.
     *
     * @param criterio condição de verificação
     * @return true se encontrar algum elemento correspondente; false caso contrário
     * @throws IllegalArgumentException se o critério for nulo
     */
    public boolean contem(Predicate<T> criterio) {
        return buscarPrimeiro(criterio).isPresent();
    }

    /**
     * Substitui o primeiro elemento que atender ao critério pelo novo elemento informado.
     * Complexidade: O(n) para localizar o nó e O(1) para substituir via ListIterator.
     *
     * @param criterio     condição para encontrar o elemento que será atualizado
     * @param novoElemento novo valor que ficará no lugar do antigo
     * @return true se encontrou e atualizou; false se ninguém atendeu ao critério
     * @throws IllegalArgumentException se o critério ou o novo elemento for nulo
     */
    public boolean atualizar(Predicate<T> criterio, T novoElemento) {
        validarNaoNulo(criterio, "O critério de atualização não pode ser nulo.");
        validarNaoNulo(novoElemento, "O novo elemento não pode ser nulo.");

        ListIterator<T> iterador = elementos.listIterator();
        while (iterador.hasNext()) {
            if (criterio.test(iterador.next())) {
                iterador.set(novoElemento);
                return true;
            }
        }
        return false;
    }

    /**
     * Faz a remoção lógica do primeiro elemento encontrado, aplicando uma ação de inativação
     * sem apagar o nó da lista. Assim o histórico ligado a esse registro continua intacto.
     * Complexidade: O(n) para buscar o elemento e O(1) para executar a inativação.
     *
     * @param criterio       condição para localizar o registro
     * @param acaoInativacao ação que marca o registro encontrado como inativo
     * @return true se encontrou e inativou; false caso contrário
     * @throws IllegalArgumentException se o critério ou a ação for nula
     */
    public boolean aplicarRemocaoLogica(Predicate<T> criterio, Consumer<T> acaoInativacao) {
        validarNaoNulo(criterio, "O critério de remoção lógica não pode ser nulo.");
        validarNaoNulo(acaoInativacao, "A ação de inativação não pode ser nula.");

        Optional<T> encontrado = buscarPrimeiro(criterio);
        if (encontrado.isEmpty()) {
            return false;
        }
        acaoInativacao.accept(encontrado.get());
        return true;
    }

    /**
     * Devolve o elemento que está na posição informada (começando do zero).
     * Complexidade: O(n).
     *
     * @param indice posição desejada (entre 0 e tamanho() - 1)
     * @return elemento armazenado nessa posição
     * @throws IndexOutOfBoundsException se o índice não existir na lista
     */
    public T obterPorIndice(int indice) {
        if (indice < 0 || indice >= elementos.size()) {
            throw new IndexOutOfBoundsException(
                    "Índice inválido: " + indice + ". Tamanho atual da lista: " + elementos.size() + ".");
        }
        return elementos.get(indice);
    }

    /**
     * Percorre a lista do primeiro ao último elemento e devolve uma cópia imutável.
     * Complexidade: O(n).
     *
     * @return lista imutável na ordem do início para o fim
     */
    public List<T> listarDoPrimeiroAoUltimo() {
        List<T> resultado = new ArrayList<>(elementos.size());
        ListIterator<T> iterador = elementos.listIterator(0);
        while (iterador.hasNext()) {
            resultado.add(iterador.next());
        }
        return List.copyOf(resultado);
    }

    /**
     * Percorre a lista do último ao primeiro elemento usando o encadeamento reverso,
     * devolvendo uma cópia imutável nessa ordem.
     * Complexidade: O(n).
     *
     * @return lista imutável na ordem do fim para o início
     */
    public List<T> listarDoUltimoAoPrimeiro() {
        List<T> resultado = new ArrayList<>(elementos.size());
        ListIterator<T> iterador = elementos.listIterator(elementos.size());
        while (iterador.hasPrevious()) {
            resultado.add(iterador.previous());
        }
        return List.copyOf(resultado);
    }

    /**
     * Cria um navegador interativo começando pelo primeiro elemento da lista.
     * Complexidade: O(1) para iniciar e O(1) para avançar ou voltar um item.
     *
     * @return navegador posicionado no início da lista
     * @throws NoSuchElementException se a lista estiver vazia
     */
    public NavegadorBidirecional<T> criarNavegadorDoInicio() {
        return new NavegadorBidirecional<>(elementos, true);
    }

    /**
     * Cria um navegador interativo começando pelo último elemento da lista.
     * Complexidade: O(1) para iniciar e O(1) para avançar ou voltar um item.
     *
     * @return navegador posicionado no fim da lista
     * @throws NoSuchElementException se a lista estiver vazia
     */
    public NavegadorBidirecional<T> criarNavegadorDoFim() {
        return new NavegadorBidirecional<>(elementos, false);
    }

    /**
     * Informa quantos elementos estão guardados na lista.
     * Complexidade: O(1).
     *
     * @return quantidade atual de elementos
     */
    public int tamanho() {
        return elementos.size();
    }

    /**
     * Verifica se a lista não tem nenhum elemento.
     * Complexidade: O(1).
     *
     * @return true se estiver vazia; false caso contrário
     */
    public boolean estaVazia() {
        return elementos.isEmpty();
    }

    private void validarNaoNulo(Object valor, String mensagem) {
        if (valor == null) {
            throw new IllegalArgumentException(mensagem);
        }
    }

    /**
     * Cursor para navegar passo a passo nos dois sentidos da lista.
     *
     * No Java, alternar next() e previous() direto no ListIterator faz ele devolver o mesmo
     * elemento antes de mudar de posição. Para evitar isso no menu do usuário, esta classe
     * guarda a última direção usada e ajusta o cursor automaticamente na troca de sentido.
     *
     * Regra de uso: não adicione nem remova itens da lista enquanto estiver navegando,
     * pois o iterador interno interrompe a navegação com erro ao detectar alteração externa.
     *
     * @param <E> tipo dos elementos percorridos pelo navegador
     */
    public static final class NavegadorBidirecional<E> {

        private enum Direcao {
            FRENTE,
            TRAS
        }

        private final LinkedList<E> lista;
        private final ListIterator<E> iterador;
        private E atual;
        private Direcao direcao;

        private NavegadorBidirecional(LinkedList<E> lista, boolean iniciarNoComeco) {
            if (lista.isEmpty()) {
                throw new NoSuchElementException("A lista está vazia; não é possível iniciar a navegação.");
            }
            this.lista = lista;
            if (iniciarNoComeco) {
                this.iterador = lista.listIterator(0);
                this.atual = iterador.next();
                this.direcao = Direcao.FRENTE;
            } else {
                this.iterador = lista.listIterator(lista.size());
                this.atual = iterador.previous();
                this.direcao = Direcao.TRAS;
            }
        }

        /**
         * Devolve o elemento onde o navegador está parado agora.
         * Complexidade: O(1).
         *
         * @return elemento atual
         */
        public E atual() {
            return atual;
        }

        /**
         * Devolve a posição (começando do zero) do elemento atual.
         * Complexidade: O(1).
         *
         * @return índice atual na lista
         */
        public int indiceAtual() {
            return direcao == Direcao.FRENTE ? iterador.previousIndex() : iterador.nextIndex();
        }

        /**
         * Verifica se existe mais algum elemento depois do atual.
         * Complexidade: O(1).
         *
         * @return true se puder avançar; false se já estiver no último
         */
        public boolean temProximo() {
            if (direcao == Direcao.FRENTE) {
                return iterador.hasNext();
            }
            return iterador.nextIndex() + 1 < lista.size();
        }

        /**
         * Anda uma posição para frente e devolve o novo elemento atual.
         * Complexidade: O(1).
         *
         * @return próximo elemento da lista
         * @throws NoSuchElementException se já estiver no último elemento
         */
        public E avancar() {
            if (!temProximo()) {
                throw new NoSuchElementException("Não há próximo elemento após a posição atual.");
            }
            // Ao trocar de trás para frente, o próximo next() ainda aponta para o item atual;
            // por isso avançamos uma vez para pular ele antes de ir para o seguinte.
            if (direcao == Direcao.TRAS) {
                iterador.next();
            }
            atual = iterador.next();
            direcao = Direcao.FRENTE;
            return atual;
        }

        /**
         * Verifica se existe algum elemento antes do atual.
         * Complexidade: O(1).
         *
         * @return true se puder voltar; false se já estiver no primeiro
         */
        public boolean temAnterior() {
            if (direcao == Direcao.TRAS) {
                return iterador.hasPrevious();
            }
            return iterador.previousIndex() - 1 >= 0;
        }

        /**
         * Volta uma posição para trás e devolve o novo elemento atual.
         * Complexidade: O(1).
         *
         * @return elemento anterior da lista
         * @throws NoSuchElementException se já estiver no primeiro elemento
         */
        public E voltar() {
            if (!temAnterior()) {
                throw new NoSuchElementException("Não há elemento anterior antes da posição atual.");
            }
            // Ao trocar de frente para trás, o próximo previous() ainda aponta para o item atual;
            // por isso recuamos uma vez para pular ele antes de pegar o anterior.
            if (direcao == Direcao.FRENTE) {
                iterador.previous();
            }
            atual = iterador.previous();
            direcao = Direcao.TRAS;
            return atual;
        }
    }
}
