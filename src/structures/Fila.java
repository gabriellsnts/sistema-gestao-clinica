package structures;

import java.util.ArrayDeque;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.function.Predicate;

/**
 * Estrutura de fila genérica com disciplina estritamente FIFO (First-In, First-Out)
 * que encapsula {@link ArrayDeque} através da interface {@link Queue}.
 *
 * <p><strong>Decisão de implementação:</strong> {@link ArrayDeque} é preferida a
 * {@link java.util.LinkedList} para filas puras por apresentar menor sobrecarga de memória
 * (sem alocação de nós individuais) e melhor localidade de cache, mantendo operações
 * nas extremidades em tempo constante.</p>
 *
 * <p><strong>Invariantes:</strong></p>
 * <ul>
 *   <li>Toda inclusão ocorre exclusivamente no final da fila ({@link #enfileirar(Object)}).</li>
 *   <li>Toda remoção ocorre exclusivamente pela frente da fila ({@link #desenfileirar()}).</li>
 *   <li>Elementos {@code null} não são aceitos (o que evita ambiguidades na interface {@link Queue}).</li>
 * </ul>
 *
 * @param <T> tipo dos elementos armazenados na fila
 */
public class Fila<T> {

    private final Queue<T> elementos;

    /**
     * Cria uma fila FIFO vazia.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     */
    public Fila() {
        this.elementos = new ArrayDeque<>();
    }

    /**
     * Insere um elemento no final da fila.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)} amortizado (redimensionamento ocasional do array circular).</p>
     *
     * @param elemento elemento a ser adicionado ao fim da fila
     * @throws IllegalArgumentException se {@code elemento} for {@code null}
     */
    public void enfileirar(T elemento) {
        if (elemento == null) {
            throw new IllegalArgumentException("Não é permitido enfileirar elemento nulo.");
        }
        elementos.offer(elemento);
    }

    /**
     * Remove e retorna o elemento que está na frente da fila.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return o elemento removido da frente da fila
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
     * Consulta o elemento que está na frente da fila sem removê-lo.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return o elemento na frente da fila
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
     * Consulta o elemento na frente da fila de forma segura sem lançar exceção quando vazia.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return {@link Optional} com o elemento da frente, ou vazio se a fila estiver vazia
     */
    public Optional<T> consultarFrenteOpcional() {
        return Optional.ofNullable(elementos.peek());
    }

    /**
     * Verifica se existe algum elemento na fila que satisfaça o critério informado,
     * sem alterar a ordem nem remover itens.
     *
     * <p>Útil para regras de negócio como impedir que um paciente entre em duas filas
     * simultaneamente.</p>
     *
     * <p><strong>Complexidade:</strong> {@code O(n)} no pior caso, onde {@code n} é o tamanho da fila.</p>
     *
     * @param criterio predicado de verificação aplicado aos elementos da fila
     * @return {@code true} se algum elemento atender ao critério; {@code false} caso contrário
     * @throws IllegalArgumentException se {@code criterio} for {@code null}
     */
    public boolean contem(Predicate<T> criterio) {
        if (Objects.isNull(criterio)) {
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
     * Retorna uma cópia imutável dos elementos da fila na ordem de atendimento (da frente para o fim),
     * sem modificar a fila original.
     *
     * <p><strong>Complexidade:</strong> {@code O(n)}.</p>
     *
     * @return lista imutável com os elementos atualmente enfileirados
     */
    public List<T> listarElementos() {
        return List.copyOf(elementos);
    }

    /**
     * Retorna a quantidade atual de elementos aguardando na fila.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return tamanho atual da fila
     */
    public int tamanho() {
        return elementos.size();
    }

    /**
     * Indica se a fila está vazia.
     *
     * <p><strong>Complexidade:</strong> {@code O(1)}.</p>
     *
     * @return {@code true} se não houver elementos na fila; {@code false} caso contrário
     */
    public boolean estaVazia() {
        return elementos.isEmpty();
    }
}
