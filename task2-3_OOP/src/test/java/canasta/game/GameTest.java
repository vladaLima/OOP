
package canasta.game;

import canasta.model.Player;
import canasta.model.Team;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GameTest {

    /**
     * Создаёт стандартный набор игроков и команд:
     * Север и Юг — команда А;
     * Восток и Запад — команда Б.
     *
     * @return подготовленный набор участников для тестирования
     */
    private GameTestData createGameData() {
        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        List<Player> players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        List<Team> teams = List.of(teamA, teamB);

        return new GameTestData(players, teams, teamA, teamB);
    }

    /**
     * Создаёт Game с настройками по умолчанию.
     *
     * @return новая партия
     */
    private Game createGame() {
        GameTestData data = createGameData();

        return new Game(data.players(), data.teams(), new Random(12345));
    }

    @Test
    @DisplayName("При создании игры обе команды начинают с нулевым счётом")
    void shouldInitializeTeamScoresWithZero() {
        GameTestData data = createGameData();

        Game game = new Game(data.players(), data.teams(), new Random(12345));

        Map<Team, Integer> scores = game.getTeamScores();

        assertEquals(0, scores.get(data.teamA()));
        assertEquals(0, scores.get(data.teamB()));
    }

    @Test
    @DisplayName("При создании игры устанавливается стандартная цель в 5000 очков")
    void shouldUseDefaultTargetScore() {
        Game game = createGame();

        assertEquals(5000, game.getTargetScore());
    }

    @Test
    @DisplayName("При создании игры можно установить собственную цель по очкам")
    void shouldUseCustomTargetScore() {
        GameTestData data = createGameData();

        Game game = new Game(data.players(), data.teams(), new Random(12345), 1000);

        assertEquals(1000, game.getTargetScore());
    }

    @Test
    @DisplayName("До запуска первого раунда текущий раунд отсутствует")
    void shouldNotHaveCurrentRoundBeforeStart() {
        Game game = createGame();

        assertThrows(IllegalStateException.class, game::getCurrentRound);
    }

    @Test
    @DisplayName("Новая партия изначально не завершена")
    void shouldNotBeFinishedAfterCreation() {
        Game game = createGame();

        assertFalse(game.isFinished());
    }

    @Test
    @DisplayName("До завершения партии победитель не определён")
    void shouldNotHaveWinnerBeforeGameFinishes() {
        Game game = createGame();

        assertNull(game.getWinningTeam());
    }

    @Test
    @DisplayName("После запуска партии создаётся и запускается первый раунд")
    void shouldStartFirstRound() {
        Game game = createGame();

        game.startNextRound();

        assertNotNull(game.getCurrentRound());
        assertEquals(RoundStatus.IN_PROGRESS, game.getCurrentRound().getStatus());
    }

    @Test
    @DisplayName("После запуска первого раунда игра остаётся незавершённой")
    void shouldNotFinishGameAfterStartingFirstRound() {
        Game game = createGame();

        game.startNextRound();

        assertFalse(game.isFinished());
        assertNull(game.getWinningTeam());
    }

    @Test
    @DisplayName("Нельзя запустить следующий раунд, пока текущий продолжается")
    void shouldNotStartNextRoundWhileCurrentRoundIsInProgress() {
        Game game = createGame();

        game.startNextRound();

        assertThrows(IllegalStateException.class, game::startNextRound);
    }

    @Test
    @DisplayName("Список игроков нельзя изменить через полученное значение")
    void shouldReturnUnmodifiablePlayersList() {
        Game game = createGame();

        assertThrows(UnsupportedOperationException.class, () -> game.getPlayers().clear());
    }

    @Test
    @DisplayName("Список команд нельзя изменить через полученное значение")
    void shouldReturnUnmodifiableTeamsList() {
        Game game = createGame();

        assertThrows(UnsupportedOperationException.class, () -> game.getTeams().clear());
    }

    @Test
    @DisplayName("Таблицу очков нельзя изменить через полученное значение")
    void shouldReturnUnmodifiableTeamScores() {
        GameTestData data = createGameData();

        Game game = new Game(data.players(), data.teams(), new Random(12345));

        Map<Team, Integer> scores = game.getTeamScores();

        assertThrows(UnsupportedOperationException.class, () -> scores.put(data.teamA(), 100));
    }

    @Test
    @DisplayName("Нельзя создать игру без списка игроков")
    void shouldRejectNullPlayers() {
        GameTestData data = createGameData();

        assertThrows(IllegalArgumentException.class, () -> new Game(null, data.teams(), new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру с количеством игроков, меньшим четырех")
    void shouldRejectIncorrectNumberOfPlayers() {
        GameTestData data = createGameData();

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players().subList(0, 3), data.teams(), new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру, если список игроков содержит null")
    void shouldRejectNullPlayer() {
        GameTestData data = createGameData();

        List<Player> players = java.util.Arrays.asList(data.players().get(0), null, data.players().get(2), data.players().get(3));

        assertThrows(IllegalArgumentException.class, () -> new Game(players, data.teams(), new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру с повторяющимися игроками")
    void shouldRejectDuplicatePlayers() {
        GameTestData data = createGameData();

        List<Player> players = List.of(data.players().get(0), data.players().get(1), data.players().get(0), data.players().get(3));

        assertThrows(IllegalArgumentException.class, () -> new Game(players, data.teams(), new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру без списка команд")
    void shouldRejectNullTeams() {
        GameTestData data = createGameData();

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players(), null, new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру с количеством команд, не равным два")
    void shouldRejectIncorrectNumberOfTeams() {
        GameTestData data = createGameData();

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players(), List.of(data.teamA()), new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру, если список команд содержит null")
    void shouldRejectNullTeam() {
        GameTestData data = createGameData();

        List<Team> teams = java.util.Arrays.asList(data.teamA(), null);

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players(), teams, new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру с повторяющимися командами")
    void shouldRejectDuplicateTeams() {
        GameTestData data = createGameData();

        Team anotherTeamWithSameId = new Team(data.teamA().getId(), data.teamA().getPlayers());

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players(), List.of(data.teamA(), anotherTeamWithSameId), new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру с неправильным расположением игроков по командам")
    void shouldRejectIncorrectTeamSeating() {
        GameTestData data = createGameData();

        List<Team> teams = List.of(new Team(2, List.of(data.players().get(0), data.players().get(1))), new Team(3, List.of(data.players().get(2), data.players().get(3))));

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players(), teams, new Random(1)));
    }

    @Test
    @DisplayName("Нельзя создать игру без генератора случайных чисел")
    void shouldRejectNullRandom() {
        GameTestData data = createGameData();

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players(), data.teams(), null));
    }

    @Test
    @DisplayName("Нельзя создать игру с нулевой целью по очкам")
    void shouldRejectZeroTargetScore() {
        GameTestData data = createGameData();

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players(), data.teams(), new Random(1), 0));
    }

    @Test
    @DisplayName("Нельзя создать игру с отрицательной целью по очкам")
    void shouldRejectNegativeTargetScore() {
        GameTestData data = createGameData();

        assertThrows(IllegalArgumentException.class, () -> new Game(data.players(), data.teams(), new Random(1), -100));
    }

    /**
     * Хранит подготовленные данные для создания тестовой партии.
     *
     * @param players список игроков в порядке ходов
     * @param teams список команд
     * @param teamA первая команда
     * @param teamB вторая команда
     */
    private record GameTestData(List<Player> players, List<Team> teams, Team teamA, Team teamB) {}
}
