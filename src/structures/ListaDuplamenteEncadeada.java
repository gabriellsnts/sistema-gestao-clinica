package structures;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Estrutura de lista duplamente encadeada genérica que encapsula {@link LinkedList}
 * para expor apenas operações controladas de inserção, busca, atualização, remoção lógica
 * e percurso bidirecional.
 *
 * <p><strong>Decisão de implementação:</strong> o projeto utiliza {@link LinkedList} do JDK
 * (que implementa internamente uma lista duplamente encadeada com ponteiros para o nó anterior
 * e próximo) encapsulada nesta classe para preservar as invariantes da estrutura, impedir
 * modificações arbitrárias externas e documentar explicitamente a complexidade assintótica.</p>
 *
 * <p><strong>Invariantes:</strong></p>
 * <ul>
 *   <li>Elementos {@code null} não são aceitos em nenhuma operação de inserção ou atualização.</li>
 *   <li>A ordem de inclusão é preservada conforme as inserções no início ou no fim.</li>
 *   <li>A remoção lógica altera apenas o estado do elemento armazenado sem desligar o nó da lista.</li>
 * </ul>
 *
 * @param <T> tipo dos elementos armazenados na lista
 */
public class ListaDuplamenteEncadeada<T> {

    private final LinkedList<T> elementos;

    /**
     * Cria uma lista duplamente encadeada vazia.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     */
    public ListaDuplamenteEncadeada() {
        this.elementos = new LinkedList<>();
    }

    /**
     * Insere um elemento no final da lista, preservando a ordem cronológica de inclusão.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)} (acesso direto à cauda da lista duplamente encadeada).</p>
     *
     * @param elemento elemento a ser inserido no fim da lista
     * @throws IllegalArgumentException se {@code elemento} for {@code null}
     */
    public void inserirNoFim(T elemento) {
        validarElementoNaoNulo(elemento, "Não é permitido inserir elemento nulo na lista.");
        elementos.addLast(elemento);
    }

    /**
     * Insere um elemento no início da lista.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)} (acesso direto à cabeça da lista duplamente encadeada).</p>
     *
     * @param elemento elemento a ser inserido no início da lista
     * @throws IllegalArgumentException se {@code elemento} for {@code null}
     */
    public void inserirNoInicio(T elemento) {
        validarElementoNaoNulo(elemento, "Não é permitido inserir elemento nulo na lista.");
        elementos.addFirst(elemento);
    }

    /**
     * Busca o primeiro elemento da lista que satisfaça o critério informado.
     *
     * <p><strong>Complexidade:</strong> {@code O(n)}, onde {@code n} é a quantidade de elementos na lista.</p>
     *
     * @param criterio predicado de busca aplicado sequencialmente do primeiro ao último nó
     * @return {@link Optional} contendo o primeiro elemento correspondente, ou vazio se não encontrado
     * @throws IllegalArgumentException se {@code criterio} for {@code null}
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
     * Busca todos os elementos da lista que satisfaçam o critério informado, mantendo a ordem da lista.
     *
     * <p><strong>Complexidade:</strong> {@code O(n)}, onde {@code n} é a quantidade de elementos na lista.</p>
     *
     * @param criterio predicado de filtragem aplicado a todos os elementos
     * @return lista imutável contendo os elementos correspondentes em ordem de inclusão
     * @throws IllegalArgumentException se {@code criterio} for {@code null}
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
     * Verifica se existe ao menos um elemento na lista que satisfaça o critério informado.
     *
     * <p><strong>Complexidade:</strong> {@code O(n)} no pior caso.</p>
     *
     * @param criterio predicado de verificação
     * @return {@code true} se houver pelo menos um elemento correspondente; {@code false} caso contrário
     * @throws IllegalArgumentException se {@code criterio} for {@code null}
     */
    public boolean contem(Predicate<T> criterio) {
        return buscarPrimeiro(criterio).isPresent();
    }

    /**
     * Substitui o primeiro elemento que satisfizer o critério pelo novo elemento informado.
     *
     * <p><strong>Complexidade:</strong> {@code O(n)} para localizar o nó, com substituição {@code O(1)}
     * diretamente pelo {@link ListIterator}.</p>
     *
     * @param criterio     predicado para localizar o elemento alvo
     * @param novoElemento novo elemento que substituirá o encontrado
     * @return {@code true} se o elemento foi encontrado e atualizado; {@code false} caso contrário
     * @throws IllegalArgumentException se {@code criterio} ou {@code novoElemento} for {@code null}
     */
    public boolean atualizar(Predicate<T> criterio, T novoElemento) {
        validarNaoNulo(criterio, "O critério de atualização não pode ser nulo.");
        validarElementoNaoNulo(novoElemento, "O novo elemento não pode ser nulo.");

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
     * Executa uma remoção lógica no primeiro elemento que satisfizer o critério informado,
     * aplicando a ação de inativação sem remover fisicamente o nó da lista.
     *
     * <p>Essa abordagem preserva a rastreabilidade histórica exigida pelas regras de negócio
     * (como manter históricos de atendimento de pacientes inativos).</p>
     *
     * <p><strong>Complexidade:</strong> {@code O(n)} para localizar o elemento e {@code O(1)} para aplicar a ação
     * (assumindo ação em tempo constante).</p>
     *
     * @param criterio       predicado para localizar o elemento a ser inativado
     * @param acaoInativacao operação aplicada ao elemento localizado para marcá-lo como inativo
     * @return {@code true} se um elemento correspondente foi encontrado e inativado; {@code false} caso contrário
     * @throws IllegalArgumentException se {@code criterio} ou {@code acaoInativacao} for {@code null}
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
     * Obtém o elemento armazenado na posição informada (baseada em zero).
     *
     * <p><strong>Complexidade:</strong> {@code O(n)} (otimizado pela {@link LinkedList} para percorrer
     * a partir da extremidade mais próxima).</p>
     *
     * @param indice índice do elemento desejado ({@code 0 <= indice < tamanho()})
     * @return o elemento na posição solicitada
     * @throws IndexOutOfBoundsException se o índice estiver fora dos limites válidos
     */
    public T obterPorIndice(int indice) {
        if (indice < 0 || indice >= elementos.size()) {
            throw new IndexOutOfBoundsException(
                    "Índice inválido: " + indice + ". Tamanho atual da lista: " + elementos.size() + ".");
        }
        return elementos.get(indice);
    }

    /**
     * Percorre a lista do primeiro ao último elemento, retornando uma cópia imutável nessa ordem.
     *
     * <p><strong>Complexidade:</strong> {@code O(n)}.</p>
     *
     * @return lista imutável com os elementos do início ao fim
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
     * Percorre a lista do último ao primeiro elemento, retornando uma cópia imutável na ordem inversa.
     *
     * <p><strong>Complexidade:</strong> {@code O(n)} usando o encadeamento reverso via {@link ListIterator}.</p>
     *
     * @return lista imutável com os elementos do fim ao início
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
     * Cria um navegador bidirecional posicionado no primeiro elemento da lista,
     * permitindo avançar e retroceder passo a passo nos dois sentidos.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)} para inicialização e para cada passo de navegação.</p>
     *
     * @return navegador posicionado no início da lista
     * @throws NoSuchElementException se a lista estiver vazia
     */
    public NavegadorBidirecional<T> criarNavegadorDoInicio() {
        return new NavegadorBidirecional<>(elementos, true);
    }

    /**
     * Cria um navegador bidirecional posicionado no último elemento da lista,
     * permitindo retroceder e avançar passo a passo nos dois sentidos.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)} para inicialização e para cada passo de navegação.</p>
     *
     * @return navegador posicionado no fim da lista
     * @throws NoSuchElementException se a lista estiver vazia
     */
    public NavegadorBidirecional<T> criarNavegadorDoFim() {
        return new NavegadorBidirecional<>(elementos, false);
    }

    /**
     * Retorna a quantidade atual de nós na lista.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return número total de elementos armazenados
     */
    public int tamanho() {
        return elementos.size();
    }

    /**
     * Indica se a lista está vazia.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return {@code true} se não houver elementos; {@code false} caso contrário
     */
    public boolean estaVazia() {
        return elementos.isEmpty();
    }

    private void validarElementoNaoNulo(T elemento, String mensagem) {
        if (elemento == null) {
            throw new IllegalArgumentException(mensagem);
        }
    }

    private void validarNaoNulo(Object objeto, String mensagem) {
        if (Objects.isNull(objeto)) {
            throw new IllegalArgumentException(mensagem);
        }
    }

    /**
     * Cursor de navegação interativa nos dois sentidos sobre a lista duplamente encadeada.
     *
     * <p><strong>Decisão de implementação:</strong> no Java, chamadas alternadas de
     * {@link ListIterator#next()} e {@link ListIterator#previous()} retornam o mesmo elemento
     * onde o cursor está posicionado. Esta classe controla a última direção de movimento
     * para garantir que {@link #avancar()} e {@link #voltar()} sempre movam exatamente uma
     * posição real sem repetir o elemento atual ao inverter o sentido.</p>
     *
     * <p><strong>Invariante:</strong> não realize inserções estruturais na lista enquanto um navegador
     * estiver ativo; caso contrário, o iterador subjacente falhará imediatamente (fail-fast).</p>
     *
     * @param <E> tipo dos elementos navegados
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
         * Retorna o elemento atualmente selecionado pelo navegador.
         *
         * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
         *
         * @return elemento atual
         */
        public E atual() {
            return atual;
        }

        /**
         * Retorna o índice (baseado em zero) do elemento atualmente selecionado.
         *
         * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
         *
         * @return índice do elemento atual
         */
        public int indiceAtual() {
            return direcao == Direcao.FRENTE ? iterador.previousIndex() : iterador.nextIndex();
        }

        /**
         * Indica se existe um próximo elemento após a posição atual.
         *
         * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
         *
         * @return {@code true} se houver próximo elemento; {@code false} se estiver no último
         */
        public boolean temProximo() {
            if (direcao == Direcao.FRENTE) {
                return iterador.hasNext();
            }
            return iterador.nextIndex() + 1 < lista.size();
        }

        /**
         * Move o navegador uma posição para frente e retorna o novo elemento atual.
         *
         * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
         *
         * @return o próximo elemento da lista
         * @throws NoSuchElementException se o navegador já estiver no último elemento
         */
        public E avancar() {
            if (!temProximo()) {
                throw new NoSuchElementException("Não há próximo elemento após a posição atual.");
            }
            if (direcao == Direcao.TRAS) {
                iterador.next();
            }
            atual = iterador.next();
            direcao = Direcao.FRENTE;
            return atual;
        }

        /**
         * Indica se existe um elemento anterior antes da posição atual.
         *
         * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
         *
         * @return {@code true} se houver elemento anterior; {@code false} se estiver no primeiro
         */
        public boolean temAnterior() {
            if (direcao == Direcao.TRAS) {
                return iterador.hasPrevious();
            }
            return iterador.previousIndex() - 1 >= 0;
        }

        /**
         * Move o navegador uma posição para trás e retorna o novo elemento atual.
         *
         * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
         *
         * @return o elemento anterior da lista
         * @throws NoSuchElementException se o navegador já estiver no primeiro elemento
         */
        public E voltar() {
            if (!temAnterior()) {
                throw new NoSuchElementException("Não há elemento anterior antes da posição atual.");
            }
            if (direcao == Direcao.FRENTE) {
                iterador.previous();
            }
            atual = iterador.previous();
            direcao = Direcao.TRAS;
            return atual;
        }
    }
}
