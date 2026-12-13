package structures;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Estrutura de pilha genérica com disciplina estritamente LIFO (Last-In, First-Out)
 * que encapsula {@link ArrayDeque} através da interface {@link Deque}.
 *
 * <p><strong>Decisão de implementação:</strong> conforme recomendação oficial da documentação
 * do Java, optou-se por {@link ArrayDeque} via {@link Deque} em vez da classe legada
 * {@link java.util.Stack}. A classe {@code Stack} herda de {@link java.util.Vector},
 * impondo sincronização desnecessária em ambiente single-thread e expondo operações por índice
 * que quebram o encapsulamento LIFO. O encapsulamento atual garante que apenas operações
 * no topo sejam acessíveis.</p>
 *
 * <p><strong>Invariantes:</strong></p>
 * <ul>
 *   <li>Toda inserção ocorre exclusivamente no topo da pilha ({@link #empilhar(Object)}).</li>
 *   <li>Toda remoção ocorre exclusivamente pelo topo da pilha ({@link #desempilhar()}).</li>
 *   <li>Elementos {@code null} não são aceitos.</li>
 * </ul>
 *
 * @param <T> tipo dos elementos armazenados na pilha
 */
public class Pilha<T> {

    private final Deque<T> elementos;

    /**
     * Cria uma pilha LIFO vazia.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     */
    public Pilha() {
        this.elementos = new ArrayDeque<>();
    }

    /**
     * Insere um elemento no topo da pilha.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)} amortizado.</p>
     *
     * @param elemento elemento a ser empilhado
     * @throws IllegalArgumentException se {@code elemento} for {@code null}
     */
    public void empilhar(T elemento) {
        if (elemento == null) {
            throw new IllegalArgumentException("Não é permitido empilhar elemento nulo.");
        }
        elementos.push(elemento);
    }

    /**
     * Remove e retorna o elemento localizado no topo da pilha (operação mais recente).
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return o elemento removido do topo da pilha
     * @throws NoSuchElementException se a pilha estiver vazia
     */
    public T desempilhar() {
        if (elementos.isEmpty()) {
            throw new NoSuchElementException("A pilha está vazia; não há elemento para desempilhar.");
        }
        return elementos.pop();
    }

    /**
     * Consulta o elemento no topo da pilha sem removê-lo.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return o elemento atualmente no topo
     * @throws NoSuchElementException se a pilha estiver vazia
     */
    public T consultarTopo() {
        T topo = elementos.peek();
        if (topo == null) {
            throw new NoSuchElementException("A pilha está vazia; não há elemento no topo.");
        }
        return topo;
    }

    /**
     * Consulta o elemento no topo da pilha de forma segura sem lançar exceção quando vazia.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return {@link Optional} com o elemento do topo, ou vazio se a pilha estiver vazia
     */
    public Optional<T> consultarTopoOpcional() {
        return Optional.ofNullable(elementos.peek());
    }

    /**
     * Retorna uma cópia imutável dos elementos da pilha ordenados do topo (mais recente)
     * para a base (mais antigo), sem alterar o estado da pilha.
     *
     * <p><strong>Complexidade:</strong> {@code O(n)}, onde {@code n} é a quantidade de elementos na pilha.</p>
     *
     * @return lista imutável do topo para a base
     */
    public List<T> listarDoTopoParaBase() {
        return List.copyOf(elementos);
    }

    /**
     * Retorna a quantidade atual de elementos na pilha.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return tamanho atual da pilha
     */
    public int tamanho() {
        return elementos.size();
    }

    /**
     * Indica se a pilha está vazia.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return {@code true} se não houver elementos na pilha; {@code false} caso contrário
     */
    public boolean estaVazia() {
        return elementos.isEmpty();
    }
}
