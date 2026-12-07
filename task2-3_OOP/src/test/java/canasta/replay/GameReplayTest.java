package canasta.replay;

import canasta.game.Game;
import canasta.game.Round;
import canasta.model.Card;
import canasta.model.GameRandom;
import canasta.model.Player;
import canasta.model.Team;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Проверки восстановления партии из исходного снимка и журнала действий.
 */
class GameReplayTest {

    /** Создаёт новую партию с фиксированным состоянием генератора.
     */
    private Game createGame() {
        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");
        List<Player> players = List.of(north, east, south, west);
        List<Team> teams = List.of(new Team(0, List.of(north, south)), new Team(1, List.of(east, west)));

        return new Game(players, teams, new GameRandom(24));
    }

    /** Проверяет, что исходный снимок создаётся до первой раздачи.
     */
    @Test
    @DisplayName("Партия с GameRandom получает исходный снимок для воспроизведения")
    void shouldCaptureInitialSnapshot() {
        Game game = createGame();

        assertNotNull(game.getReplaySnapshot());
        assertEquals(4, game.getReplaySnapshot().players().size());
        assertEquals(2, game.getReplaySnapshot().teams().size());
    }

    /** Проверяет, что при повторе партии из журнала будет совершено одно и то же действие при одинаковом начальном seed.
     */
    @Test
    @DisplayName("Повтор воспроизводит раздачу и взятие карты из колоды")
    void shouldReplayDeckDraw() {
        Game original = createGame();
        original.startNextRound();
        original.getCurrentRound().drawFromDeck();

        ReplayResult result = new GameReplay().replay(original.getReplaySnapshot(), original.getActions());

        assertEquals(1, result.appliedActions());
        assertEquals(original.getCurrentRound().getCurrentPlayer().getHand(), result.game().getCurrentRound().getCurrentPlayer().getHand());
        assertEquals(original.getCurrentRound().getDeck().getCards(), result.game().getCurrentRound().getDeck().getCards());
    }

    /**
     * Проверяет, что после воспроизведения партии совпадает состояние
     * основных игровых действий и журнал действий.
     */
    @Test
    @DisplayName("Повтор партии восстанавливает одинаковое состояние и журнал действий")
    void shouldRestoreSameGamePosition() {
        Game original = createGame();

        original.startNextRound();

        // Первое действие: Север берёт карту из колоды
        original.getCurrentRound().drawFromDeck();

        // Второе действие: Север сбрасывает одну карту
        Card cardToDiscard = original.getCurrentRound().getCurrentPlayer().getHand().get(0);

        original.getCurrentRound().discardCard(cardToDiscard);

        // Третье действие: Восток берёт карту из колоды
        original.getCurrentRound().drawFromDeck();

        // Воспроизводим все действия из журнала
        ReplayResult result = new GameReplay().replay(original.getReplaySnapshot(), original.getActions());

        Game replayed = result.game();

        Round originalRound = original.getCurrentRound();
        Round replayedRound = replayed.getCurrentRound();

        // Проверяем количество воспроизведённых действий
        assertEquals(3, result.appliedActions());

        // Сравниваем руки всех игроков.
        for (int i = 0; i < original.getPlayers().size(); i++) {
            assertEquals(original.getPlayers().get(i).getHand(), replayed.getPlayers().get(i).getHand());
        }

        // Сравниваем колоды
        assertEquals(originalRound.getDeck().getCards(), replayedRound.getDeck().getCards());

        // Сравниваем стопки сброса.
        assertEquals(originalRound.getDiscardPile().getCards(), replayedRound.getDiscardPile().getCards());

        // Сравниваем текущего игрока.
        assertEquals(originalRound.getCurrentPlayerIndex(), replayedRound.getCurrentPlayerIndex());

        // Проверяем, что журнал действий полностью совпадает.
        assertEquals(original.getActions(), replayed.getActions());
    }

    /** Проверяет ошибку, если исполнитель получил некорректный журнал.
     */
    @Test
    @DisplayName("Повтор сообщает индекс некорректного действия")
    void shouldReportInvalidActionIndex() {
        Game game = createGame();
        GameAction invalid = new GameAction(ActionType.DISCARD_CARD, 1, 0, List.of(9999), null, List.of());

        ReplayException exception = assertThrows(ReplayException.class, () -> new GameReplay().replay(game.getReplaySnapshot(), List.of(invalid)));

        assertEquals(0, exception.getActionIndex());
    }
}
