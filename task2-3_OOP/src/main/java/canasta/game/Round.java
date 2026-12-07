package canasta.game;

import canasta.event.EventLog;
import canasta.event.EventType;
import canasta.event.GameEvent;
import canasta.model.*;
import canasta.replay.ActionLog;
import canasta.replay.ActionType;
import canasta.replay.GameAction;

import java.util.*;

/**
 * Представляет один раунд игры Канаста между четырьмя игроками, разделёнными на две команды.
 */
public class Round {
    private final List<Player> players;
    private final List<Team> teams;

    private final Deck deck;
    private final DiscardPile discardPile;
    private final Map<Player, List<Card>> redThrees;

    private final Map<Team, List<Meld>> melds;

    private boolean hasDrawnThisTurn;

    private final Map<Team, Integer> roundResults;
    private final Map<Team, Integer> teamScoresAtStart;

    private final Set<Team> teamsWithInitialMeld;

    private final EventLog eventLog;
    private final ActionLog actionLog;

    private int roundNumber = 1;
    private int turnNumber;

    private int consecutivePasses;

    private int currentPlayerIndex;
    private RoundStatus status;


    /**
     * Создаёт раунд с заданными игроками, командами и генератором случайных чисел.
     *
     * @param players игроки в порядке ходов: Север, Восток, Юг, Запад
     * @param teams команды: сначала команда А (Север, Юг), затем команда Б (Восток, Запад)
     * @param teamScoresAtStart суммарные очки команд к началу раунда
     * @param random генератор случайных чисел
     */
    public Round(List<Player> players, List<Team> teams, Map<Team, Integer> teamScoresAtStart, Random random, ActionLog actionLog) {
        this(players, teams, teamScoresAtStart, createDeck(random), new DiscardPile(), actionLog);
    }

    /**
     * Создаёт раунд с заранее подготовленными колодой и стопкой сброса.
     * Используется для воспроизводимой подготовки игровых ситуаций.
     */
    Round(List<Player> players, List<Team> teams, Map<Team, Integer> teamScoresAtStart, Deck deck, DiscardPile discardPile) {
        this(players, teams, teamScoresAtStart, deck, discardPile, new ActionLog());
    }

    /**
     * Создаёт раунд с заранее подготовленными колодой, стопкой сброса и журналом действий.
     *
     * @param players игроки в порядке ходов
     * @param teams команды
     * @param teamScoresAtStart очки команд на начало раунда
     * @param deck подготовленная колода
     * @param discardPile подготовленная стопка сброса
     * @param actionLog общий журнал действий партии
     * @throws IllegalArgumentException если один из обязательных аргументов равен null
     */
    Round(List<Player> players, List<Team> teams, Map<Team, Integer> teamScoresAtStart, Deck deck, DiscardPile discardPile, ActionLog actionLog) {
        if (players == null || players.size() != 4) {
            throw new IllegalArgumentException("A round must have exactly four players");
        }

        if (players.stream().anyMatch(player -> player == null)) {
            throw new IllegalArgumentException("Players cannot contain null");
        }

        if (players.stream().distinct().count() != 4) {
            throw new IllegalArgumentException("Players must be unique");
        }

        if (teams == null || teams.size() != 2) {
            throw new IllegalArgumentException("A round must have exactly two teams");
        }

        if (teams.stream().anyMatch(team -> team == null)) {
            throw new IllegalArgumentException("Teams cannot contain null");
        }

        if (teams.get(0).equals(teams.get(1))) {
            throw new IllegalArgumentException("Teams must be different");
        }

        if (teamScoresAtStart == null || teamScoresAtStart.size() != teams.size() || teams.stream().anyMatch(team -> !teamScoresAtStart.containsKey(team)) || teamScoresAtStart.values().stream().anyMatch(score -> score == null)) {
            throw new IllegalArgumentException("Invalid initial team scores");
        }

        boolean teamAIsCorrect = teams.get(0).getPlayers().contains(players.get(0)) && teams.get(0).getPlayers().contains(players.get(2));

        boolean teamBIsCorrect = teams.get(1).getPlayers().contains(players.get(1)) && teams.get(1).getPlayers().contains(players.get(3));

        if (!teamAIsCorrect || !teamBIsCorrect) {
            throw new IllegalArgumentException("Players must be seated in the correct teams");
        }

        if (deck == null || discardPile == null) {
            throw new IllegalArgumentException("Deck and discard pile cannot be null");
        }

        if (actionLog == null) {
            throw new IllegalArgumentException("Action log cannot be null");
        }

        this.players = List.copyOf(players);
        this.teams = List.copyOf(teams);
        this.teamScoresAtStart = Map.copyOf(teamScoresAtStart);

        this.deck = deck;
        this.discardPile = discardPile;
        this.turnNumber = 0;
        this.eventLog = new EventLog();
        this.actionLog = actionLog;
        this.melds = new HashMap<>();

        for (Team team : teams) {
            melds.put(team, new ArrayList<>());
        }

        this.redThrees = new HashMap<>();

        for (Player player : players) {
            redThrees.put(player, new ArrayList<>());
        }

        this.hasDrawnThisTurn = false;

        this.teamsWithInitialMeld = new HashSet<>();
        this.roundResults = new HashMap<>();

        for (Team team : teams) {
            roundResults.put(team, 0);
        }

        this.consecutivePasses = 0;
        this.currentPlayerIndex = 0;
        this.status = RoundStatus.NOT_STARTED;
    }


    /**
     * Устанавливает номер раунда в партии.
     *
     * @param roundNumber номер раунда
     */
    void setRoundNumber(int roundNumber) {
        if (roundNumber <= 0) {
            throw new IllegalArgumentException("Round number must be positive");
        }
        this.roundNumber = roundNumber;
    }

    /**
     * Возвращает номер текущего раунда.
     *
     * @return номер раунда
     */
    public int getRoundNumber() {
        return roundNumber;
    }


    /**
     * Возвращает события текущего раунда в порядке их возникновения.
     *
     * @return неизменяемый список событий
     */
    public List<GameEvent> getEvents() {
        return eventLog.getEvents();
    }

    /**
     * Записывает событие текущего раунда.
     */
    private void recordEvent(EventType type, Player player, Team team, List<Card> cards, Rank rank, Integer points, String description) {
        List<Integer> cardIds = cards == null ? List.of() : cards.stream().map(Card::getId).toList();

        eventLog.add(new GameEvent(type, roundNumber, turnNumber, player == null ? null : player.getId(), team == null ? null : team.getId(), cardIds, rank, points, description));
    }

    /**
     * Записывает успешно выполненное действие игрока в общий журнал партии.
     *
     * Карты сохраняются в виде их уникальных идентификаторов, чтобы действие
     * можно было однозначно восстановить при повторном воспроизведении партии.
     *
     * @param type тип выполненного действия
     * @param player игрок, выполнивший действие
     * @param cards карты, участвующие в действии; может быть null
     * @param rank достоинство комбинации; может быть null
     * @param existingMeldCardIds идентификаторы карт существующей комбинации,
     *                            к которой добавляются новые карты; может быть null
     * @throws IllegalArgumentException если тип действия или игрок равен null
     */
    private void recordAction(ActionType type, Player player, List<Card> cards, Rank rank, List<Integer> existingMeldCardIds) {
        if (type == null || player == null) {
            throw new IllegalArgumentException("Action type and player cannot be null");
        }

        List<Integer> cardIds = cards == null ? List.of() : cards.stream().map(Card::getId).toList();

        List<Integer> meldCardIds = existingMeldCardIds == null ? List.of() : List.copyOf(existingMeldCardIds);

        actionLog.add(new GameAction(type, roundNumber, player.getId(), cardIds, rank, meldCardIds));
    }

    /**
     * Создаёт перемешанную колоду для обычного раунда.
     */
    private static Deck createDeck(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random cannot be null");
        }

        return new Deck(random);
    }


    /**
     * Запускает раунд: раздаёт карты игрокам (каждому по 11 шт., всего 44 шт.) и подготавливает стопку сброса.
     * Первым ходит Север (игрок с индексом 0)
     *
     * Запустить заново раунд, который уже начался или закончился, нельзя.
     */
    public void start() {
        if (status != RoundStatus.NOT_STARTED) {
            throw new IllegalStateException("Round has already been started");
        }

        status = RoundStatus.IN_PROGRESS;
        recordEvent(EventType.ROUND_STARTED, null, null, null, null, null, "Раунд начался");

        // Перед каждой новой раздачей очищаем руку игроков, чтобы каждыйновый раунд начинался с новых карт,
        // иначе появлялась ошибка с id карт, которые с началом каждого раунда считались с 0,
        // и поэтому у игрока появлились в руке дублирующие карты
        for (Player player : players) {
            player.clearHand();
        }

        dealCards();
        prepareDiscardPile();

        currentPlayerIndex = 0;
        recordEvent(EventType.TURN_STARTED, getCurrentPlayer(), findTeamOfPlayer(getCurrentPlayer()), null, null, null, "Начался первый ход");
    }

    /**
     * Раздаёт каждому игроку по 11 карт.
     *
     * Красные тройки сразу выкладываются отдельно и не участвуют в игре, кроме подсчета очков, и игроку выдается карта на замену
     */
    private void dealCards() {
        for (int cardNumber = 0; cardNumber < 11; cardNumber++) {
            for (Player player: players) {
                dealCardToPlayer(player);
            }
        }
    }

    /**
     * Выдаёт игроку карту.
     * Если это красная тройка, то откладывает её отдельно и выдаёт замену из прикупа.
     */
    private void dealCardToPlayer(Player player) {
        Card card = deck.drawCard();

        while (card.isRedThree()) {
            redThrees.get(player).add(card);
            recordEvent(EventType.RED_THREE_SET_ASIDE, player, findTeamOfPlayer(player), List.of(card), card.getRank(), null, "Красная тройка отложена при раздаче");
            card = deck.drawCard();
        }

        player.addCard(card);
        recordEvent(EventType.CARD_DEALT, player, findTeamOfPlayer(player), List.of(card), card.getRank(), null, "Карта выдана игроку");
    }

    /**
     * Подготавливает начальную стопку сброса.
     *
     * Если при подготовке стопки сброса дилер взял с прикупа верхнюю карту и она оказалось красной тройкой,
     * то ее откладывают и она как бы исчезает из игры, баллы за нее никому не начисляются.
     * Двойки, джокеры и чёрные тройки откладываются под первую обычную карту.
     *
     * Начальная стопка сброса считается замороженной, только если при подготовке сброса дилер в самом начале игры
     * берет верхнюю карту из прикупа и она оказывается дикой либо черной тройкой, тогда
     * дилер берет карты из прикупа до тех пор пока не попадется обычная карта.
     * В итоге в этом варианте сверху сброса будет обычная карта, а внизу сброса дикие карты,
     * и сброс будет считаться замороженным
     */
    private void prepareDiscardPile() {
        List<Card> setAsideCards = new ArrayList<>();
        boolean shouldFreeze = false;
        boolean firstCard = true;

        while (true) {
            Card card = deck.drawCard();

            if (card.isRedThree()) {
                recordEvent(EventType.RED_THREE_SET_ASIDE, null, null, List.of(card), card.getRank(), null, "Красная тройка отложена при подготовке сброса");
                continue;
            }

            if (card.isWild() || card.isBlackThree()) {
                if (firstCard) {
                    shouldFreeze = true;
                }

                setAsideCards.add(card);
                firstCard = false;
                continue;
            }

            discardPile.addCard(card);
            break;
        }

        discardPile.addCardsToBottom(setAsideCards);

        if (shouldFreeze) {
            discardPile.freeze();
        }

        recordEvent(EventType.DISCARD_PILE_PREPARED, null, null, discardPile.getCards(), null, null, "Начальная стопка сброса подготовлена");
    }

    /**
     * Возвращает игрока, чей сейчас ход.
     *
     * До начала раунда текущего игрока в игровом смысле еще нет,
     * а после конца раунда уже нельзя ходить.
     *
     * @return текущий игрок
     * @throws IllegalStateException если раунд ещё не начался или уже завершён
     */
    public Player getCurrentPlayer() {
        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        return players.get(currentPlayerIndex);
    }

    /**
     * Возвращает текущий статус раунда.
     *
     * @return текущий статус раунда
     */
    public RoundStatus getStatus() {
        return status;
    }

    /**
     * Возвращает список комбинаций, выложенных указанной командой.
     *
     * Возвращается неизменяемая копия списка, поэтому внешний код
     * не может напрямую изменять комбинации внутри раунда.
     *
     * @param team команда, комбинации которой необходимо получить
     * @return неизменяемый список комбинаций команды
     * @throws IllegalArgumentException если команда равна null
     * или не участвует в раунде
     */
    public List<Meld> getMelds(Team team) {
        if (team == null || !teams.contains(team)) {
            throw new IllegalArgumentException("Team does not participate in this round");
        }

        return List.copyOf(melds.get(team));
    }

    /**
     * После завершения хода, надо переключить индекс.
     *
     * Определяет индекс следующего игрока по часовой стрелке.
     */
    private void nextTurn() {
        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
    }

    /**
     * Берёт карту из прикупа для текущего игрока.
     * Красные тройки откладываются отдельно, вместо них игрок получает замену.
     *
     * Если игрок из прикупа вытянул красную тройку и прикуп на этом кончился, то
     * откладываем красную тройку отдельно, за нее потом также начислят очки,
     * просто в данной ситуации замены карты уже не будет, т.к. неоткуда брать
     *
     * Используется для проверки завершения раунда при пустом прикупе. Мертвая раздача.
     * Есть несколько ситуаций:
     * 1. Прикуп пуст, сброс нет, тогда игрок должен взять стопку сброса, чтобы совершить ход.
     * 2. Прикуп пуст, сброс взять нельзя или он пуст, тогда увеличивается счетчик пропуска ходов.
     * 3. Если ход пропустили все четыре игрока подряд (полный круг), то тогда раунд завершается без победителя.
     *
     * Как только игрок взял карту из прикупа, то счетчик пропуска ходов сбрасывается, потому что он совершил ход.
     *
     * @throws IllegalStateException если раунд не идёт, игрок уже брал карту в этом ходу
     * или при пустом прикупе можно взять стопку сброса
     */
    public void drawFromDeck() {
        if (hasDrawnThisTurn) {
            throw new IllegalStateException("Player has already drawn cards this turn");
        }

        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        Player player = getCurrentPlayer();

        if (deck.isEmpty()) {
            if (canTakeDiscardPile()) {
                throw new IllegalStateException("Deck is empty. It's needed to take discard pile");
            }

            consecutivePasses++;
            hasDrawnThisTurn = false;
            recordAction(ActionType.PASS_TURN, player, null, null, null);
            recordEvent(EventType.TURN_PASSED, player, findTeamOfPlayer(player), null, null, null, "Игрок пропустил ход: прикуп пуст и стопку сброса взять нельзя");

            if (consecutivePasses == players.size()) {
                finishRound(null);
                status = RoundStatus.DEAD_HAND;
                recordEvent(EventType.DEAD_HAND, null, null, null, null, null, "Раунд завершён из-за четырёх последовательных пропусков");
            } else {
                recordEvent(EventType.TURN_ENDED, player, findTeamOfPlayer(player), null, null, null, "Ход пропущен");
                nextTurn();
                turnNumber++;
                recordEvent(EventType.TURN_STARTED, getCurrentPlayer(), findTeamOfPlayer(getCurrentPlayer()), null, null, null, "Начался ход игрока");
            }

            return;
        }

        Card card = deck.drawCard();
        consecutivePasses = 0;


        while (card.isRedThree()) {
            redThrees.get(player).add(card);
            recordEvent(EventType.RED_THREE_DRAWN, player, findTeamOfPlayer(player), List.of(card), card.getRank(), null, "Игрок вытянул красную тройку");

            if (deck.isEmpty()) {
                hasDrawnThisTurn = false;
                consecutivePasses++;
                recordAction(ActionType.PASS_TURN, player, null, null, null);

                recordEvent(EventType.TURN_PASSED, player, findTeamOfPlayer(player), null, null, null, "Игрок пропустил ход: после красной тройки в прикупе не осталось карт");

                if (consecutivePasses == players.size()) {
                    finishRound(null);
                    status = RoundStatus.DEAD_HAND;

                    recordEvent(EventType.DEAD_HAND, null, null, null, null, null, "Раунд завершён из-за четырёх последовательных пропусков");
                } else {
                    recordEvent(EventType.TURN_ENDED, player, findTeamOfPlayer(player), null, null, null, "Ход пропущен");

                    nextTurn();
                    turnNumber++;

                    recordEvent(EventType.TURN_STARTED, getCurrentPlayer(), findTeamOfPlayer(getCurrentPlayer()), null, null, null, "Начался ход игрока");
                }

                return;
            }

            card = deck.drawCard();
        }


        player.addCard(card);
        recordEvent(EventType.CARD_DRAWN, player, findTeamOfPlayer(player), List.of(card), card.getRank(), null, "Игрок взял карту из прикупа");
        hasDrawnThisTurn = true;
        recordAction(ActionType.DRAW_FROM_DECK, player, null, null, null);
    }

    /**
     * Проверяет, остались ли карты в прикупе.
     *
     * @return true, если прикуп пуст
     */
    public boolean isDeckEmpty() {
        return deck.isEmpty();
    }

    /**
     * Возвращает верхнюю карту стопки сброса.
     *
     * @return верхняя карта или null, если стопка пуста
     */
    public Card getTopDiscardCard() {
        return discardPile.isEmpty() ? null : discardPile.getTopCard();
    }


    /**
     * Возвращает количество карт в стопке сброса.
     *
     * @return количество карт в стопке
     */
    public int getDiscardPileSize() {
        return discardPile.size();
    }


    /**
     * Проверяет, заморожена ли стопка сброса.
     *
     * @return true, если стопка заморожена
     */
    public boolean isDiscardPileFrozen() {
        return discardPile.isFrozen();
    }

    /**
     * Проверяет, может ли текущий игрок забрать всю стопку сброса
     * с учётом верхней карты, выбранного достоинства комбинации (игрок выбирает с каким именно достоинством карт он будет составлять комбинацию с верхней картой),
     * состояния заморозки и карт на руке
     *
     * Если сверху лежит черная тройка, то сброс брать заморожен и его брать запрещено.
     * Как только черную тройку перекроют натуральной картой, то сброс брать разрешено,
     * но сброс все еще заморожен.
     * В данном случае сброс будет заморожен, а сверху натуральная карта.
     *
     * Если сверху лежит натуральная карта, то сброс не заморожен,
     * можно взять весь сброс, если немедленно использовать верхнюю карту,
     * добавив ее к уже существующей комбинации или создать с ней и еще двумя
     * натуральными картами того же ранга новую комбинацию.
     *
     * Если сверху лежит дикая карта, то сброс заморожен,
     * можно взять весь сброс, только если сразу использоваться верхнюю дикую карту
     * и создать с ней и еще двумя натуральными картами одного ранга из руки новую комбинацию.
     *
     * ВАЖНАЯ ПРОВЕРКА:
     * Взять стопку сброса при всех условиях игры можно т.т.т., когда у команда уже совершила первый выыход
     * и набрала определенное количество очков для выхода, либо если эта новая комбинация с верхней картой сброса, либо
     * существующая комбинация + верхняя карта сброса, позволят совершить команде первый выход с достаточным количеством очков.
     *
     * @param meldRank достоинство создаваемой или используемой комбинации
     * @return true, если взятие стопки разрешено
     * @throws IllegalStateException если раунд не активен
     * @throws IllegalArgumentException если достоинство равно null или не может использоваться для комбинации
     */

    public boolean canTakeDiscardPile(Rank meldRank) {
        if (!canCheckDiscardPile(meldRank)) {
            return false;
        }

        if (canTakeDiscardPileWithNewMeld(meldRank)) {
            return true;
        }

        Player player = getCurrentPlayer();
        Team team = findTeamOfPlayer(player);

        for (Meld meld : melds.get(team)) {
            if (meld.getRank() == meldRank && canTakeDiscardPileWithExistingMeld(meldRank, meld)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Проверяет общие условия, необходимые для взятия стопки сброса текущим игроком.
     *
     * @param meldRank ранг комбинации, которую игрок планирует создать или дополнить
     * @return true, если общие условия для взятия стопки сброса выполнены;
     *        false в противном случае
     */
    private boolean canCheckDiscardPile(Rank meldRank) {
        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        if (meldRank == null || meldRank == Rank.TWO || meldRank == Rank.THREE || meldRank == Rank.JOKER) {
            throw new IllegalArgumentException("Invalid meld rank");
        }

        if (discardPile.isEmpty()) {
            return false;
        }

        Card topCard = discardPile.getTopCard();

        if (topCard.isBlackThree()) {
            return false;
        }

        return topCard.isWild() || topCard.getRank() == meldRank;
    }

    /**
     * Проверяет, может ли текущий игрок взять стопку сброса, создав новую комбинацию
     * с использованием её верхней карты.
     *
     * Для этого у игрока должны быть две натуральные карты указанного ранга в руке.
     * Также проверяется, что после взятия стопки сброса выполняются требования правил
     * к наличию канасты и минимальной стоимости первоначальной комбинации команды для первого выхода в игру.
     *
     * @param meldRank ранг создаваемой комбинации
     * @return true, если игрок может взять стопку сброса, создав новую комбинацию;
     *        false в противном случае
     */
    public boolean canTakeDiscardPileWithNewMeld(Rank meldRank) {
        if (!canCheckDiscardPile(meldRank)) {
            return false;
        }

        Player player = getCurrentPlayer();
        Team team = findTeamOfPlayer(player);

        List<Card> naturalCards = findTwoNaturalCardsOfRankInHand(player, meldRank);

        if (naturalCards.size() < 2) {
            return false;
        }

        Card topCard = discardPile.getTopCard();

        Meld newMeld = new Meld(meldRank, List.of(naturalCards.get(0), naturalCards.get(1), topCard));

        int remainingCards = player.getHandSize() - 2 + discardPile.size() - 1;

        boolean hasCanastaAfterTaking = hasCanasta(team) || isCanasta(newMeld);
        boolean enoughCardsRemain = remainingCards > 1 || hasCanastaAfterTaking;
        boolean initialMeldAllowed = teamsWithInitialMeld.contains(team) || canMakeInitialMeld(team, List.of(newMeld));

        return enoughCardsRemain && initialMeldAllowed;
    }

    /**
     * Проверяет, может ли текущий игрок взять стопку сброса, добавив её верхнюю
     * карту к существующей комбинации указанного ранга.
     *
     * Проверяется, что комбинация принадлежит команде текущего игрока,
     * стопка сброса не заморожена, а верхняя карта является натуральной
     * и может быть добавлена к выбранной комбинации. Также проверяется,
     * что после взятия стопки выполняются требования правил к наличию канасты.
     *
     * @param meldRank ранг комбинации, которую планируется дополнить
     * @param meld существующая комбинация, к которой добавляется верхняя карта стопки
     * @return true, если игрок может взять стопку сброса, дополнив указанную комбинацию;
     *         false в противном случае
     * @throws IllegalArgumentException если meld равен null,
     *                                  не принадлежит команде текущего игрока
     *                                  или имеет другой ранг
     */
    public boolean canTakeDiscardPileWithExistingMeld(Rank meldRank, Meld meld) {
        if (!canCheckDiscardPile(meldRank)) {
            return false;
        }

        if (meld == null) {
            throw new IllegalArgumentException("Meld cannot be null");
        }

        Player player = getCurrentPlayer();
        Team team = findTeamOfPlayer(player);
        Card topCard = discardPile.getTopCard();

        if (!melds.get(team).contains(meld) || meld.getRank() != meldRank) {
            throw new IllegalArgumentException("Invalid meld to extend");
        }

        if (topCard.isWild() || discardPile.isFrozen()) {
            return false;
        }

        Meld extendedMeld = meld.withAddedCard(topCard);

        int remainingCards = player.getHandSize() + discardPile.size() - 1;
        boolean hasCanastaAfterTaking = hasCanasta(team) || isCanasta(extendedMeld);

        return remainingCards > 1 || hasCanastaAfterTaking;
    }


    /**
     * Заменяет существующую комбинацию команды её обновлённой версией.
     * Для случая, когда верхнюю карту сброса добавляют к уже существующей комбинации.
     *
     * @param team команда, которой принадлежит комбинация
     * @param oldMeld исходная комбинация
     * @param newMeld обновлённая комбинация с этой добавленной верхней картой сброса
     * @throws IllegalArgumentException если команда или комбинация не найдены
     */
    private void replaceMeld(Team team, Meld oldMeld, Meld newMeld) {
        List<Meld> teamMelds = melds.get(team);

        if (teamMelds == null || !teamMelds.remove(oldMeld)) {
            throw new IllegalArgumentException("Meld not found for team");
        }

        teamMelds.add(newMeld);
    }

    /**
     * Находит команду, в которой состоит указанный игрок.
     *
     * @param player игрок, команду которого необходимо найти
     * @return команда игрока
     * @throws IllegalStateException если игрок не состоит ни в одной команде
     */
    private Team findTeamOfPlayer(Player player) {
        return teams.stream().filter(team -> team.getPlayers().contains(player)).findFirst().orElseThrow(() -> new IllegalStateException("Player does not belong to any team"));
    }

    /**
     * Находит две натуральные карты указанного достоинства в руке игрока.
     *
     * @param player игрок, чья рука проверяется
     * @param rank достоинство искомых карт
     * @return список из двух карт или пустой список, если двух карт нет
     */
    private List<Card> findTwoNaturalCardsOfRankInHand(Player player, Rank rank) {
        return player.getHand().stream().filter(card -> !card.isWild()).filter(card -> card.getRank() == rank).limit(2).toList();
    }

    /**
     * Забирает всю стопку сброса, если текущий игрок выполнил условия взятия.
     *
     * Если верхняя карта может быть добавлена к существующей комбинации команды,
     * она добавляется к ней. В остальных случаях создаётся новая
     * комбинация из верхней карты и двух натуральных карт игрока.
     *
     * У игрока есть выбор, в какую именно из существующих комбинаций нужного достоинства добавить верхнюю карту.
     * На столе могут лежать 7-7-7 и 7-7-Joker, и это физически разные комбинации.
     *
     * Все остальные карты стопки перемещаются в руку игрока.
     *
     * Используется для проверки завершения раунда при пустом прикупе.
     * Если игрок взял стопку сброса, значит он совершил ход и счетчик пропуска ходов сбрасывается.
     *
     * Проверяется граничная ситуация, когда у игрока на руке были 2 карты, он взял прикуп,
     * в котором была 1 карта, с ней сделал комбинацию и вышел из игры
     *
     * @param meldRank достоинство создаваемой или используемой комбинации
     * @param meldToExtend существующая комбинация для добавления верхней карты; null, если создаётся новая комбинация
     * @throws IllegalStateException если раунд не активен или взятие запрещено
     * @throws IllegalArgumentException если достоинство комбинации некорректно
     * @throws IllegalStateException если для создания новой комбинации в руке не хватает карт (< 2 натуральных карт требуемого достоинства)
     */
    public void takeDiscardPile(Rank meldRank, Meld meldToExtend) {
        if (hasDrawnThisTurn) {
            throw new IllegalStateException("Player has already drawn cards this turn");
        }

        if (!canCheckDiscardPile(meldRank)) {
            throw new IllegalStateException("Cannot take discard pile");
        }

        Player player = getCurrentPlayer();
        Team team = findTeamOfPlayer(player);
        Card topCard = discardPile.getTopCard();

        boolean useExistingMeld = meldToExtend != null;

        if (useExistingMeld) {
            if (topCard.isWild() || discardPile.isFrozen() || meldToExtend.getRank() != meldRank || !melds.get(team).contains(meldToExtend)) {
                throw new IllegalArgumentException("Invalid meld to extend");
            }

            if (!canTakeDiscardPileWithExistingMeld(meldRank, meldToExtend)) {
                throw new IllegalStateException("Cannot take discard pile using existing meld");
            }
        } else {
            if (!canTakeDiscardPileWithNewMeld(meldRank)) {
                throw new IllegalStateException("Cannot take discard pile using new meld");
            }
        }

        Meld newMeld = null;
        Meld oldMeld = null;
        List<Card> cardsForMeld = new ArrayList<>();

        if (useExistingMeld) {
            oldMeld = meldToExtend;
            newMeld = oldMeld.withAddedCard(topCard);
        } else {
            cardsForMeld = findTwoNaturalCardsOfRankInHand(player, meldRank);

            if (cardsForMeld.size() < 2) {
                throw new IllegalStateException("Two natural cards of the selected rank are required to create a new meld");
            }

            newMeld = new Meld(meldRank, List.of(cardsForMeld.get(0), cardsForMeld.get(1), topCard));
        }

        // Проверяем количество карт, которое останется у игрока после забора стопки
        int cardsUsedForMeld = useExistingMeld ? 0 : 2;
        int remainingCards = player.getHandSize() - cardsUsedForMeld + discardPile.size() - 1;

        boolean hasCanastaAfterTaking = hasCanasta(team) || isCanasta(newMeld);

        if (remainingCards <= 1 && !hasCanastaAfterTaking) {
            throw new IllegalStateException("Cannot take the discard pile and leave one or zero cards without a canasta");
        }

        // При создании новой комбинации проверяем минимальный порог первого выхода
        if (!useExistingMeld && !canMakeInitialMeld(team, List.of(newMeld))) {
            throw new IllegalStateException("Minimum points for initial meld not reached");
        }

        List<Card> takenCards = new ArrayList<>(discardPile.takeAllCards());
        takenCards.remove(topCard);

        if (useExistingMeld) {
            replaceMeld(team, oldMeld, newMeld);
        } else {
            player.removeCard(cardsForMeld.get(0));
            player.removeCard(cardsForMeld.get(1));
            melds.get(team).add(newMeld);
            teamsWithInitialMeld.add(team);
        }

        for (Card card : takenCards) {
            player.addCard(card);
        }

        recordEvent(EventType.DISCARD_PILE_TAKEN, player, team, takenCards, meldRank, null, "Игрок забрал стопку сброса");
        if (useExistingMeld) {
            recordEvent(EventType.CARDS_ADDED_TO_MELD, player, team, List.of(topCard), meldRank, null, "Верхняя карта сброса добавлена в существующую комбинацию");
        } else {
            recordEvent(EventType.MELD_CREATED, player, team, newMeld.getCards(), meldRank, null, "Создана комбинация с верхней картой сброса");
        }

        recordAction(ActionType.TAKE_DISCARD_PILE, player, useExistingMeld ? null : cardsForMeld, meldRank, useExistingMeld ? oldMeld.getCards().stream().map(Card::getId).toList() : null);

        hasDrawnThisTurn = true;
        consecutivePasses = 0;

        if (player.isHandEmpty()) {
            recordEvent(EventType.PLAYER_WENT_OUT, player, team, null, null, null, "Игрок вышел из раунда");

            finishRound(team);
        }
    }

    /**
     * Сбрасывает указанную карту из руки текущего игрока в стопку сброса и завершает его ход.
     *
     * Перед сбросом игрок должен взять карту из прикупа или забрать
     * всю стопку сброса. После сброса ход переходит к следующему игроку.
     *
     * Проверка для выхода из игры.
     * Проверяется 2-ой вариант: если игрок пытается выйти, использовав все карты в руке (сбросив последнюю карту),
     * проверяем есть у его команды канаста.
     * Если у игрока после сброса карты из руки не осталось карт в руке, то он выходит из игры,
     * завершает раунд для всей своей команды.
     *
     * @param card карта, которую необходимо сбросить
     * @throws IllegalStateException если раунд не активен или игрок ещё не взял карту
     * @throws IllegalArgumentException если карта равна null или отсутствует в руке игрока
     * @throws IllegalStateException если игрок пытается выйти из игры без канасты
     */
    public void discardCard(Card card) {
        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        if (!hasDrawnThisTurn) {
            throw new IllegalStateException("Player must draw cards before discarding");
        }

        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null");
        }

        Player player = getCurrentPlayer();

        if (!player.getHand().contains(card)) {
            throw new IllegalArgumentException("Card is not in player's hand");
        }

        Team team = findTeamOfPlayer(player);

        if (player.getHandSize() == 1 && !hasCanasta(team)) {
            throw new IllegalStateException("Cannot go out without a canasta");
        }

        player.removeCard(card);
        discardPile.addCard(card);
        recordEvent(EventType.CARD_DISCARDED, player, team, List.of(card), card.getRank(), null, "Игрок сбросил карту");
        recordAction(ActionType.DISCARD_CARD, player, List.of(card), null, null);

        hasDrawnThisTurn = false;

        if (player.isHandEmpty()) {
            recordEvent(EventType.PLAYER_WENT_OUT, player, team, null, null, null, "Игрок вышел из раунда");
            finishRound(team);
        } else {
            recordEvent(EventType.TURN_ENDED, player, team, null, null, null, "Ход игрока завершён");
            nextTurn();
            turnNumber++;
            recordEvent(EventType.TURN_STARTED, getCurrentPlayer(), findTeamOfPlayer(getCurrentPlayer()), null, null, null, "Начался ход игрока");
        }
    }

    /**
     * Определяет минимальное количество очков, необходимое команде
     * для первого выхода, исходя из её текущего счёта.
     *
     * @param team команда, для которой определяется порог
     * @return минимальное количество очков для первого выхода
     * @throws IllegalArgumentException если команда не участвует в раунде
     */
    private int getInitialMeldMinimum(Team team) {
        if (team == null || !roundResults.containsKey(team)) {
            throw new IllegalArgumentException("Team does not exist");
        }

        int score = teamScoresAtStart.get(team);

        if (score < 0) {
            return 15;
        }

        if (score < 1500) {
            return 50;
        }

        if (score < 3000) {
            return 90;
        }

        return 120;
    }


    /**
     * Определяет стоимость карты в очках для расчёта комбинаций.
     *
     * Стоимость определяется перечислением с поведением из класса Rank.
     * Красные и чёрные тройки обрабатываются отдельно и не участвуют в комбинациях.
     *
     * @param card карта, стоимость которой необходимо определить
     * @return стоимость карты в очках
     * @throws IllegalArgumentException если карта равна null или является тройкой
     */
    private int getCardPoints(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null");
        }

        if (card.getRank() == Rank.THREE) {
            throw new IllegalArgumentException("Threes cannot be used in melds");
        }

        return card.getRank().getPoints();
    }



    /**
     * Проверяет, набирают ли новые комбинации команды минимальное
     * количество очков, необходимое для первого выхода.
     *
     * Если команда уже совершила первый выход,
     * то ей не нужно набирать минимальный порог очков в своих комбинациях для выхода.
     *
     * @param team команда, выполняющая первый выход
     * @param newMelds комбинации, которые команда собирается выложить
     * @return true, если первый выход разрешён
     * @throws IllegalArgumentException если команда или список комбинаций некорректны
     */
    public boolean canMakeInitialMeld(Team team, List<Meld> newMelds) {
        if (team == null || !roundResults.containsKey(team)) {
            throw new IllegalArgumentException("Team does not exist");
        }

        if (newMelds == null || newMelds.isEmpty() || newMelds.stream().anyMatch(meld -> meld == null)) {
            throw new IllegalArgumentException("Invalid melds");
        }

        if (teamsWithInitialMeld.contains(team)) {
            return true;
        }

        int totalPoints = newMelds.stream().flatMap(meld -> meld.getCards().stream()).mapToInt(this::getCardPoints).sum();

        return totalPoints >= getInitialMeldMinimum(team);
    }

    /**
     * Проверяет, может ли текущий игрок выложить новые комбинации.
     *
     * @param newMelds список новых комбинаций
     * @return true, если выкладывание разрешено
     */
    public boolean canCreateMeld(List<Meld> newMelds) {
        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        if (!hasDrawnThisTurn) {
            throw new IllegalStateException("Player must draw cards before creating melds");
        }

        if (newMelds == null || newMelds.isEmpty() || newMelds.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Invalid melds");
        }

        Player player = getCurrentPlayer();
        Team team = findTeamOfPlayer(player);

        List<Card> cardsToMeld = newMelds.stream().flatMap(meld -> meld.getCards().stream()).toList();

        if (cardsToMeld.stream().distinct().count() != cardsToMeld.size()) {
            throw new IllegalArgumentException("The same card cannot be used in multiple melds");
        }

        if (!player.getHand().containsAll(cardsToMeld)) {
            throw new IllegalArgumentException("Player does not have all cards for melds");
        }

        if (!canMakeInitialMeld(team, newMelds)) {
            return false;
        }

        int remainingCards = player.getHandSize() - cardsToMeld.size();

        boolean hasCanastaAfterMeld = hasCanasta(team) || newMelds.stream().anyMatch(this::isCanasta);

        // Сразу запрещаем ситуацию, при которой потом, когда у игрока останется 1 карта
        // и ему надо будет ее сбросить, то у него не окажется канасты и будет тупик
        return remainingCards > 1 || hasCanastaAfterMeld;
    }

    /**
     * Позволяет текущему игроку выложить одну или несколько новых комбинаций.
     *
     * Проверяет наличие всех карт в руке игрока и выполнение условия первого выхода команды.
     * После успешной проверки карты удаляются из руки, а комбинации добавляются на стол команды.
     *
     * Осуществляется проверка для выхода из игры (remainingCards).
     * Проверяется 1-ый вариант: игрок использовал к концу игры все карты из руки (последнюю карту выложил в комбинацию).
     * У команды игрока должна быть выложена хотя бы 1 канаста за всю игру.
     * Если у игрока не осталось карт в руке, то игрок выходит, завершает раунд для всей команды.
     *
     * @param newMelds список комбинаций, которые игрок хочет выложить
     * @throws IllegalStateException если раунд не активен или игрок ещё не взял карты
     * @throws IllegalArgumentException если список некорректен, карты отсутствуют
     * в руке или одна карта используется в нескольких комбинациях
     * @throws IllegalStateException если игрок пытается выйти из игры без канасты
     */
    public void createMeld(List<Meld> newMelds) {
        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        if (!hasDrawnThisTurn) {
            throw new IllegalStateException("Player must draw cards before creating melds");
        }

        if (newMelds == null || newMelds.isEmpty() || newMelds.stream().anyMatch(meld -> meld == null)) {
            throw new IllegalArgumentException("Invalid melds");
        }

        Player player = getCurrentPlayer();
        Team team = findTeamOfPlayer(player);

        List<Card> cardsToMeld = newMelds.stream().flatMap(meld -> meld.getCards().stream()).toList();

        if (cardsToMeld.stream().distinct().count() != cardsToMeld.size()) {
            throw new IllegalArgumentException("The same card cannot be used in multiple melds");
        }

        if (!player.getHand().containsAll(cardsToMeld)) {
            throw new IllegalArgumentException("Player does not have all cards for melds");
        }

        if (!canMakeInitialMeld(team, newMelds)) {
            throw new IllegalArgumentException("Minimum points for initial meld not reached");
        }

        int remainingCards = player.getHandSize() - cardsToMeld.size();

        boolean hasCanastaAfterMeld = hasCanasta(team) || newMelds.stream().anyMatch(this::isCanasta);

        if (remainingCards <= 1 && !hasCanastaAfterMeld) {
            throw new IllegalStateException("Cannot go out without a canasta");
        }

        for (Card card : cardsToMeld) {
            player.removeCard(card);
        }

        melds.get(team).addAll(newMelds);
        teamsWithInitialMeld.add(team);

        for (Meld meld : newMelds) {
            recordEvent(EventType.MELD_CREATED, player, team, meld.getCards(), meld.getRank(), null, "Игрок создал комбинацию");
            recordAction(ActionType.CREATE_MELD, player, meld.getCards(), meld.getRank(), null);
        }

        if (player.isHandEmpty()) {
            recordEvent(EventType.PLAYER_WENT_OUT, player, team, null, null, null, "Игрок вышел из раунда");
            finishRound(team);
        }
    }

    /**
     * Добавляет одну или несколько карт из руки текущего игрока в существующий meld его команды.
     *
     * Осуществляется проверка для выхода из игры (boolean willGoOut).
     * Проверяется 1-ый вариант: игрок использовал к концу игры все карты из руки, выложил в существующую комбинацию сразу все карты,
     * что были у него на руках.
     * У команды игрока должна быть выложена хотя бы 1 канаста за всю игру.
     * Если у игрока не осталось карт в руке, то игрок выходит, завершает раунд для всей команды.
     *
     * @param cardsToAdd карты, которые нужно добавить в meld
     * @param meld комбинация, в которую добавляются карты
     * @throws IllegalStateException если раунд не активен,
     * карта ещё не была взята в этом ходу или meld не принадлежит команде игрока
     * @throws IllegalArgumentException если список пуст, содержит null,
     * повторяющиеся карты или карты, которых нет в руке игрока
     */

    public void addCardsToExistingMeld(List<Card> cardsToAdd, Meld meld) {
        if (!canAddCardsToExistingMeld(cardsToAdd, meld)) {
            throw new IllegalStateException("Cannot add these cards to the meld");
        }

        Player player = getCurrentPlayer();
        Team team = findTeamOfPlayer(player);

        Meld updatedMeld = meld;

        for (Card card : cardsToAdd) {
            updatedMeld = updatedMeld.withAddedCard(card);
        }

        replaceMeld(team, meld, updatedMeld);

        for (Card card : cardsToAdd) {
            player.removeCard(card);
        }

        recordEvent(EventType.CARDS_ADDED_TO_MELD, player, team, cardsToAdd, updatedMeld.getRank(), null, "Игрок добавил карты в существующую комбинацию");
        recordAction(ActionType.ADD_CARDS_TO_MELD, player, cardsToAdd, updatedMeld.getRank(), meld.getCards().stream().map(Card::getId).toList());

        if (player.isHandEmpty()) {
            recordEvent(EventType.PLAYER_WENT_OUT, player, team, null, null, null, "Игрок вышел из раунда");

            finishRound(team);
        }
    }

    /**
     * Проверяет, может ли текущий игрок добавить указанные карты в существующую комбинацию своей команды.
     *
     * @param cardsToAdd карты, которые нужно добавить
     * @param meld комбинация, которую нужно дополнить
     * @return true, если добавление разрешено
     */
    public boolean canAddCardsToExistingMeld(List<Card> cardsToAdd, Meld meld) {
        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        if (!hasDrawnThisTurn) {
            throw new IllegalStateException("Player must draw before adding cards to a meld");
        }

        if (cardsToAdd == null || cardsToAdd.isEmpty() || cardsToAdd.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Invalid cards to add");
        }

        if (cardsToAdd.stream().distinct().count() != cardsToAdd.size()) {
            throw new IllegalArgumentException("Cards to add cannot contain duplicates");
        }

        if (meld == null) {
            throw new IllegalArgumentException("Meld cannot be null");
        }

        Player player = getCurrentPlayer();
        Team team = findTeamOfPlayer(player);

        if (!melds.get(team).contains(meld)) {
            throw new IllegalArgumentException("Meld does not belong to player's team");
        }

        if (!player.getHand().containsAll(cardsToAdd)) {
            throw new IllegalArgumentException("Player does not have all cards to add");
        }

        Meld updatedMeld = meld;

        for (Card card : cardsToAdd) {
            if (card.isRedThree() || card.isBlackThree()) {
                return false;
            }

            if (!card.isWild() && card.getRank() != meld.getRank()) {
                return false;
            }

            try {
                updatedMeld = updatedMeld.withAddedCard(card);
            } catch (IllegalArgumentException exception) {
                // Добавление нарушает правила комбинации (например диких карт стало > натуральных)
                return false;
            }
        }

        int remainingCards = player.getHandSize() - cardsToAdd.size();

        boolean hasCanastaAfterAdd = hasCanasta(team) || isCanasta(updatedMeld);

        return remainingCards > 1 || hasCanastaAfterAdd;
    }



    /**
     * Подсчитывает бонусные очки за красные тройки игроков указанной команды.
     *
     * За каждую красную тройку команда получает +100 очков.
     *
     * @param team команда, для которой подсчитывается бонус
     * @return количество бонусных очков
     * @throws IllegalArgumentException если команда не участвует в раунде
     */
    private int calculateRedThreePoints(Team team) {
        if (team == null || !roundResults.containsKey(team)) {
            throw new IllegalArgumentException("Team does not exist");
        }

        int redThreeCount = team.getPlayers().stream().mapToInt(player -> redThrees.get(player).size()).sum();

        return redThreeCount * 100;
    }

    /**
     * Подсчитывает штрафные очки за карты, оставшиеся в руке игрока на момент завершения раунда.
     *
     * @param player игрок, чьи карты подсчитываются
     * @return сумма штрафных очков за оставшиеся карты
     * @throws IllegalArgumentException если игрок не участвует в раунде
     */
    private int calculateHandPoints(Player player) {
        if (player == null || !players.contains(player)) {
            throw new IllegalArgumentException("Unknown player");
        }

        int sum = 0;

        for (Card card : player.getHand()) {
            if (card.isBlackThree()) {
                sum += 100;
            } else if (card.isRedThree()) {
                sum += 20;
            } else {
                sum += getCardPoints(card);
            }
        }

        return sum;
    }

    /**
     * Подсчитывает очки за все карты в комбинациях, выложенных командой.
     *
     * @param team команда, чьи комбинации подсчитываются
     * @return общая стоимость карт во всех комбинациях команды
     * @throws IllegalArgumentException если команда не участвует в раунде
     */
    private int calculateMeldPoints(Team team) {
        if (team == null || !roundResults.containsKey(team)) {
            throw new IllegalArgumentException("Team does not exist");
        }

        return melds.get(team).stream().flatMap(meld -> meld.getCards().stream()).mapToInt(this::getCardPoints).sum();
    }

    /**
     * Проверяет, является ли комбинация канастой.
     * Канастой считается комбинация из 7 карт.
     *
     * @param meld комбинация для проверки
     * @return true, если комбинация содержит не менее семи карт
     * @throws IllegalArgumentException если комбинация равна null
     */
    private boolean isCanasta(Meld meld) {
        if (meld == null) {
            throw new IllegalArgumentException("Meld cannot be null");
        }

        return meld.getCards().size() >= 7;
    }

    /**
     * Подсчитывает бонусные очки за чистые и грязные канасты команды.
     *
     * Чистая канаста дает 500 очков, а грязная 300 очков.
     *
     * @param team команда, чьи канасты подсчитываются
     * @return сумма бонусных очков за все канасты команды
     * @throws IllegalArgumentException если команда не участвует в раунде
     */
    private int calculateCanastaPoints(Team team) {
        if (team == null || !roundResults.containsKey(team)) {
            throw new IllegalArgumentException("Team does not exist");
        }

        int totalPoints = 0;

        for (Meld meld : melds.get(team)) {
            if (isCanasta(meld)) {
                boolean hasWildCards = meld.getCards().stream().anyMatch(Card::isWild);

                if (hasWildCards) {
                    totalPoints += 300;
                } else {
                    totalPoints += 500;
                }
            }
        }

        return totalPoints;
    }


    /**
     * Проверяет, есть ли у команды хотя бы одна канаста.
     *
     * @param team команда, для которой проверяется наличие канасты
     * @return true, если команда собрала хотя бы одну канасту
     * @throws IllegalArgumentException если команда не участвует в раунде
     */
    public boolean hasCanasta(Team team) {
        if (team == null || !roundResults.containsKey(team)) {
            throw new IllegalArgumentException("Team does not exist");
        }

        return melds.get(team).stream().anyMatch(this::isCanasta);
    }


    /**
     * Подсчитывает итоговые очки команды за завершённый раунд.
     *
     * Учитываются очки за комбинации, бонусы за канасты и красные тройки,
     * бонус за выход и штрафы за карты, оставшиеся на руках игроков.
     *
     * @param team команда, для которой подсчитываются очки
     * @param winningTeam команда, игрок которой завершил раунд;
     * null, если раунд завершился после того, как никто из 4 игроков не смог сделать ход
     * @return итоговое количество очков команды за раунд
     * @throws IllegalArgumentException если команда не участвует в раунде
     */
    private int calculateRoundPoints(Team team, Team winningTeam) {
        if (team == null || !roundResults.containsKey(team)) {
            throw new IllegalArgumentException("Team does not exist");
        }

        int points = calculateMeldPoints(team) + calculateCanastaPoints(team) + calculateRedThreePoints(team);

        if (team.equals(winningTeam)) {
            points += 100;
        }

        int penaltyPoints = team.getPlayers().stream().mapToInt(this::calculateHandPoints).sum();

        return points - penaltyPoints;
    }

    /**
     * Завершает текущий раунд и сохраняет итоговые очки команд.
     *
     * Если есть победитель, то это команда != null, если все 4 игрока пропустили ход, то победителей нет winningTeam = null.
     *
     * @param winningTeam команда, завершившая раунд
     * @throws IllegalStateException если раунд уже завершён или команда не может завершить раунд
     * @throws IllegalArgumentException если команда не участвует в раунде
     */
    private void finishRound(Team winningTeam) {
        if (status != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        if (winningTeam != null && !teams.contains(winningTeam)) {
            throw new IllegalArgumentException("Team does not participate in this round");
        }

        if (winningTeam != null && !hasCanasta(winningTeam)) {
            throw new IllegalStateException("Winning team must have at least one canasta");
        }

        for (Team team : teams) {
            int points = calculateRoundPoints(team, winningTeam);
            roundResults.put(team, points);
            recordEvent(EventType.ROUND_SCORED, null, team, null, null, points, "Команда получила очки за раунд");
        }

        status = RoundStatus.FINISHED;
        recordEvent(EventType.ROUND_FINISHED, null, winningTeam, null, null, null, "Раунд завершён");
    }


    /**
     * Возвращает итоговые очки команд за завершённый раунд.
     *
     * @return неизменяемая копия результатов раунда
     * @throws IllegalStateException если раунд ещё не завершён
     */
    public Map<Team, Integer> getRoundResults() {
        if (status != RoundStatus.FINISHED && status != RoundStatus.DEAD_HAND) {
            throw new IllegalStateException("Round is not finished");
        }

        return Map.copyOf(roundResults);
    }


    /**
     * Проверяет, может ли текущий игрок забрать стопку сброса хотя бы одним допустимым способом.
     *
     * Используется для проверки завершения раунда при пустом прикупе.
     *
     * @return true, если существует допустимый вариант взятия стопки
     */
    private boolean canTakeDiscardPile() {
        for (Rank rank : Rank.values()) {
            if (rank != Rank.TWO && rank != Rank.THREE && rank != Rank.JOKER && canTakeDiscardPile(rank)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Возвращает номер текущего хода.
     */
    public int getTurnNumber() {
        return turnNumber;
    }

    /**
     * Возвращает количество последовательных пропусков.
     */
    public int getConsecutivePasses() {
        return consecutivePasses;
    }

    /**
     * Возвращает индекс текущего игрока.
     */
    public int getCurrentPlayerIndex() {
        return currentPlayerIndex;
    }

    /**
     * Проверяет, взял ли игрок карту в текущем ходу.
     */
    public boolean hasDrawnThisTurn() {
        return hasDrawnThisTurn;
    }

    /**
     * Возвращает колоду.
     */
    public Deck getDeck() {
        return deck;
    }

    /**
     * Возвращает стопку сброса.
     */
    public DiscardPile getDiscardPile() {
        return discardPile;
    }

    /**
     * Возвращает отложенные красные тройки игроков.
     */
    public Map<Player, List<Card>> getRedThrees() {
        Map<Player, List<Card>> result = new HashMap<>();

        redThrees.forEach((player, cards) -> result.put(player, List.copyOf(cards)));

        return Map.copyOf(result);
    }

    /**
     * Возвращает комбинации всех команд.
     */
    public Map<Team, List<Meld>> getAllMelds() {
        Map<Team, List<Meld>> result = new HashMap<>();

        melds.forEach((team, teamMelds) -> result.put(team, List.copyOf(teamMelds)));

        return Map.copyOf(result);
    }

    /**
     * Возвращает промежуточные или итоговые результаты раунда.
     */
    public Map<Team, Integer> getRoundResultsForSave() {
        return Map.copyOf(roundResults);
    }

    /**
     * Возвращает очки команд на начало раунда.
     */
    public Map<Team, Integer> getTeamScoresAtStart() {
        return teamScoresAtStart;
    }

    /**
     * Возвращает команды, выполнившие первоначальный выход.
     */
    public Set<Team> getTeamsWithInitialMeld() {
        return Set.copyOf(teamsWithInitialMeld);
    }


    /**
     * Восстанавливает раунд из сохранённого состояния.
     *
     * @param players игроки в порядке ходов
     * @param teams команды
     * @param teamScoresAtStart очки команд на начало раунда
     * @param deck восстановленная колода
     * @param discardPile восстановленная стопка сброса
     * @param redThrees отложенные красные тройки игроков
     * @param melds комбинации команд
     * @param hasDrawnThisTurn признак взятия карты в текущем ходу
     * @param roundResults результаты раунда
     * @param teamsWithInitialMeld команды, выполнившие первоначальный выход
     * @param roundNumber номер раунда
     * @param turnNumber номер хода
     * @param consecutivePasses количество последовательных пропусков
     * @param currentPlayerIndex индекс текущего игрока
     * @param status состояние раунда
     * @param events события раунда
     * @return восстановленный раунд
     */
    public static Round restore(
            List<Player> players,
            List<Team> teams,
            Map<Team, Integer> teamScoresAtStart,
            Deck deck,
            DiscardPile discardPile,
            Map<Player, List<Card>> redThrees,
            Map<Team, List<Meld>> melds,
            boolean hasDrawnThisTurn,
            Map<Team, Integer> roundResults,
            Set<Team> teamsWithInitialMeld,
            int roundNumber,
            int turnNumber,
            int consecutivePasses,
            int currentPlayerIndex,
            RoundStatus status,
            List<GameEvent> events
    ) {
        return restore(players, teams, teamScoresAtStart, deck, discardPile, redThrees,
                melds, hasDrawnThisTurn, roundResults, teamsWithInitialMeld, roundNumber,
                turnNumber, consecutivePasses, currentPlayerIndex, status, events, new ActionLog());
    }

    /**
     * Восстанавливает раунд из сохранённого состояния вместе с общим журналом действий.
     *
     * @param actionLog журнал действий партии
     * @return восстановленный раунд
     */
    public static Round restore(
            List<Player> players,
            List<Team> teams,
            Map<Team, Integer> teamScoresAtStart,
            Deck deck,
            DiscardPile discardPile,
            Map<Player, List<Card>> redThrees,
            Map<Team, List<Meld>> melds,
            boolean hasDrawnThisTurn,
            Map<Team, Integer> roundResults,
            Set<Team> teamsWithInitialMeld,
            int roundNumber,
            int turnNumber,
            int consecutivePasses,
            int currentPlayerIndex,
            RoundStatus status,
            List<GameEvent> events,
            ActionLog actionLog
    ) {
        if (actionLog == null) {
            throw new IllegalArgumentException("Action log cannot be null");
        }

        if (redThrees == null || melds == null || roundResults == null || teamsWithInitialMeld == null || events == null) {
            throw new IllegalArgumentException("Restored collections cannot be null");
        }

        if (roundNumber <= 0 || turnNumber < 0 || consecutivePasses < 0) {
            throw new IllegalArgumentException("Invalid round state");
        }

        if (currentPlayerIndex < 0 || currentPlayerIndex >= 4) {
            throw new IllegalArgumentException("Invalid current player index");
        }

        if (status == null) {
            throw new IllegalArgumentException("Round status cannot be null");
        }

        Round round = new Round(players, teams, teamScoresAtStart, deck, discardPile, actionLog);

        if (redThrees.size() != players.size() || players.stream().anyMatch(player -> !redThrees.containsKey(player))) {
            throw new IllegalArgumentException("Invalid red threes data");
        }

        if (melds.size() != teams.size() || teams.stream().anyMatch(team -> !melds.containsKey(team))) {
            throw new IllegalArgumentException("Invalid melds data");
        }

        if (roundResults.size() != teams.size() || teams.stream().anyMatch(team -> !roundResults.containsKey(team))) {
            throw new IllegalArgumentException("Invalid round results");
        }

        if (teamsWithInitialMeld.stream().anyMatch(team -> !teams.contains(team))) {
            throw new IllegalArgumentException("Unknown team in initial meld data");
        }

        for (Player player : players) {
            List<Card> cards = redThrees.get(player);

            if (cards == null || cards.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Invalid red threes cards");
            }

            round.redThrees.get(player).addAll(cards);
        }

        for (Team team : teams) {
            List<Meld> teamMelds = melds.get(team);
            Integer result = roundResults.get(team);

            if (teamMelds == null || teamMelds.stream().anyMatch(Objects::isNull) || result == null) {
                throw new IllegalArgumentException("Invalid team data");
            }

            round.melds.get(team).addAll(teamMelds);
            round.roundResults.put(team, result);
        }

        round.teamsWithInitialMeld.addAll(teamsWithInitialMeld);

        round.hasDrawnThisTurn = hasDrawnThisTurn;
        round.roundNumber = roundNumber;
        round.turnNumber = turnNumber;
        round.consecutivePasses = consecutivePasses;
        round.currentPlayerIndex = currentPlayerIndex;
        round.status = status;

        for (GameEvent event : events) {
            round.eventLog.add(event);
        }

        return round;
    }
}