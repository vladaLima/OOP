package canasta.game;

import canasta.model.*;
import canasta.replay.ActionLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RoundTest {
    private List<Player> players;
    private List<Team> teams;
    private Map<Team, Integer> teamScores;
    private Round round;

    @BeforeEach
    void setUp() {
        RoundTestFactory.RoundBlock block = RoundTestFactory.create(42);

        players = block.players();
        teams = block.teams();
        teamScores = block.teamScores();
        round = block.round();
    }

    @Test
    @DisplayName("Конструктор должен отклонять некорректное количество игроков." +
            "Для раунда обязательно нужны ровно 4 игрока.")
    void constructorShouldRejectInvalidPlayersCount() {
        assertThrows(IllegalArgumentException.class, () -> new Round(players.subList(0, 3), teams, teamScores, new Random(42), new ActionLog()));
    }

    @Test
    @DisplayName("После запуска каждому игроку раздаётся по 11 карт, а первым ходит Север")
    void startShouldDealCardsAndSetFirstPlayer() {
        round.start();

        for (Player player : players) {
            assertEquals(11, player.getHandSize());
        }

        assertEquals(players.get(0), round.getCurrentPlayer());
    }

    @Test
    @DisplayName("Повторный запуск уже начатого раунда должен быть запрещён")
    void startShouldNotBeAllowedTwice() {
        round.start();

        assertThrows(IllegalStateException.class, () -> round.start());
    }

    @Test
    @DisplayName("Игрок должен получить карту из прикупа после выполнения взятия")
    void drawFromDeckShouldAddCardToCurrentPlayerHand() {
        round.start();

        Player currentPlayer = round.getCurrentPlayer();
        int handSizeBefore = currentPlayer.getHandSize();

        round.drawFromDeck();

        assertEquals(handSizeBefore + 1, currentPlayer.getHandSize());
    }

    @Test
    @DisplayName("Игрок не может взять карту из прикупа дважды за один ход")
    void drawFromDeckShouldNotBeAllowedTwiceInOneTurn() {
        round.start();
        round.drawFromDeck();

        assertThrows(IllegalStateException.class, () -> round.drawFromDeck());
    }

    @Test
    @DisplayName("Игрок не может сбросить карту до того, как взял карту в текущем ходу")
    void discardCardShouldNotBeAllowedBeforeDrawing() {
        round.start();

        Card card = players.get(0).getHand().get(0);

        assertThrows(IllegalStateException.class, () -> round.discardCard(card));
    }

    @Test
    @DisplayName("Проверка возможности взять сброс должна отклонять недопустимое достоинство комбинации." +
            "Двойки, тройки и джокеры не могут быть достоинством натуральной комбинации.")
    void canTakeDiscardPileShouldRejectInvalidRank() {
        round.start();

        assertThrows(IllegalArgumentException.class, () -> round.canTakeDiscardPile(Rank.TWO));
        assertThrows(IllegalArgumentException.class, () -> round.canTakeDiscardPile(Rank.THREE));
        assertThrows(IllegalArgumentException.class, () -> round.canTakeDiscardPile(Rank.JOKER));
        assertThrows(IllegalArgumentException.class, () -> round.canTakeDiscardPile(null));
    }

    @Test
    @DisplayName("Нельзя выложить комбинацию, если необходимые карты отсутствуют в руке игрока")
    void createMeldShouldRejectCardsNotInPlayerHand() {
        round.start();
        round.drawFromDeck();

        List<Card> cards = List.of(
                new Card(1000, Rank.FOUR, Suit.HEARTS, null),
                new Card(1001, Rank.FOUR, Suit.DIAMONDS, null),
                new Card(1002, Rank.FOUR, Suit.CLUBS, null)
        );

        Meld meld = new Meld(Rank.FOUR, cards);

        assertThrows(IllegalArgumentException.class, () -> round.createMeld(List.of(meld)));
    }

    @Test
    @DisplayName("Результаты раунда нельзя получить до его завершения")
    void getRoundResultsShouldRejectUnfinishedRound() {
        round.start();

        assertThrows(IllegalStateException.class, () -> round.getRoundResults());
    }

    /**
     * Имитирует простой ход текущего игрока:
     * берёт карту из прикупа и сбрасывает одну карту из руки.
     */
    private void makeSimpleTurn() {
        Player currentPlayer = round.getCurrentPlayer();

        round.drawFromDeck();

        Card cardToDiscard = currentPlayer.getHand().get(0);

        round.discardCard(cardToDiscard);
    }

    /**
     * Выполняет заданное количество последовательных ходов.
     *
     * Каждый следующий ход выполняет игрок, которому передалось управление
     * после завершения предыдущего хода.
     *
     * @param turns количество ходов для выполнения
     */
    private void playSeveralTurns(int turns) {
        for (int i = 0; i < turns; i++) {
            makeSimpleTurn();
        }
    }

    @Test
    @DisplayName("После завершения хода управление должно переходить следующему игроку по часовой стрелке, а после четырёх ходов возвращаться к Северу")
    void roundShouldProcessTurnsInCorrectOrder() {
        round.start();

        Player firstPlayer = round.getCurrentPlayer();

        for (int i = 0; i < players.size(); i++) {
            Player currentPlayer = round.getCurrentPlayer();

            assertEquals(players.get(i), currentPlayer);

            makeSimpleTurn();
        }

        assertEquals(firstPlayer, round.getCurrentPlayer());
    }

    @Test
    @DisplayName("Раунд должен корректно обрабатывать несколько последовательных ходов (здесь по 2 хода каждым игроком), сохраняя возможность брать и сбрасывать карты." +
            "После 8 ходов очередь ходить снова будет у игрока Север.")
    void roundShouldProcessSeveralTurns() {
        round.start();

        playSeveralTurns(8);

        for (Player player : players) {
            assertFalse(player.isHandEmpty());
        }
        assertEquals(players.get(0), round.getCurrentPlayer());
    }

    @Test
    @DisplayName("После создания раунда его статус должен быть NOT_STARTED")
    void getStatusShouldReturnNotStartedBeforeRoundBegins() {
        assertEquals(RoundStatus.NOT_STARTED, round.getStatus());
    }

    @Test
    @DisplayName("После начала раунда его статус должен измениться на IN_PROGRESS")
    void getStatusShouldReturnInProgressAfterStart() {
        round.start();

        assertEquals(RoundStatus.IN_PROGRESS, round.getStatus());
    }

    @Test
    @DisplayName("Игрок не может выкладывать комбинации до взятия карты в текущем ходу")
    void createMeldShouldRejectActionBeforeDrawing() {
        round.start();

        assertThrows(IllegalStateException.class, () -> round.createMeld(null));
    }

    @Test
    @DisplayName("Нельзя выложить пустой список комбинаций")
    void createMeldShouldRejectEmptyList() {
        round.start();
        round.drawFromDeck();

        assertThrows(IllegalArgumentException.class, () -> round.createMeld(List.of()));
    }

    @Test
    @DisplayName("Игрок не может добавлять карты в комбинацию до взятия карты")
    void addCardsToExistingMeldShouldRejectActionBeforeDrawing() {
        round.start();

        assertThrows(IllegalStateException.class, () -> round.addCardsToExistingMeld(List.of(), null));
    }

    @Test
    @DisplayName("Нельзя добавить пустой список карт в существующую комбинацию")
    void addCardsToExistingMeldShouldRejectEmptyList() {
        round.start();
        round.drawFromDeck();

        assertThrows(IllegalArgumentException.class, () -> round.addCardsToExistingMeld(List.of(), null));
    }

    @Test
    @DisplayName("Нельзя получить комбинации команды, не участвующей в раунде")
    void getMeldsShouldRejectUnknownTeam() {
        round.start();

        Team unknownTeam = new Team(10, List.of(
                new Player(10, "Игрок 1"),
                new Player(11, "Игрок 2")
        ));

        assertThrows(IllegalArgumentException.class, () -> round.getMelds(unknownTeam));
    }

    // Дополнительные тесты конкретных игровых ситуаций из фабрики

    /**
     * Ситуация: создание первой комбинации командой.
     *
     * У команды ещё нет первоначального выхода, а её текущий счёт равен нулю.
     * Поэтому для первого выхода требуется набрать не менее 50 очков.
     *
     * Три восьмёрки дают только 30 очков, поэтому такая комбинация не подходит.
     *
     * Три туза дают 60 очков, поэтому создание такой комбинации подходит.
     *
     * Проверяется именно порог первоначального выхода, а не результат
     * случайной раздачи: необходимые карты заранее помещаются в руку Севера.
     */
    @Test
    @DisplayName("Игровая ситуация: первоначальный выход — комбинация стоимостью 30 очков отклоняется, а комбинация стоимостью 60 очков принимается при пороге 50 очков")
    void createFirstMeldShouldCheckInitialMeldPointThreshold() {
        Card eight1 = RoundTestFactory.card(Rank.EIGHT, Suit.HEARTS, 0);
        Card eight2 = RoundTestFactory.card(Rank.EIGHT, Suit.DIAMONDS, 0);
        Card eight3 = RoundTestFactory.card(Rank.EIGHT, Suit.CLUBS, 0);

        Card ace1 = RoundTestFactory.card(Rank.ACE, Suit.HEARTS, 0);
        Card ace2 = RoundTestFactory.card(Rank.ACE, Suit.DIAMONDS, 0);
        Card ace3 = RoundTestFactory.card(Rank.ACE, Suit.CLUBS, 0);

        createRound(createNorthHand(List.of(eight1, eight2, eight3, ace1, ace2, ace3)), List.of(RoundTestFactory.card(Rank.NINE, Suit.SPADES, 0)));

        round.start();
        round.drawFromDeck();

        Meld insufficientMeld = new Meld(Rank.EIGHT, List.of(eight1, eight2, eight3));

        assertThrows(IllegalArgumentException.class, () -> round.createMeld(List.of(insufficientMeld)));

        Meld sufficientMeld = new Meld(Rank.ACE, List.of(ace1, ace2, ace3));

        int handSizeBefore = round.getCurrentPlayer().getHandSize();

        round.createMeld(List.of(sufficientMeld));

        assertEquals(1, round.getMelds(teams.get(0)).size());
        assertEquals(sufficientMeld, round.getMelds(teams.get(0)).get(0));
        assertEquals(handSizeBefore - 3, round.getCurrentPlayer().getHandSize());
    }

    /**
     * Ситуация: добавление карты в уже выложенную комбинацию.
     *
     * Сначала Север создаёт первоначальную комбинацию из трёх тузов, набирая необходимые для первого выхода очки.
     *
     * Затем он добавляет четвёртого туза из своей руки в эту комбинацию.
     *
     * Проверяется, что комбинация расширяется с трёх до четырёх карт,
     * а количество карт в руке игрока уменьшается на одну при добавлении второй операции после первоначального выхода.
     *
     * Все необходимые карты заранее назначены Северу.
     */
    @Test
    @DisplayName("Игровая ситуация: добавление карты в существующую комбинацию — комбинация увеличивается с трёх до четырёх карт, а рука игрока уменьшается")
    void addCardToExistingMeldShouldExtendMeldAndReduceHand() {
        Card ace1 = RoundTestFactory.card(Rank.ACE, Suit.HEARTS, 0);
        Card ace2 = RoundTestFactory.card(Rank.ACE, Suit.DIAMONDS, 0);
        Card ace3 = RoundTestFactory.card(Rank.ACE, Suit.CLUBS, 0);
        Card ace4 = RoundTestFactory.card(Rank.ACE, Suit.SPADES, 0);

        createRound(createNorthHand(List.of(ace1, ace2, ace3, ace4)), List.of(RoundTestFactory.card(Rank.NINE, Suit.SPADES, 0)));

        round.start();
        round.drawFromDeck();

        Meld initialMeld = new Meld(Rank.ACE, List.of(ace1, ace2, ace3));

        round.createMeld(List.of(initialMeld));

        int handSizeBeforeAdding = round.getCurrentPlayer().getHandSize();

        round.addCardsToExistingMeld(List.of(ace4), initialMeld);

        List<Meld> updatedMelds = round.getMelds(teams.get(0));

        assertEquals(1, updatedMelds.size());
        assertEquals(4, updatedMelds.get(0).getCards().size());
        assertEquals(Rank.ACE, updatedMelds.get(0).getRank());
        assertEquals(handSizeBeforeAdding - 1, round.getCurrentPlayer().getHandSize());
    }

    /**
     * Ситуация: взятие незамороженной стопки сброса.
     *
     * В начале раунда первой открывается обычная восьмёрка.
     * Поэтому стопка сброса не заморожена.
     *
     * У Севера заранее находятся две натуральные восьмёрки.
     * Он может забрать всю стопку и создать новую комбинацию из двух карт своей руки и верхней карты сброса.
     *
     * Проверяется создание комбинации и удаление двух использованных натуральных карт из руки игрока.
     */
    @Test
    @DisplayName("Игровая ситуация: взятие незамороженного сброса — две натуральные карты и верхняя карта сброса образуют новую комбинацию")
    void takeUnfrozenDiscardPileShouldCreateNewMeld() {
        Card ace1 = RoundTestFactory.card(Rank.ACE, Suit.HEARTS, 0);
        Card ace2 = RoundTestFactory.card(Rank.ACE, Suit.DIAMONDS, 0);
        Card discardAce = RoundTestFactory.card(Rank.ACE, Suit.CLUBS, 0);

        createRound(createNorthHand(List.of(ace1, ace2)), List.of(discardAce));

        round.start();

        int handSizeBefore = round.getCurrentPlayer().getHandSize();

        assertTrue(round.canTakeDiscardPile(Rank.ACE));

        round.takeDiscardPile(Rank.ACE, null);

        List<Meld> teamMelds = round.getMelds(teams.get(0));

        assertEquals(1, teamMelds.size());
        assertEquals(Rank.ACE, teamMelds.get(0).getRank());
        assertEquals(3, teamMelds.get(0).getCards().size());
        assertEquals(handSizeBefore - 2, round.getCurrentPlayer().getHandSize());
    }

    /**
     * Ситуация: взятие замороженной стопки сброса.
     *
     * При подготовке начального сброса первой открывается дикая карта, а следующей — обычная восьмёрка.
     *
     * Из-за первой открытой дикой карты стопка становится замороженной, хотя сверху находится обычная восьмёрка.
     *
     * Север заранее получает две натуральные восьмёрки.
     * Он может забрать стопку только путём создания новой комбинации:
     * две натуральные восьмёрки из руки и верхняя восьмёрка сброса.
     *
     * Проверяется, что замороженный сброс разрешено взять при выполнении
     * этого условия и что созданная комбинация содержит три карты.
     */
    @Test
    @DisplayName("Игровая ситуация: взятие замороженного сброса — две натуральные карты и верхняя карта образуют новую комбинацию")
    void takeFrozenDiscardPileShouldCreateNewMeld() {
        Card ace1 = RoundTestFactory.card(Rank.ACE, Suit.HEARTS, 0);
        Card ace2 = RoundTestFactory.card(Rank.ACE, Suit.DIAMONDS, 0);
        Card initialWildCard = RoundTestFactory.card(Rank.TWO, Suit.HEARTS, 0);
        Card initialTopCard = RoundTestFactory.card(Rank.ACE, Suit.CLUBS, 0);

        createRound(createNorthHand(List.of(ace1, ace2)), List.of(initialWildCard, initialTopCard));

        round.start();

        assertTrue(round.canTakeDiscardPile(Rank.ACE));

        round.takeDiscardPile(Rank.ACE, null);

        List<Meld> teamMelds = round.getMelds(teams.get(0));

        assertEquals(1, teamMelds.size());
        assertEquals(Rank.ACE, teamMelds.get(0).getRank());
        assertEquals(3, teamMelds.get(0).getCards().size());
    }

    /**
     * Ситуация: верхняя карта стопки сброса — чёрная тройка.
     *
     * Север заранее получает две натуральные восьмёрки и чёрную тройку.
     * После взятия карты из прикупа он сбрасывает чёрную тройку.
     *
     * Несмотря на наличие двух натуральных восьмёрок,
     * игрок не может забрать стопку, пока чёрная тройка находится сверху.
     *
     * Проверяется абсолютный запрет на взятие стопки в этой ситуации.
     */
    @Test
    @DisplayName("Игровая ситуация: чёрная тройка сверху — стопку сброса нельзя взять даже при наличии двух подходящих натуральных карт")
    void blackThreeOnTopShouldPreventTakingDiscardPile() {
        Card eight1 = RoundTestFactory.card(Rank.EIGHT, Suit.HEARTS, 0);
        Card eight2 = RoundTestFactory.card(Rank.EIGHT, Suit.DIAMONDS, 0);
        Card blackThree = RoundTestFactory.card(Rank.THREE, Suit.CLUBS, 0);

        createRound(createNorthHand(List.of(eight1, eight2, blackThree)), List.of(RoundTestFactory.card(Rank.NINE, Suit.SPADES, 0)));

        round.start();
        round.drawFromDeck();
        round.discardCard(blackThree);

        assertFalse(round.canTakeDiscardPile(Rank.EIGHT));
    }

    /**
     * Ситуация: верхняя карта стопки сброса — дикая карта.
     *
     * Север заранее получает две натуральные восьмёрки и джокера.
     * После взятия карты из прикупа он сбрасывает джокера.
     *
     * Игрок может забрать стопку, только если использует верхнюю дикую
     * карту для создания новой комбинации вместе с двумя натуральными
     * картами одного достоинства.
     *
     * Передача существующей комбинации для расширения в этой ситуации
     * запрещена. Проверяется, что попытка взять стопку с указанием
     * существующей комбинации завершается исключением.
     *
     * Здесь проверяется именно запрет на расширение уже существующей
     * комбинации. Создание новой комбинации с двумя натуральными картами
     * проверяется отдельным сценарием взятия замороженного сброса.
     */

    @Test
    @DisplayName("Игровая ситуация: дикая карта сверху — её нельзя добавить к существующей комбинации, даже если у игрока есть две подходящие натуральные карты")
    void wildCardOnTopShouldNotBeAddedToExistingMeld() {
        // Карты Севера
        Card northJoker = RoundTestFactory.joker(JokerColor.RED, 0);
        Card northDiscardCard =
                RoundTestFactory.card(Rank.FOUR, Suit.HEARTS, 0);

        // Две натуральные восьмёрки Востока
        Card eastEight1 = RoundTestFactory.card(Rank.EIGHT, Suit.HEARTS, 0);
        Card eastEight2 = RoundTestFactory.card(Rank.EIGHT, Suit.DIAMONDS, 0);

        // Три натуральные восьмёрки и две дикие карты Запада.
        // Они позволят Западу создать первоначальную комбинацию стоимостью больше 50 очков.
        Card westEight1 = RoundTestFactory.card(Rank.EIGHT, Suit.CLUBS, 0);
        Card westEight2 = RoundTestFactory.card(Rank.EIGHT, Suit.SPADES, 0);
        Card westEight3 = RoundTestFactory.card(Rank.EIGHT, Suit.HEARTS, 1);
        Card westJoker1 = RoundTestFactory.joker(JokerColor.RED, 1);
        Card westJoker2 = RoundTestFactory.joker(JokerColor.BLACK, 0);

        Card initialDiscard = RoundTestFactory.card(Rank.NINE, Suit.SPADES, 0);

        // Список карт, которые уже назначены игрокам или сбросу.
        // Он нужен, чтобы при заполнении рук не использовать одну физическую карту дважды.
        List<Card> usedCards = new ArrayList<>();
        usedCards.add(initialDiscard);

        // Формируем руку Севера.
        List<Card> northHand = createHand(List.of(northJoker, northDiscardCard), usedCards);

        // Формируем руку Востока.
        List<Card> eastHand = createHand(List.of(eastEight1, eastEight2), usedCards);

        // Формируем руку Юга.
        List<Card> southHand = createHand(List.of(), usedCards);

        // Формируем руку Запада.
        List<Card> westHand = createHand(List.of(westEight1, westEight2, westEight3, westJoker1, westJoker2), usedCards);

        // Заранее задаём руки всем четырём игрокам.
        RoundTestFactory.RoundBlock block = RoundTestFactory.createWithPlayerHands(42, Map.of(0, northHand, 1, eastHand, 2, southHand, 3, westHand), List.of(initialDiscard));

        players = block.players();
        teams = block.teams();
        teamScores = block.teamScores();
        round = block.round();

        round.start();

        // Первый ход: Север берёт карту и сбрасывает обычную карту.
        round.drawFromDeck();
        round.discardCard(northDiscardCard);

        // Второй ход: Восток берёт карту и сбрасывает другую карту.
        round.drawFromDeck();
        round.discardCard(eastHand.get(2));

        // Третий ход: Юг выполняет обычный ход.
        round.drawFromDeck();
        round.discardCard(southHand.get(0));

        // Четвёртый ход: Запад создаёт комбинацию из трёх восьмёрок
        // и двух джокеров, после чего сбрасывает обычную карту.
        round.drawFromDeck();

        Meld westMeld = new Meld(Rank.EIGHT, List.of(westEight1, westEight2, westEight3, westJoker1, westJoker2));

        round.createMeld(List.of(westMeld));
        round.discardCard(westHand.get(5));

        // Начинается второй круг. Север сбрасывает джокер.
        round.drawFromDeck();
        round.discardCard(northJoker);

        // Теперь ход Востока.
        // У него есть две натуральные восьмёрки, поэтому он может забрать стопку, создав новую комбинацию.
        assertEquals(players.get(1), round.getCurrentPlayer());
        assertTrue(round.canTakeDiscardPile(Rank.EIGHT));

        // Получаем настоящую комбинацию Запада, уже лежащую на столе.
        Meld existingMeld = round.getMelds(teams.get(1)).get(0);

        // Но добавить верхнюю дикую карту к существующей комбинации нельзя.
        assertThrows(IllegalArgumentException.class, () -> round.takeDiscardPile(Rank.EIGHT, existingMeld));
    }

    /**
     * Проверяет запрет выкладывания комбинаций, после которого у игрока
     * остаётся одна карта без канасты, и запрет выхода без канасты.
     *
     * Подготовка игровой ситуации:
     * - Север получает 11 карт: шесть тузов и пять королей;
     * - можно создать две комбинации: шесть тузов и пять королей;
     * - ни одна из комбинаций не является канастой;
     * - после начала раунда Север берёт карту из прикупа.
     *
     * Ход проверки:
     * 1. Север пытается создать обе комбинации одновременно.
     * 2. После их выкладывания у него осталась бы одна карта.
     * 3. Создание комбинаций должно завершиться исключением.
     * 4. Проверяется, что карты остались в руке, комбинации не выложены,
     *    а раунд продолжается.
     */
    @Test
    @DisplayName("Игровая ситуация: нельзя оставить одну карту без канасты при выкладывании комбинаций")
    void shouldNotAllowGoingOutWithoutCanasta() {
        List<Card> aces = List.of(
                RoundTestFactory.card(Rank.ACE, Suit.HEARTS, 0),
                RoundTestFactory.card(Rank.ACE, Suit.DIAMONDS, 0),
                RoundTestFactory.card(Rank.ACE, Suit.CLUBS, 0),
                RoundTestFactory.card(Rank.ACE, Suit.SPADES, 0),
                RoundTestFactory.card(Rank.ACE, Suit.HEARTS, 1),
                RoundTestFactory.card(Rank.ACE, Suit.DIAMONDS, 1)
        );

        List<Card> kings = List.of(
                RoundTestFactory.card(Rank.KING, Suit.HEARTS, 0),
                RoundTestFactory.card(Rank.KING, Suit.DIAMONDS, 0),
                RoundTestFactory.card(Rank.KING, Suit.CLUBS, 0),
                RoundTestFactory.card(Rank.KING, Suit.SPADES, 0),
                RoundTestFactory.card(Rank.KING, Suit.HEARTS, 1)
        );

        List<Card> northHand = new ArrayList<>();
        northHand.addAll(aces);
        northHand.addAll(kings);

        createRound(createNorthHand(northHand), List.of(RoundTestFactory.card(Rank.NINE, Suit.SPADES, 0)));

        round.start();
        round.drawFromDeck();

        Meld aceMeld = new Meld(Rank.ACE, aces);
        Meld kingMeld = new Meld(Rank.KING, kings);

        int handSizeBefore = round.getCurrentPlayer().getHandSize();

        assertEquals(12, handSizeBefore);

        assertThrows(IllegalStateException.class, () -> round.createMeld(List.of(aceMeld, kingMeld)));
        assertEquals(handSizeBefore, round.getCurrentPlayer().getHandSize(), "Карты не должны удаляться из руки после запрещённого выкладывания");
        assertTrue(round.getMelds(teams.get(0)).isEmpty(), "Комбинации не должны появляться на столе");
        assertEquals(RoundStatus.IN_PROGRESS, round.getStatus(), "Раунд должен продолжаться после отклонения действия");
    }

    /**
     * Проверяет правильность подсчёта очков после завершения раунда.
     *
     * Подготовка игровой ситуации:
     * - Север получает семь тузов и четыре короля;
     * - в ходе игры Север получает красную тройку;
     * - у других игроков остаются карты на руках, в том числе
     *   чёрная тройка;
     * - Север и его команда должны получить очки за выложенные
     *   комбинации, чистую канасту, выход и красную тройку.
     *
     * Как это работает:
     * 1. Начинается раунд с заранее подготовленной раздачей.
     * 2. Север берёт карту из прикупа и получает красную тройку.
     * 3. Север создаёт чистую канасту из семи тузов.
     * 4. Север создаёт дополнительную комбинацию из четырёх королей.
     * 5. Север сбрасывает последнюю карту и завершает раунд.
     * 6. Получаются результаты подсчёта очков для обеих команд.
     */
    @Test
    @DisplayName("Игровая ситуация: завершение раунда — правильно начисляются очки за комбинации, канасту, красную тройку и штрафы за карты на руках")
    void shouldCalculateRoundResultsCorrectly() {
        List<Card> aces = List.of(
                RoundTestFactory.card(Rank.ACE, Suit.HEARTS, 0),
                RoundTestFactory.card(Rank.ACE, Suit.DIAMONDS, 0),
                RoundTestFactory.card(Rank.ACE, Suit.CLUBS, 0),
                RoundTestFactory.card(Rank.ACE, Suit.SPADES, 0),
                RoundTestFactory.card(Rank.ACE, Suit.HEARTS, 1),
                RoundTestFactory.card(Rank.ACE, Suit.DIAMONDS, 1),
                RoundTestFactory.card(Rank.ACE, Suit.CLUBS, 1)
        );

        List<Card> kings = List.of(
                RoundTestFactory.card(Rank.KING, Suit.HEARTS, 0),
                RoundTestFactory.card(Rank.KING, Suit.DIAMONDS, 0),
                RoundTestFactory.card(Rank.KING, Suit.CLUBS, 0),
                RoundTestFactory.card(Rank.KING, Suit.SPADES, 0)
        );

        List<Card> northHand = new ArrayList<>();
        northHand.addAll(aces);
        northHand.addAll(kings);

        Card redThree = RoundTestFactory.card(Rank.THREE, Suit.HEARTS, 0);
        Card blackThree = RoundTestFactory.card(Rank.THREE, Suit.CLUBS, 0);

        Card initialDiscard = RoundTestFactory.card(Rank.NINE, Suit.SPADES, 0);

        Card replacementCard = RoundTestFactory.card(Rank.FOUR, Suit.HEARTS, 0);

        List<Card> dealOrder = new ArrayList<>();
        List<Card> usedCards = new ArrayList<>(northHand);

        // Формируем раздачу по порядку:
        // Север, Восток, Юг, Запад.
        for (int i = 0; i < 11; i++) {
            dealOrder.add(northHand.get(i));

            for (int playerNumber = 1; playerNumber < 4; playerNumber++) {
                Card card;

                if (playerNumber == 2 && i == 0) {
                    card = blackThree;
                } else {
                    card = findUnusedCard(usedCards);
                }

                usedCards.add(card);
                dealOrder.add(card);
            }
        }

        // Последняя карта раздачи — красная тройка.
        // Вместо неё Запад получает карту на замену.
        dealOrder.set(43, redThree);
        dealOrder.add(replacementCard);

        // После раздачи открывается обычная карта сброса.
        dealOrder.add(initialDiscard);

        // Следующей картой из прикупа будет красная тройка.
        // Север получит её и карту на замену.
        dealOrder.add(RoundTestFactory.card(Rank.THREE, Suit.DIAMONDS, 0));
        dealOrder.add(RoundTestFactory.card(Rank.FIVE, Suit.HEARTS, 0));

        createRoundWithDrawOrder(dealOrder);

        round.start();

        // Север берёт красную тройку из прикупа.
        round.drawFromDeck();

        // Красная тройка должна быть отложена отдельно,
        // а Север должен получить карту на замену.
        assertEquals(12, players.get(0).getHandSize());

        Meld aceCanasta = new Meld(Rank.ACE, aces);
        Meld kingMeld = new Meld(Rank.KING, kings);

        // Север выкладывает чистую канасту и вторую комбинацию.
        round.createMeld(List.of(aceCanasta, kingMeld));

        // В руке остаётся карта на замену.
        assertEquals(1, players.get(0).getHandSize());

        Card lastCard = players.get(0).getHand().get(0);

        // Сброс последней карты завершает раунд.
        round.discardCard(lastCard);

        assertEquals(RoundStatus.FINISHED, round.getStatus());

        Map<Team, Integer> results = round.getRoundResults();

        Team northTeam = teams.get(0);
        Team eastTeam = teams.get(1);

        // 7 тузов: 140 очков.
        // 4 короля: 40 очков.
        // Чистая канаста: 500 очков.
        // Выход: 100 очков.
        // Красная тройка: 100 очков.
        // Минус карты, оставшиеся у Юга.
        int expectedNorthTeamPoints = 140 + 40 + 500 + 100 + 100 - calculateHandPenalty(players.get(2));

        // Красная тройка Запада приносит команде Востока и Запада 100 очков.
        // Чёрная тройка у Юга относится к команде Севера и Юга,
        // поэтому она учитывается в штрафе команды Севера и Юга.
        int expectedEastTeamPoints = 100 - calculateHandPenalty(players.get(1)) - calculateHandPenalty(players.get(3));

        assertEquals(expectedNorthTeamPoints, results.get(northTeam));
        assertEquals(expectedEastTeamPoints, results.get(eastTeam));
    }


    /**
     * Проверяет завершение раунда при возникновении мёртвой руки.
     *
     * Подготовка игровой ситуации:
     * - создаётся раунд с заранее подготовленной колодой;
     * - все четыре игрока получают по 11 карт;
     * - после раздачи прикуп оказывается пустым;
     * - стопка сброса заморожена чёрной тройкой;
     * - сверху стопки находится обычная четвёрка;
     * - ни у одного игрока нет двух натуральных четвёрок,
     *   необходимых для взятия замороженной стопки.
     *
     * Как это работает:
     * 1. Начинается раунд.
     * 2. Проверяется, что его статус IN_PROGRESS.
     * 3. Каждый из четырёх игроков пытается взять стопку сброса.
     * 4. Проверяется, что ни один игрок не может выполнить это действие.
     * 5. Игроки последовательно пропускают ходы.
     * 6. После полного круга без возможности сделать ход
     *    проверяется состояние раунда.
     */
    @Test
    @DisplayName("Игровая ситуация: мёртвая рука — при пустом прикупе и невозможности взять сброс раунд завершается после полного круга")
    void shouldFinishRoundWhenAllPlayersPassWithEmptyDeck() {
        List<Card> drawOrder = new ArrayList<>();

        // Для раздачи используем карты достоинством от пятёрки до туза.
        // Четвёрок у игроков не будет.
        for (Rank rank : Rank.values()) {
            if (rank == Rank.FOUR || rank == Rank.THREE || rank == Rank.TWO || rank == Rank.JOKER) {
                continue;
            }

            for (Suit suit : Suit.values()) {
                for (int deckCopyIndex = 0; deckCopyIndex < 2; deckCopyIndex++) {
                    drawOrder.add(
                            RoundTestFactory.card(rank, suit, deckCopyIndex)
                    );

                    if (drawOrder.size() == 44) {
                        break;
                    }
                }

                if (drawOrder.size() == 44) {
                    break;
                }
            }

            if (drawOrder.size() == 44) {
                break;
            }
        }

        // При подготовке сброса сначала открывается чёрная тройка,
        // затем обычная четвёрка.
        drawOrder.add(RoundTestFactory.card(Rank.THREE, Suit.CLUBS, 0));
        drawOrder.add(RoundTestFactory.card(Rank.FOUR, Suit.HEARTS, 0));

        createRoundWithDrawOrder(drawOrder);

        round.start();

        assertEquals(RoundStatus.IN_PROGRESS, round.getStatus());

        // Прикуп пуст, стопка заморожена.
        // Ни у одного игрока нет двух четвёрок.
        for (int i = 0; i < 4; i++) {
            assertFalse(round.canTakeDiscardPile(Rank.FOUR));

            round.drawFromDeck();
        }

        assertEquals(RoundStatus.DEAD_HAND, round.getStatus());

        // Результаты должны быть доступны после завершения мёртвой руки.
        assertNotNull(round.getRoundResults());
    }

    /**
     * Создаёт карту стандартной колоды, которая ещё не использовалась.
     *
     * @param usedCards уже использованные карты
     * @return новая физическая карта
     */
    private Card findUnusedCard(List<Card> usedCards) {
        for (Rank rank : Rank.values()) {
            if (rank == Rank.THREE || rank == Rank.TWO || rank == Rank.JOKER) {
                continue;
            }

            for (Suit suit : Suit.values()) {
                for (int deckCopyIndex = 0; deckCopyIndex < 2; deckCopyIndex++) {
                    Card candidate =
                            RoundTestFactory.card(rank, suit, deckCopyIndex);

                    if (!usedCards.contains(candidate)) {
                        return candidate;
                    }
                }
            }
        }

        throw new IllegalStateException("No unused cards left");
    }

    /**
     * Создаёт раунд с заданным порядком извлечения карт из колоды.
     *
     * @param drawOrder карты в порядке извлечения
     */
    private void createRoundWithDrawOrder(List<Card> drawOrder) {
        List<Card> deckCards = new ArrayList<>(drawOrder);

        java.util.Collections.reverse(deckCards);

        Deck deck = new Deck(deckCards);

        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        teams = List.of(teamA, teamB);
        teamScores = Map.of(teamA, 0, teamB, 0);

        round = new Round(players, teams, teamScores, deck, new canasta.model.DiscardPile());
    }

    /**
     * Рассчитывает штраф за карты, оставшиеся на руке игрока.
     *
     * @param player игрок
     * @return сумма штрафных очков
     */
    private int calculateHandPenalty(Player player) {
        int points = 0;

        for (Card card : player.getHand()) {
            if (card.isBlackThree()) {
                points += 100;
            } else if (card.isRedThree()) {
                points += 20;
            } else {
                points += switch (card.getRank()) {
                    case FOUR, FIVE, SIX, SEVEN -> 5;
                    case EIGHT, NINE, TEN, JACK, QUEEN, KING -> 10;
                    case ACE, TWO -> 20;
                    case JOKER -> 50;
                    case THREE -> 0;
                };
            }
        }

        return points;
    }




    /**
     * Создаёт руку из заранее выбранных карт и дополняет её до 11 карт.
     *
     * Карты из списка unavailableCards повторно не используются.
     *
     * @param selectedCards карты, которые должны попасть в руку
     * @param unavailableCards карты, уже назначенные другим игрокам или сбросу
     * @return подготовленная рука из 11 карт
     */
    private List<Card> createHand(List<Card> selectedCards, List<Card> unavailableCards) {
        List<Card> hand = new ArrayList<>(selectedCards);

        for (Card card : hand) {
            if (unavailableCards.contains(card)) {
                throw new IllegalArgumentException("The same physical card cannot be used twice");
            }
        }

        unavailableCards.addAll(hand);

        for (Rank rank : Rank.values()) {
            if (rank == Rank.TWO || rank == Rank.THREE || rank == Rank.JOKER) {
                continue;
            }

            for (Suit suit : Suit.values()) {
                for (int deckCopyIndex = 0; deckCopyIndex < 2; deckCopyIndex++) {
                    if (hand.size() == 11) {
                        return hand;
                    }

                    Card candidate = RoundTestFactory.card(rank, suit, deckCopyIndex);

                    if (!hand.contains(candidate) && !unavailableCards.contains(candidate)) {
                        hand.add(candidate);
                        unavailableCards.add(candidate);
                    }
                }
            }
        }

        if (hand.size() != 11) {
            throw new IllegalArgumentException("Could not prepare a hand containing exactly 11 cards");
        }

        return hand;
    }



    /**
     * Создаёт руку Северного игрока из заранее выбранных карт и дополняет её до 11 карт.
     *
     * Дополнительные карты выбираются из стандартной колоды,
     * не повторяя уже выбранные физические карты.
     *
     * @param selectedCards карты, которые должны обязательно попасть в руку
     * @return подготовленная рука из 11 карт
     */
    private List<Card> createNorthHand(List<Card> selectedCards) {
        List<Card> hand = new ArrayList<>(selectedCards);

        for (Rank rank : Rank.values()) {
            if (rank == Rank.TWO || rank == Rank.THREE || rank == Rank.JOKER) {
                continue;
            }

            for (Suit suit : Suit.values()) {
                for (int deckCopyIndex = 0; deckCopyIndex < 2; deckCopyIndex++) {
                    if (hand.size() == 11) {
                        return hand;
                    }

                    Card candidate = RoundTestFactory.card(rank, suit, deckCopyIndex);

                    if (!hand.contains(candidate)) {
                        hand.add(candidate);
                    }
                }
            }
        }

        if (hand.size() != 11) {
            throw new IllegalArgumentException("Could not prepare a hand containing exactly 11 cards");
        }

        return hand;
    }

    /**
     * Создаёт новый тестовый раунд с заранее подготовленной рукой Севера
     * и заданным порядком открытия карт начального сброса.
     *
     * Тест проверяет конкретную игровую ситуацию,
     * а не зависит от того, какие карты случайно пришли при раздаче в seed.
     *
     * @param northHand заранее подготовленная рука Северного игрока
     * @param initialDiscardDrawOrder порядок открытия карт начального сброса
     */
    private void createRound(List<Card> northHand, List<Card> initialDiscardDrawOrder) {
        RoundTestFactory.RoundBlock block = RoundTestFactory.createWithNorthHand(42, northHand, initialDiscardDrawOrder);

        players = block.players();
        teams = block.teams();
        teamScores = block.teamScores();
        round = block.round();
    }
}
