package canasta.persistence;

import canasta.game.Game;
import canasta.game.Round;
import canasta.game.RoundStatus;
import canasta.model.GameRandom;
import canasta.model.Player;
import canasta.model.Team;
import canasta.persistence.dto.GameData;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameSaveServiceTest {
    @TempDir
    Path tempDir;

    /**
     * Создаёт новую партию с четырьмя игроками
     * и двумя командами.
     */
    private Game createGame() {
        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        List<Player> players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        List<Team> teams = List.of(teamA, teamB);

        return new Game(players, teams, new GameRandom(12345));
    }

    /**
     * Проверяет преобразование Game в GameData
     * и обратное восстановление Game из GameData.
     */
    @Test
    @DisplayName("Game корректно преобразуется в GameData и обратно")
    void shouldConvertGameToDataAndBack() {
        Game originalGame = createGame();

        GameData data = GameSaveMapper.toGameData(originalGame);

        assertNotNull(data);
        assertEquals(4, data.players().size());
        assertEquals(2, data.teams().size());
        assertEquals(originalGame.getTargetScore(), data.targetScore());
        assertEquals(originalGame.getRoundNumber(), data.roundNumber());
        assertEquals(originalGame.getRandomState(), data.randomState());
        assertNull(data.currentRound());

        Game restoredGame = GameSaveMapper.fromGameData(data);

        assertNotNull(restoredGame);
        assertFalse(restoredGame.hasStarted());

        // Проверяем, что повторное преобразование даёт те же данные
        assertEquals(data, GameSaveMapper.toGameData(restoredGame));
    }

    /**
     * Проверяет преобразование партии, в которой уже начался первый раунд.
     */
    @Test
    @DisplayName("Преобразование сохраняет состояние начатого раунда")
    void shouldConvertStartedGameToDataAndBack() {
        Game originalGame = createGame();
        originalGame.startNextRound();

        GameData data = GameSaveMapper.toGameData(originalGame);

        assertNotNull(data.currentRound());
        assertEquals(1, data.roundNumber());
        assertEquals(RoundStatus.IN_PROGRESS, data.currentRound().status());

        Game restoredGame = GameSaveMapper.fromGameData(data);

        assertTrue(restoredGame.hasStarted());
        assertNotNull(restoredGame.getCurrentRound());

        assertEquals(data, GameSaveMapper.toGameData(restoredGame));
    }

    /**
     * Проверяет, что сервис создаёт JSON-файл
     * и записывает в него данные партии.
     */
    @Test
    @DisplayName("Сервис сохраняет партию в JSON-файл")
    void shouldSaveGameToJsonFile() throws IOException {
        Game game = createGame();
        GameSaveService service = new GameSaveService();

        Path savePath = tempDir.resolve("game.json");

        service.save(game, savePath);

        assertTrue(Files.exists(savePath));
        assertTrue(Files.size(savePath) > 0);

        String json = Files.readString(savePath);

        assertTrue(json.contains("\"players\""));
        assertTrue(json.contains("\"teams\""));
        assertTrue(json.contains("\"targetScore\""));
        assertTrue(json.contains("\"randomState\""));
    }

    /**
     * Проверяет загрузку партии из JSON-файла
     * до начала первого раунда.
     */
    @Test
    @DisplayName("Сервис загружает партию до начала первого раунда")
    void shouldLoadGameBeforeFirstRound() throws IOException {
        Game originalGame = createGame();
        GameSaveService service = new GameSaveService();

        Path savePath = tempDir.resolve("before-round.json");

        service.save(originalGame, savePath);

        Game loadedGame = service.load(savePath);

        assertNotNull(loadedGame);
        assertFalse(loadedGame.hasStarted());

        assertEquals(originalGame.getTargetScore(), loadedGame.getTargetScore());

        assertEquals(originalGame.getRoundNumber(), loadedGame.getRoundNumber());

        assertEquals(originalGame.getTeamScoresForSave(), loadedGame.getTeamScoresForSave());

        assertEquals(originalGame.getRandomState(), loadedGame.getRandomState());

        assertEquals(GameSaveMapper.toGameData(originalGame), GameSaveMapper.toGameData(loadedGame));
    }

    /**
     * Проверяет сохранение и загрузку партии
     * во время раунда после выполнения игрового действия.
     */
    @Test
    @DisplayName("Сервис сохраняет и загружает состояние игры во время раунда")
    void shouldSaveAndLoadGameDuringRound() throws IOException {
        Game originalGame = createGame();
        originalGame.startNextRound();

        Round originalRound = originalGame.getCurrentRound();

        // Выполняем действие: берём карту из колоды
        originalRound.drawFromDeck();

        // Выполняем действие: сбрасываем одну карту
        Player currentPlayer = originalRound.getCurrentPlayer();
        originalRound.discardCard(currentPlayer.getHand().get(0));

        GameSaveService service = new GameSaveService();
        Path savePath = tempDir.resolve("during-round.json");

        service.save(originalGame, savePath);

        Game loadedGame = service.load(savePath);

        assertNotNull(loadedGame);
        assertTrue(loadedGame.hasStarted());

        Round loadedRound = loadedGame.getCurrentRound();

        assertNotNull(loadedRound);

        assertEquals(RoundStatus.IN_PROGRESS, loadedRound.getStatus());

        assertEquals(originalRound.getRoundNumber(), loadedRound.getRoundNumber());

        assertEquals(originalRound.getTurnNumber(), loadedRound.getTurnNumber());

        assertEquals(originalRound.getCurrentPlayerIndex(), loadedRound.getCurrentPlayerIndex());

        assertEquals(originalRound.hasDrawnThisTurn(), loadedRound.hasDrawnThisTurn());

        assertEquals(originalRound.getConsecutivePasses(), loadedRound.getConsecutivePasses());

        assertEquals(originalRound.getDeck().getCards(), loadedRound.getDeck().getCards());

        assertEquals(originalRound.getDiscardPile().getCards(), loadedRound.getDiscardPile().getCards());

        assertEquals(originalRound.isDiscardPileFrozen(), loadedRound.isDiscardPileFrozen());

        // Проверяем карты на руках всех игроков
        for (int i = 0; i < originalGame.getPlayers().size(); i++) {
            assertEquals(originalGame.getPlayers().get(i).getHand(), loadedGame.getPlayers().get(i).getHand());
        }

        // Проверяем всё состояние через повторное преобразование в DTO
        assertEquals(GameSaveMapper.toGameData(originalGame), GameSaveMapper.toGameData(loadedGame));
    }

    /**
     * Проверяет, что после загрузки генератор случайных чисел
     * продолжает работу с того же состояния.
     */
    @Test
    @DisplayName("После загрузки генератор случайных чисел продолжает последовательность")
    void shouldRestoreRandomGeneratorSequence() throws IOException {
        Game originalGame = createGame();
        originalGame.startNextRound();

        GameSaveService service = new GameSaveService();
        Path savePath = tempDir.resolve("random.json");

        service.save(originalGame, savePath);

        // Создаём генератор с тем же сохранённым состоянием
        GameRandom expectedRandom = GameRandom.fromState(originalGame.getRandomState());

        int expectedValue = expectedRandom.nextInt();

        Game loadedGame = service.load(savePath);

        // Следующее число после загрузки должно совпасть с числом из генератора, восстановленного вручную
        GameRandom restoredRandom = GameRandom.fromState(loadedGame.getRandomState());

        assertEquals(expectedValue, restoredRandom.nextInt());
    }

    /**
     * Проверяет, что сервис создаёт отсутствующие родительские директории.
     */
    @Test
    @DisplayName("Сервис автоматически создаёт директории для файла сохранения")
    void shouldCreateParentDirectories() throws IOException {
        Game game = createGame();
        GameSaveService service = new GameSaveService();

        Path savePath = tempDir.resolve("saves").resolve("games").resolve("game.json");

        service.save(game, savePath);

        assertTrue(Files.exists(savePath));
        assertNotNull(service.load(savePath));
    }

    /**
     * Проверяет обработку null при преобразовании данных.
     */
    @Test
    @DisplayName("Mapper отклоняет null вместо Game")
    void shouldRejectNullGameInMapper() {
        assertThrows(IllegalArgumentException.class, () -> GameSaveMapper.toGameData(null));
    }

    /**
     * Проверяет обработку null вместо GameData.
     */
    @Test
    @DisplayName("Mapper отклоняет null вместо GameData")
    void shouldRejectNullGameDataInMapper() {
        assertThrows(IllegalArgumentException.class, () -> GameSaveMapper.fromGameData(null));
    }

    /**
     * Проверяет обработку null при сохранении.
     */
    @Test
    @DisplayName("Сервис отклоняет null вместо игры")
    void shouldRejectNullGameWhenSaving() {
        GameSaveService service = new GameSaveService();

        assertThrows(IllegalArgumentException.class, () -> service.save(null, tempDir.resolve("game.json")));
    }

    /**
     * Проверяет обработку null вместо пути при сохранении.
     */
    @Test
    @DisplayName("Сервис отклоняет null вместо пути сохранения")
    void shouldRejectNullPathWhenSaving() {
        GameSaveService service = new GameSaveService();

        assertThrows(IllegalArgumentException.class, () -> service.save(createGame(), null));
    }

    /**
     * Проверяет обработку null вместо пути при загрузке.
     */
    @Test
    @DisplayName("Сервис отклоняет null вместо пути загрузки")
    void shouldRejectNullPathWhenLoading() {
        GameSaveService service = new GameSaveService();

        assertThrows(IllegalArgumentException.class, () -> service.load(null));
    }

    /**
     * Проверяет, что при попытке загрузить отсутствующий файл
     * возникает ошибка ввода-вывода.
     */
    @Test
    @DisplayName("Загрузка отсутствующего файла вызывает IOException")
    void shouldFailWhenSaveFileDoesNotExist() {
        GameSaveService service = new GameSaveService();

        Path missingPath = tempDir.resolve("missing.json");

        assertThrows(IOException.class, () -> service.load(missingPath));
    }

    /**
     * Проверяет, что повреждённый JSON не загружается как игра.
     */
    @Test
    @DisplayName("Загрузка повреждённого JSON вызывает IOException")
    void shouldFailWhenJsonIsInvalid() throws IOException {
        GameSaveService service = new GameSaveService();

        Path invalidPath = tempDir.resolve("invalid.json");

        Files.writeString(invalidPath, "{ invalid json }");

        assertThrows(IOException.class, () -> service.load(invalidPath));
    }
}
