package canasta.simulation;

import canasta.bot.AggressiveStrategy;
import canasta.bot.BotStrategy;
import canasta.bot.ConservativeStrategy;
import canasta.game.Game;
import canasta.model.GameRandom;
import canasta.model.Player;
import canasta.model.Team;
import canasta.persistence.GameSaveMapper;
import canasta.persistence.dto.GameData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.*;

/**
 * Проводит турнир между стратегиями ботов и собирает статистику побед.
 */
public class TournamentSimulator {

    /**
     * Создаёт симулятор турнира.
     */
    public TournamentSimulator() {
    }


    /**
     * Проводит заданное количество партий между осторожной и агрессивной стратегиями параллельно
     * и собирает статистику вместе с состояниями партий.
     *
     * @param gamesCount количество партий турнира
     * @param seed начальное значение для генерации случайных чисел
     * @return статистика результатов турнира
     * @throws IllegalArgumentException если количество партий <= 0
     */
    public TournamentResult simulateTournament(int gamesCount, long seed) {
        if (gamesCount <= 0) {
            throw new IllegalArgumentException("Games count must be positive");
        }

        Random tournamentRandom = new Random(seed);

        List<Long> gameSeeds = new ArrayList<>();

        for (int i = 0; i < gamesCount; i++) {
            gameSeeds.add(tournamentRandom.nextLong());
        }

        List<Callable<SingleGameResult>> tasks = new ArrayList<>();

        // Создаём отдельную задачу для каждой партии турнира
        for (int i = 0; i < gamesCount; i++) {
            final int gameIndex = i;
            final long gameSeed = gameSeeds.get(i);

            tasks.add(() -> simulateSingleGame(gameIndex, gameSeed));
        }

        // Определяем количество потоков для параллельного выполнения партий,
        // кол-во потоков не должно превышать кол-во вычислительных ядер Java
        int threadCount = Math.min(gamesCount, Runtime.getRuntime().availableProcessors());

        long conservativeWins = 0;
        long aggressiveWins = 0;

        List<GameData> games = new ArrayList<>();

        try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {
            // Запускаем все задачи и получаем результаты в порядке их добавления
            List<Future<SingleGameResult>> results = executor.invokeAll(tasks);

            for (Future<SingleGameResult> future : results) {
                SingleGameResult result = future.get();

                games.add(result.gameData());

                if (result.conservativeWon()) {
                    conservativeWins++;
                } else {
                    aggressiveWins++;
                }
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Tournament was interrupted", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException("Tournament game failed", e.getCause());
        }

        // Возвращаем статистику турнира и состояния всех партий
        return new TournamentResult(gamesCount, conservativeWins, aggressiveWins, games);
    }

    /**
     * Проводит одну отдельную партию турнира и преобразует её
     * завершённое состояние в объект GameData.
     *
     * Для каждой партии создаются отдельные игроки, команды, стратегии, симулятор и генератор случайных чисел.
     *
     * Перед запуском партий из начального seed последовательно
     * генерируются отдельные seed для каждой игры, т.е. в начале игры задаем seed для партии для первого раунда и от него начинаем отсчет
     * пока не дойдем до самого последнего раунда в игре.
     * Поэтому результат турнира воспроизводим при одинаковом seed.
     *
     * В нечётных партиях стратегии меняются командами, чтобы каждая стратегия одинаковое количество раз играла за команду A и команду B.
     * В итоге: будем собирать статистику со стратегий, которые находятся в равных условиях, т.е. при 1000 партий:
     * осторожная стратегий сыграет за команду A 500 раз и за команду B 500 раз,
     * агрессивная стратегия сыграет за команду A 500 раз и за команду B 500 раз.
     *
     * @param gameIndex порядковый номер партии
     * @param seed индивидуальный seed партии
     * @return результат партии и её сохранённое состояние
     */
    private SingleGameResult simulateSingleGame(int gameIndex, long seed) {
        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        List<Player> players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        List<Team> teams = List.of(teamA, teamB);

        // Для каждой партии используем собственный генератор случайных чисел
        Game game = new Game(players, teams, new GameRandom(seed));

        BotStrategy conservativeStrategy = new ConservativeStrategy();
        BotStrategy aggressiveStrategy = new AggressiveStrategy();

        BotStrategy strategyA;
        BotStrategy strategyB;


        if (gameIndex % 2 == 0) {
            strategyA = conservativeStrategy;
            strategyB = aggressiveStrategy;
        } else {
            strategyA = aggressiveStrategy;
            strategyB = conservativeStrategy;
        }

        Map<Team, BotStrategy> strategies = Map.of(teamA, strategyA, teamB, strategyB);

        GameSimulator gameSimulator = new GameSimulator();

        Team winningTeam = gameSimulator.simulate(game, strategies);

        boolean conservativeWon = strategies.get(winningTeam) == conservativeStrategy;

        // Преобразуем завершённую игру в DTO для последующего сохранения
        GameData gameData = GameSaveMapper.toGameData(game);

        return new SingleGameResult(gameData, conservativeWon);
    }


    /**
     * Хранит итоговую статистику турнира и состояния всех сыгранных партий.
     *
     * @param gamesCount общее количество партий
     * @param conservativeWins количество побед осторожной стратегии
     * @param aggressiveWins количество побед агрессивной стратегии
     * @param games сохранённые состояния завершённых партий
     */
    public record TournamentResult(int gamesCount, long conservativeWins, long aggressiveWins, List<GameData> games) {
        public TournamentResult {
            games = List.copyOf(games);
        }

        /**
         * Возвращает долю побед осторожной стратегии в процентах.
         *
         * @return процент побед
         */
        public double getConservativeWinRate() {
            return conservativeWins * 100.0 / gamesCount;
        }

        /**
         * Возвращает долю побед агрессивной стратегии в процентах.
         *
         * @return процент побед
         */
        public double getAggressiveWinRate() {
            return aggressiveWins * 100.0 / gamesCount;
        }
    }

    /**
     * Хранит результат одной партии турнира.
     *
     * @param gameData сохранённое состояние завершённой партии
     * @param conservativeWon победила ли осторожная стратегия
     */
    private record SingleGameResult(GameData gameData, boolean conservativeWon) {}
}
