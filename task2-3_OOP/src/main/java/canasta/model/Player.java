package canasta.model;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

public class Player {
    private final int id;
    private final String name;
    private final List<Card> hand;

    /**
     * Представляет игрока в игре Канаста.
     * Игрок управляет картами в своей руке.
     * @throws IllegalArgumentException если id отрицательный,
     * имя игрока null или вообще пустое
     */
    public Player(int id, String name) {
        if (id < 0) {
            throw new IllegalArgumentException("Player id cannot be negative");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Player name cannot be null or blank");
        }

        this.id = id;
        this.name = name;
        this.hand = new ArrayList<>();
    }

    /**
     * Возвращает идентификатор игрока.
     *
     * @return идентификатор игрока
     */
    public int getId() {
        return id;
    }

    /**
     * Возвращает имя игрока.
     *
     * @return имя игрока
     */
    public String getName() {
        return name;
    }

    /**
     * Возвращает неизменяемый список карт игрока
     *
     * @return список карт на руке игрока
     */
    public List<Card> getHand() {
        return List.copyOf(hand);
    }

    /**
     * Возвращает карты игрока, отсортированные по достоинству, масти и идентификатору карты.
     *
     * Для сортировки используется CardComparator
     * Исходный список карт игрока при этом не изменяется.
     *
     * @return новый список карт, отсортированный по заданным критериям
     */
    public List<Card> getSortedHand() {
        List<Card> sortedCards = new ArrayList<>(hand);
        sortedCards.sort(new CardComparator());
        return sortedCards;
    }

    /**
     * Добавляет карту в руку игрока.
     *
     * @param card карта для добавления
     * @throws IllegalArgumentException если карта равна null
     */
    public void addCard(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null");
        }

        hand.add(card);
    }

    /**
     * Удаляет карту из руки игрока.
     *
     * @param card карта для удаления
     * @throws IllegalArgumentException если карта равна null
     * @throws NoSuchElementException если карта отсутствует в руке
     */
    public void removeCard(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null");
        }
        if (!hand.contains(card)) {
            throw new NoSuchElementException("Card is not in player's hand");
        }

        hand.remove(card);
    }

    /**
     * Удаляет все карты из руки игрока.
     */
    public void clearHand() {
        hand.clear();
    }

    /**
     * Возвращает количество карт на руке игрока.
     *
     * @return количество карт
     */
    public int getHandSize() {
        return hand.size();
    }

    /**
     * Проверяет, пуста ли рука игрока.
     *
     * @return true, если рука пуста
     */
    public boolean isHandEmpty() {
        return hand.isEmpty();
    }

    /**
     * Сравнивает игроков по id.
     *
     * @param obj объект для сравнения
     * @return true, если все характеристики игроков совпадают
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }

        Player player = (Player) obj;
        return id == player.id;
    }

    /**
     * Вычисляет хеш-код по характеристикам игроков, используемым в equals.
     *
     * @return хеш-код карты
     */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    /**
     * Восстанавливает игрока из сохранённых данных.
     *
     * @param id идентификатор игрока
     * @param name имя игрока
     * @param hand карты на руке
     * @return восстановленный игрок
     */
    public static Player restore(int id, String name, List<Card> hand) {
        if (hand == null) {
            throw new IllegalArgumentException("Hand cannot be null");
        }

        Player player = new Player(id, name);

        for (Card card : hand) {
            player.addCard(card);
        }

        return player;
    }


}
