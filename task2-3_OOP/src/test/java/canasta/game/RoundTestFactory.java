
package canasta.game;

import canasta.model.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Фабрика для создания объектов, используемых в тестах Round.
 * Централизует создание игроков, команд и раунда.
 */
class RoundTestFactory {

    /**
     * Создаёт стандартный набор игроков, команд и новый раунд.
     *
     * Порядок игроков: Север, Восток, Юг, Запад.
     * Север и Юг входят в команду А, Восток и Запад — в команду Б.
     *
     * @param seed начальное значение генератора случайных чисел
     * @return набор объектов для тестирования раунда
     */
    static RoundBlock create(long seed) {
        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        List<Player> players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        List<Team> teams = List.of(teamA, teamB);

        Map<Team, Integer> teamScores = Map.of(teamA, 0, teamB, 0);

        Round round = new Round(players, teams, teamScores, new Random(seed));

        return new RoundBlock(players, teams, teamScores, round);
    }

    /**
     * Создаёт раунд с заранее подготовленной рукой Севера.
     *
     * Карты начального сброса указываются в порядке извлечения
     * из колоды. Последняя карта должна быть обычной картой.
     *
     * @param seed начальное значение генератора случайных чисел
     * @param northHand 11 карт, которые получит Север
     * @param initialDiscardDrawOrder карты для начального сброса
     * @return набор объектов для тестирования раунда
     */
    static RoundBlock createWithNorthHand(long seed, List<Card> northHand, List<Card> initialDiscardDrawOrder) {
        if (northHand == null || northHand.size() != 11) {
            throw new IllegalArgumentException("North must receive exactly 11 cards");
        }

        if (northHand.stream().anyMatch(card -> card == null || card.isRedThree())) {
            throw new IllegalArgumentException(
                    "North's hand cannot contain null or red threes"
            );
        }

        if (northHand.stream().distinct().count() != northHand.size()) {
            throw new IllegalArgumentException("North's hand cannot contain duplicate cards");
        }

        if (initialDiscardDrawOrder == null || initialDiscardDrawOrder.isEmpty() || initialDiscardDrawOrder.stream().anyMatch(card -> card == null)) {
            throw new IllegalArgumentException("Initial discard sequence cannot be null or empty");
        }

        Card lastDiscardCard = initialDiscardDrawOrder.get(initialDiscardDrawOrder.size() - 1);

        if (lastDiscardCard.isRedThree() || lastDiscardCard.isWild() || lastDiscardCard.isBlackThree()) {
            throw new IllegalArgumentException("The last initial discard card must be an ordinary card");
        }

        if (initialDiscardDrawOrder.stream().distinct().count() != initialDiscardDrawOrder.size()) {
            throw new IllegalArgumentException(
                    "Initial discard sequence cannot contain duplicate cards"
            );
        }

        List<Card> remainingCards = createStandardCards();

        // Убираем карты, заранее назначенные Северу.
        for (Card card : northHand) {
            if (!remainingCards.remove(card)) {
                throw new IllegalArgumentException("Card does not belong to the standard deck: " + card);
            }
        }

        // Убираем карты, предназначенные для начального сброса.
        for (Card card : initialDiscardDrawOrder) {
            if (!remainingCards.remove(card)) {
                throw new IllegalArgumentException("Card does not belong to the standard deck: " + card);
            }
        }

        // Выбираем 33 карты для остальных трёх игроков.
        // Красные тройки пока оставляем в колоде, чтобы они не повлияли на заранее заданную раздачу.
        List<Card> opponentCards = new ArrayList<>();

        for (Card card : remainingCards) {
            if (!card.isRedThree()) {
                opponentCards.add(card);
            }
        }

        Collections.shuffle(opponentCards, new Random(seed));

        if (opponentCards.size() < 33) {
            throw new IllegalArgumentException("Not enough cards for the other players");
        }

        List<Card> drawOrder = new ArrayList<>();
        int opponentCardIndex = 0;

        // Формируем точный порядок раздачи:
        // Север, Восток, Юг, Запад.
        for (int cardNumber = 0; cardNumber < 11; cardNumber++) {
            drawOrder.add(northHand.get(cardNumber));

            for (int playerNumber = 0; playerNumber < 3; playerNumber++) {
                Card card = opponentCards.get(opponentCardIndex++);
                drawOrder.add(card);
                remainingCards.remove(card);
            }
        }

        // Добавляем карты начального сброса.
        drawOrder.addAll(initialDiscardDrawOrder);

        // Перемешиваем оставшуюся часть колоды.
        Collections.shuffle(remainingCards, new Random(seed + 1));
        drawOrder.addAll(remainingCards);

        // Колода выдаёт карты с конца списка.
        Collections.reverse(drawOrder);

        Deck deck = new Deck(drawOrder);

        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        List<Player> players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        List<Team> teams = List.of(teamA, teamB);

        Map<Team, Integer> teamScores = Map.of(teamA, 0, teamB, 0);

        Round round = new Round(players, teams, teamScores, deck, new DiscardPile());

        return new RoundBlock(players, teams, teamScores, round);
    }

    /**
     * Создаёт раунд с заранее подготовленными руками нескольких игроков.
     *
     * Индексы игроков:
     * 0 — Север, 1 — Восток, 2 — Юг, 3 — Запад.
     *
     * Для игроков, чьи руки не заданы, карты выбираются автоматически.
     *
     * @param seed начальное значение генератора случайных чисел
     * @param preparedHands заранее подготовленные руки игроков
     * @param initialDiscardDrawOrder карты для начального сброса
     * @return набор объектов для тестирования раунда
     */
    static RoundBlock createWithPlayerHands(long seed, Map<Integer, List<Card>> preparedHands, List<Card> initialDiscardDrawOrder) {
        if (preparedHands == null) {
            throw new IllegalArgumentException("Prepared hands cannot be null");
        }

        if (initialDiscardDrawOrder == null || initialDiscardDrawOrder.isEmpty() || initialDiscardDrawOrder.stream().anyMatch(card -> card == null)) {
            throw new IllegalArgumentException("Initial discard sequence cannot be null or empty");
        }

        Card lastDiscardCard = initialDiscardDrawOrder.get(initialDiscardDrawOrder.size() - 1);

        if (lastDiscardCard.isRedThree() || lastDiscardCard.isWild() || lastDiscardCard.isBlackThree()) {
            throw new IllegalArgumentException("The last initial discard card must be an ordinary card");
        }

        if (initialDiscardDrawOrder.stream().distinct().count() != initialDiscardDrawOrder.size()) {
            throw new IllegalArgumentException("Initial discard sequence cannot contain duplicate cards");
        }

        // Создаём четыре пустые руки.
        List<List<Card>> hands = new ArrayList<>();

        for (int i = 0; i < 4; i++) {
            hands.add(new ArrayList<>());
        }

        // Запоминаем все карты, которые уже назначены.
        List<Card> reservedCards = new ArrayList<>(initialDiscardDrawOrder);

        // Раскладываем заранее подготовленные руки.
        for (Map.Entry<Integer, List<Card>> entry : preparedHands.entrySet()) {
            Integer playerIndex = entry.getKey();
            List<Card> hand = entry.getValue();

            if (playerIndex == null || playerIndex < 0 || playerIndex > 3) {
                throw new IllegalArgumentException("Invalid player index");
            }

            if (hand == null || hand.size() != 11) {
                throw new IllegalArgumentException("Every prepared hand must contain exactly 11 cards");
            }

            if (hand.stream().anyMatch(card -> card == null || card.isRedThree())) {
                throw new IllegalArgumentException("Prepared hands cannot contain null or red threes");
            }

            if (hand.stream().distinct().count() != hand.size()) {
                throw new IllegalArgumentException("A prepared hand cannot contain duplicate cards");
            }

            for (Card card : hand) {
                if (reservedCards.contains(card)) {
                    throw new IllegalArgumentException("The same physical card cannot be used more than once");
                }

                reservedCards.add(card);
            }

            hands.set(playerIndex, new ArrayList<>(hand));
        }

        // Создаём стандартную колоду и убираем уже назначенные карты.
        List<Card> remainingCards = createStandardCards();

        for (Card card : reservedCards) {
            if (!remainingCards.remove(card)) {
                throw new IllegalArgumentException("Card does not belong to the standard deck: " + card);
            }
        }

        // Подготавливаем карты для заполнения остальных рук.
        List<Card> availableCards = new ArrayList<>();

        for (Card card : remainingCards) {
            if (!card.isRedThree()) {
                availableCards.add(card);
            }
        }

        Collections.shuffle(availableCards, new Random(seed));

        int availableCardIndex = 0;

        // Заполняем каждую руку до 11 карт.
        for (int playerIndex = 0; playerIndex < 4; playerIndex++) {
            List<Card> hand = hands.get(playerIndex);

            while (hand.size() < 11) {
                if (availableCardIndex >= availableCards.size()) {
                    throw new IllegalArgumentException("Not enough cards to prepare all players' hands");
                }

                Card card = availableCards.get(availableCardIndex);

                hand.add(card);
                remainingCards.remove(card);

                availableCardIndex++;
            }
        }

        // Формируем порядок раздачи:
        // Север, Восток, Юг, Запад.
        List<Card> drawOrder = new ArrayList<>();

        for (int cardNumber = 0; cardNumber < 11; cardNumber++) {
            for (int playerIndex = 0; playerIndex < 4; playerIndex++) {
                drawOrder.add(hands.get(playerIndex).get(cardNumber));
            }
        }

        // Добавляем карты начального сброса.
        drawOrder.addAll(initialDiscardDrawOrder);

        // Перемешиваем оставшуюся часть колоды.
        Collections.shuffle(remainingCards, new Random(seed + 1));
        drawOrder.addAll(remainingCards);

        // Колода выдаёт карты с конца списка.
        Collections.reverse(drawOrder);

        Deck deck = new Deck(drawOrder);

        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        List<Player> players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        List<Team> teams = List.of(teamA, teamB);

        Map<Team, Integer> teamScores = Map.of(teamA, 0, teamB, 0);

        Round round = new Round(players, teams, teamScores, deck, new DiscardPile());

        return new RoundBlock(players, teams, teamScores, round);
    }


    /**
     * Создаёт все карты двух стандартных колод с четырьмя джокерами.
     *
     */
    private static List<Card> createStandardCards() {
        List<Card> cards = new ArrayList<>();

        int id = 0;

        for (int deckNumber = 0; deckNumber < 2; deckNumber++) {
            for (Rank rank : Rank.values()) {
                if (rank != Rank.JOKER) {
                    for (Suit suit : Suit.values()) {
                        cards.add(new Card(id, rank, suit, null));
                        id++;
                    }
                }
            }

            cards.add(new Card(id, Rank.JOKER, null, JokerColor.RED));
            id++;

            cards.add(new Card(id, Rank.JOKER, null, JokerColor.BLACK));
            id++;
        }

        return cards;
    }

    /**
     * Возвращает конкретную физическую карту из стандартной колоды.
     *
     * @param rank достоинство карты
     * @param suit масть карты
     * @param deckCopyIndex номер экземпляра: 0 (карта из первой колоды) или 1 (карта из второй колоды)
     */
    static Card card(Rank rank, Suit suit, int deckCopyIndex) {
        if (rank == null || rank == Rank.JOKER || suit == null) {
            throw new IllegalArgumentException("Invalid regular card parameters");
        }

        if (deckCopyIndex < 0 || deckCopyIndex > 1) {
            throw new IllegalArgumentException("Copy number must be 0 or 1");
        }

        return createStandardCards().stream().filter(card -> card.getRank() == rank).filter(card -> card.getSuit() == suit).skip(deckCopyIndex).findFirst().orElseThrow();
    }

    /**
     * Возвращает конкретного джокера из стандартной колоды.
     *
     * @param color цвет джокера
     * @param deckCopyIndex номер экземпляра: 0 (джокер из первой колоды) или 1 (джокер из второйколоды) (можно вернуть 2 физических разных джокера одного цвета, потому что у нас 2 колоды, в каждой по 2 джокера)
     */
    static Card joker(JokerColor color, int deckCopyIndex) {
        if (color == null || deckCopyIndex < 0 || deckCopyIndex > 1) {
            throw new IllegalArgumentException("Invalid joker parameters");
        }

        return createStandardCards().stream().filter(card -> card.getRank() == Rank.JOKER).filter(card -> card.getJokerColor() == color).skip(deckCopyIndex).findFirst().orElseThrow();
    }

    /**
     * Хранит объекты, созданные фабрикой для одного теста.
     */
    record RoundBlock(
            List<Player> players,
            List<Team> teams,
            Map<Team, Integer> teamScores,
            Round round
    ) {
    }
}
