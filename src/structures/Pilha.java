package structures;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Pilha genérica que segue estritamente a ordem LIFO (o último que entra é o primeiro que sai).
 *
 * Usa ArrayDeque através da interface Deque em vez da classe antiga Stack do Java.
 * A documentação oficial do Java recomenda essa escolha porque Stack herda de Vector
 * (sincronização desnecessária aqui) e libera acesso por índice, o que quebraria a
 * regra da pilha de mexer apenas no topo. Elementos nulos não são aceitos.
 *
 * @param <T> tipo dos elementos guardados na pilha
 */
public class Pilha<T> {

    private final Deque<T> elementos;

    /**
     * Cria uma pilha vazia.
     * Complexidade: O(1).
     */
    public Pilha() {
        this.elementos = new ArrayDeque<>();
    }

    /**
     * Coloca um elemento no topo da pilha.
     * Complexidade: O(1) amortizado.
     *
     * @param elemento item que vai para o topo da pilha
     * @throws IllegalArgumentException se o elemento for nulo
     */
    public void empilhar(T elemento) {
        if (elemento == null) {
            throw new IllegalArgumentException("Não é permitido empilhar elemento nulo.");
        }
        elementos.push(elemento);
    }

    /**
     * Retira e devolve o elemento do topo da pilha (o registro mais recente).
     * Complexidade: O(1).
     *
     * @return elemento que estava no topo da pilha
     * @throws NoSuchElementException se a pilha estiver vazia
     */
    public T desempilhar() {
        if (elementos.isEmpty()) {
            throw new NoSuchElementException("A pilha está vazia; não há elemento para desempilhar.");
        }
        return elementos.pop();
    }

    /**
     * Mostra quem está no topo da pilha sem retirar da pilha.
     * Complexidade: O(1).
     *
     * @return elemento atual do topo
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
     * Mostra o elemento do topo sem lançar exceção caso a pilha esteja vazia.
     * Complexidade: O(1).
     *
     * @return Optional com o elemento do topo, ou vazio se a pilha estiver vazia
     */
    public Optional<T> consultarTopoOpcional() {
        return Optional.ofNullable(elementos.peek());
    }

    /**
     * Devolve uma cópia imutável dos itens da pilha, do topo (mais recente)
     * até a base (mais antigo), sem alterar a pilha.
     * Complexidade: O(n), onde n é o tamanho da pilha.
     *
     * @return lista imutável ordenada do topo para a base
     */
    public List<T> listarDoTopoParaBase() {
        return List.copyOf(elementos);
    }

    /**
     * Informa quantos elementos estão guardados na pilha.
     * Complexidade: O(1).
     *
     * @return tamanho atual da pilha
     */
    public int tamanho() {
        return elementos.size();
    }

    /**
     * Verifica se a pilha está vazia.
     * Complexidade: O(1).
     *
     * @return true se não houver elementos; false caso contrário
     */
    public boolean estaVazia() {
        return elementos.isEmpty();
    }
}
