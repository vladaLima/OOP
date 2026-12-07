package canasta.replay;

import canasta.game.Game;
import canasta.game.Round;
import canasta.model.Card;
import canasta.model.GameRandom;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Воспроизводит партию Канаста из исходного снимка и последовательности действий.
 * Все игровые изменения выполняются существующими методами Round, поэтому правила
 * игры не дублируются в классе воспроизведения.
 */
public class GameReplay {

    /**
     * Создаёт исполнитель воспроизведения.
     */
    public GameReplay() {
    }


    /**
     * Воспроизводит партию на основе журнала действий.
     *
     * @param actionLog журнал действий для воспроизведения
     * @return результат воспроизведения партии
     * @throws IllegalArgumentException если журнал отсутствует или не содержит начального снимка
     */
    public ReplayResult replay(ActionLog actionLog) {
        if (actionLog == null || actionLog.getInitialSnapshot() == null) {
            throw new IllegalArgumentException("Action log must contain an initial snapshot");}

        return replay(actionLog.getInitialSnapshot(), actionLog.getActions());
    }


    /**
     * Восстанавливает партию из снимка и последовательно применяет все действия журнала.
     *
     * @param snapshot исходное состояние до первого раунда
     * @param actions действия в порядке их записи
     * @return восстановленная партия и число применённых действий
     * @throws IllegalArgumentException если снимок или список действий равен null
     * @throws ReplayException если одно из действий нельзя применить
     */
    public ReplayResult replay(ReplaySnapshot snapshot, List<GameAction> actions) {
        if (snapshot == null || actions == null) {
            throw new IllegalArgumentException("Snapshot and actions cannot be null");
        }

        // Сначала восстанавливаем исходные игровые объекты и команды
        Map<Integer, Player> playersById = new HashMap<>();
        List<Player> players = new ArrayList<>();

        for (ReplaySnapshot.PlayerState data : snapshot.players()) {
            Player player = Player.restore(data.id(), data.name(), toCards(data.hand()));

            if (playersById.put(player.getId(), player) != null) {
                throw new IllegalArgumentException("Duplicate player id in replay snapshot");
            }

            players.add(player);
        }

        List<Team> teams = new ArrayList<>();

        for (ReplaySnapshot.TeamState data : snapshot.teams()) {
            List<Player> members = data.playerIds().stream().map(id -> requirePlayer(playersById, id)).toList();
            teams.add(new Team(data.id(), members));
        }

        // Новый журнал заполняется повторно выполняемыми действиями
        ActionLog replayedLog = new ActionLog(snapshot);
        Game game = new Game(players, teams, GameRandom.fromState(snapshot.randomState()), snapshot.targetScore(), replayedLog);

        int index = 0;
        while (index < actions.size()) {
            GameAction action = actions.get(index);

            try {
                // Переходим к нужному раунду ТОЛЬКО после завершения предыдущего
                if (!game.hasStarted() || game.getRoundNumber() < action.roundNumber()) {
                    while (!game.hasStarted() || game.getRoundNumber() < action.roundNumber()) {
                        game.startNextRound();
                    }
                }
                if (game.getRoundNumber() != action.roundNumber()) {
                    throw new IllegalStateException("Action round number does not match the current round");
                }

                Round round = game.getCurrentRound();
                Player actor = requirePlayer(playersById, action.playerId());

                if (round.getCurrentPlayer() != actor) {
                    throw new IllegalStateException("Action player is not the current player");
                }

                // Несколько CREATE_MELD подряд относятся к одному вызову выкладывания комбинаций.
                if (action.type() == ActionType.CREATE_MELD) {
                    List<Meld> melds = new ArrayList<>();
                    int next = index;

                    while (next < actions.size()) {
                        GameAction candidate = actions.get(next);

                        if (candidate.type() != ActionType.CREATE_MELD || candidate.roundNumber() != action.roundNumber() || candidate.playerId() != action.playerId()) {
                            break;
                        }

                        melds.add(new Meld(candidate.meldRank(), findCards(game, candidate.cardIds())));
                        next++;
                    }

                    round.createMeld(melds);
                    index = next;

                    continue;
                }

                applyAction(game, round, action);
                index++;

            } catch (Exception exception) {
                throw new ReplayException(index, exception.getMessage(), exception);
            }
        }

        return new ReplayResult(game, actions.size());
    }

    /**
     * Выполняет одно действие журнала дествий игрока.
     *
     * @param game воспроизводимая партия
     * @param round текущий раунд
     * @param action запись журнала
     */
    private void applyAction(Game game, Round round, GameAction action) {
        switch (action.type()) {
            case DRAW_FROM_DECK, PASS_TURN -> round.drawFromDeck();

            case TAKE_DISCARD_PILE -> {
                Meld meld = action.existingMeldCardIds().isEmpty() ? null : findMeld(round, action.existingMeldCardIds());
                round.takeDiscardPile(action.meldRank(), meld);
            }

            case ADD_CARDS_TO_MELD -> round.addCardsToExistingMeld(
                    findCards(game, action.cardIds()), findMeld(round, action.existingMeldCardIds()));

            case DISCARD_CARD -> {
                List<Card> cards = findCards(game, action.cardIds());

                if (cards.size() != 1) {
                    throw new IllegalStateException("Discard action must contain exactly one card");
                }

                round.discardCard(cards.get(0));
            }

            case CREATE_MELD -> throw new IllegalStateException("CREATE_MELD must be processed as a group");
        }
    }

    /**
     * Восстанавливает карты из DTO.
     *
     * @param data DTO-карты
     * @return игровые карты
     */
    private static List<Card> toCards(List<ReplaySnapshot.CardState> data) {
        return data.stream().map(card -> new Card(card.id(), card.rank(), card.suit(), card.jokerColor())).toList();
    }

    /**
     * Находит игрока по идентификатору.
     *
     * @param players индекс игроков
     * @param id идентификатор игрока
     * @return найденный игрок
     */
    private static Player requirePlayer(Map<Integer, Player> players, int id) {
        Player player = players.get(id);
        if (player == null) {
            throw new IllegalArgumentException("Unknown player id: " + id);
        }
        return player;
    }

    /**
     * Находит карты по идентификаторам во всех игровых зонах.
     *
     * @param game текущая партия
     * @param ids идентификаторы карт
     * @return карты в запрошенном порядке
     */
    private static List<Card> findCards(Game game, List<Integer> ids) {
        Map<Integer, Card> cards = new HashMap<>();

        for (Player player : game.getPlayers()) {
            player.getHand().forEach(card -> cards.put(card.getId(), card));
        }

        if (game.hasStarted()) {
            Round round = game.getCurrentRound();

            round.getDeck().getCards().forEach(card -> cards.put(card.getId(), card));
            round.getDiscardPile().getCards().forEach(card -> cards.put(card.getId(), card));
            round.getRedThrees().values().forEach(list ->
                    list.forEach(card -> cards.put(card.getId(), card)));
            round.getAllMelds().values().forEach(list ->
                    list.forEach(meld ->
                            meld.getCards().forEach(card -> cards.put(card.getId(), card))));
        }

        List<Card> result = new ArrayList<>();

        for (Integer id : ids) {
            Card card = cards.get(id);

            if (card == null) {
                throw new IllegalArgumentException("Unknown card id: " + id);
            }

            result.add(card);
        }

        return result;
    }

    /**
     * Находит комбинацию по точному набору её исходных карт.
     *
     * @param round текущий раунд
     * @param cardIds идентификаторы карт комбинации
     * @return найденная комбинация
     */
    private static Meld findMeld(Round round, List<Integer> cardIds) {
        if (cardIds == null || cardIds.isEmpty()) {
            throw new IllegalArgumentException("Meld card identifiers are missing");
        }
        return round.getAllMelds().values().stream().flatMap(List::stream).filter(meld -> meld.getCards().stream().map(Card::getId).toList().equals(cardIds)).findFirst().orElseThrow(() -> new IllegalArgumentException("Meld not found in replay state"));
    }
}
