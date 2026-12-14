package structures;

import java.util.ArrayDeque;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Queue;
import java.util.function.Predicate;

/**
 * Fila genérica que segue estritamente a ordem FIFO (o primeiro que entra é o primeiro que sai).
 *
 * Usa ArrayDeque por meio da interface Queue do Java porque, para uma fila pura, ela gasta
 * menos memória do que LinkedList (não cria um objeto de nó para cada item) e garante
 * operações rápidas nas pontas. Elementos nulos não são aceitos para evitar ambiguidade
 * ao consultar ou remover itens.
 *
 * @param <T> tipo dos elementos guardados na fila
 */
public class Fila<T> {

    private final Queue<T> elementos;

    /**
     * Cria uma fila vazia.
     * Complexidade: O(1).
     */
    public Fila() {
        this.elementos = new ArrayDeque<>();
    }

    /**
     * Coloca um elemento no final da fila.
     * Complexidade: O(1) amortizado.
     *
     * @param elemento item que vai entrar no fim da fila
     * @throws IllegalArgumentException se o elemento for nulo
     */
    public void enfileirar(T elemento) {
        if (elemento == null) {
            throw new IllegalArgumentException("Não é permitido enfileirar elemento nulo.");
        }
        elementos.offer(elemento);
    }

    /**
     * Retira e devolve o elemento que está na frente da fila.
     * Complexidade: O(1).
     *
     * @return elemento que estava na frente da fila
     * @throws NoSuchElementException se a fila estiver vazia
     */
    public T desenfileirar() {
        T removido = elementos.poll();
        if (removido == null) {
            throw new NoSuchElementException("A fila está vazia; não há elemento para desenfileirar.");
        }
        return removido;
    }

    /**
     * Mostra quem está na frente da fila sem retirar da fila.
     * Complexidade: O(1).
     *
     * @return primeiro elemento da fila
     * @throws NoSuchElementException se a fila estiver vazia
     */
    public T consultarFrente() {
        T frente = elementos.peek();
        if (frente == null) {
            throw new NoSuchElementException("A fila está vazia; não há elemento na frente.");
        }
        return frente;
    }

    /**
     * Mostra quem está na frente da fila sem lançar exceção caso esteja vazia.
     * Complexidade: O(1).
     *
     * @return Optional com o primeiro elemento, ou vazio se não houver ninguém na fila
     */
    public Optional<T> consultarFrenteOpcional() {
        return Optional.ofNullable(elementos.peek());
    }

    /**
     * Verifica se algum item da fila atende ao critério informado, sem alterar a fila.
     * Útil, por exemplo, para impedir que um paciente entre em duas filas ao mesmo tempo.
     * Complexidade: O(n), onde n é o tamanho da fila.
     *
     * @param criterio condição de verificação aplicada aos elementos da fila
     * @return true se encontrar algum item correspondente; false caso contrário
     * @throws IllegalArgumentException se o critério for nulo
     */
    public boolean contem(Predicate<T> criterio) {
        if (criterio == null) {
            throw new IllegalArgumentException("O critério de verificação não pode ser nulo.");
        }
        for (T elemento : elementos) {
            if (criterio.test(elemento)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devolve uma cópia imutável dos itens da fila na ordem da frente para o fim,
     * sem remover ninguém.
     * Complexidade: O(n).
     *
     * @return lista imutável com os elementos atualmente na fila
     */
    public List<T> listarElementos() {
        return List.copyOf(elementos);
    }

    /**
     * Informa quantos elementos estão na fila agora.
     * Complexidade: O(1).
     *
     * @return quantidade de elementos na fila
     */
    public int tamanho() {
        return elementos.size();
    }

    /**
     * Verifica se a fila está vazia.
     * Complexidade: O(1).
     *
     * @return true se não houver elementos; false caso contrário
     */
    public boolean estaVazia() {
        return elementos.isEmpty();
    }
}
