
package canasta.game;

import canasta.event.EventLog;
import canasta.event.EventType;
import canasta.event.GameEvent;
import canasta.model.GameRandom;
import canasta.model.Player;
import canasta.model.Team;
import canasta.replay.ActionLog;
import canasta.replay.GameAction;
import canasta.replay.ReplaySnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Представляет полную партию в Канасту, состоящую из нескольких раундов.
 *
 * В отличие от класса Round, который отвечает за механику одного раунда,
 * класс Game управляет всей партией: создаёт раунды, хранит суммарные очки
 * команд и определяет победителя партии.
 *
 * Для начала нового раунда используется один и тот же генератор случайных
 * чисел. Благодаря этому при одинаковом начальном seed и одинаковых действиях
 * игроков последовательность перемешивания колод будет воспроизводимой.
 */
public class Game {
    private static final int DEFAULT_TARGET_SCORE = 5000;

    private final List<Player> players;
    private final List<Team> teams;

    private Team winningTeam;

    private final Random random;

    private final int targetScore;
    private final ScoreBoard <Team> scoreBoard;

    private Round currentRound;

    private boolean currentRoundResultsApplied;

    private final EventLog eventLog;
    private final ActionLog actionLog;

    private int roundNumber;

    private boolean currentRoundEventsApplied;

    /**
     * Создаёт новую партию с заданными игроками, командами, енератором случайных чисел
     * и заданным по дефолту количеством очков, которые надо набрать.
     *
     * Для победы в партии команда должна набрать не менее DEFAULT_TARGET_SCORE очков.
     *
     * @param players четыре игрока в порядке: Север, Восток, Юг, Запад
     * @param teams две команды: первая — Север и Юг, вторая — Восток и Запад
     * @param random генератор случайных чисел для создания колод
     * @throws IllegalArgumentException если параметры равны null,
     * количество игроков или команд неверное,
     * игроки или команды повторяются,
     * состав команд не соответствует
     * расположению игроков за столом
     */
    public Game(List<Player> players, List<Team> teams, Random random) {
        this(players, teams, random, DEFAULT_TARGET_SCORE);
    }

    /**
     * Создаёт новую партию с заданными игроками, командами, генератором
     * случайных чисел и заданным вручную количеством очков, которые надо набрать.
     *
     * Начальный счёт каждой команды равен нулю. Первый раунд автоматически
     * не запускается: для этого необходимо вызвать startNextRound()
     *
     * @param players четыре игрока в порядке: Север, Восток, Юг, Запад
     * @param teams две команды: первая — Север и Юг, вторая — Восток и Запад
     * @param random генератор случайных чисел для создания колод
     * @param targetScore количество очков, необходимое для победы
     * @throws IllegalArgumentException если параметры равны null,
     * количество игроков или команд неверное,
     * игроки или команды повторяются,
     * состав команд некорректен
     * или targetScore не положительный
     */
    public Game(List<Player> players, List<Team> teams, Random random, int targetScore) {
        this(players, teams, random, targetScore, new ActionLog());
    }

    /**
     * Создаёт партию с общим журналом действий.
     *
     * @param players четыре игрока в порядке: Север, Восток, Юг, Запад
     * @param teams две команды
     * @param random генератор случайных чисел
     * @param targetScore количество очков, необходимое для победы
     * @param actionLog общий журнал действий партии
     * @throws IllegalArgumentException если один из обязательных аргументов некорректен
     */
    public Game(List<Player> players, List<Team> teams, Random random, int targetScore, ActionLog actionLog) {
        if (players == null || players.size() != 4) {
            throw new IllegalArgumentException("A game must have exactly four players");
        }

        if (teams == null || teams.size() != 2) {
            throw new IllegalArgumentException("A game must have exactly two teams");
        }

        if (random == null) {
            throw new IllegalArgumentException("Random cannot be null");
        }

        if (targetScore <= 0) {
            throw new IllegalArgumentException("Target score must be positive");
        }

        if (actionLog == null) {
            throw new IllegalArgumentException("Action log cannot be null");
        }

        if (players.stream().anyMatch(player -> player == null)) {
            throw new IllegalArgumentException("Players cannot contain null");
        }

        if (players.stream().distinct().count() != 4) {
            throw new IllegalArgumentException("Players must be unique");
        }

        if (teams.stream().anyMatch(team -> team == null)) {
            throw new IllegalArgumentException("Teams cannot contain null");
        }

        if (teams.get(0).equals(teams.get(1))) {
            throw new IllegalArgumentException("Teams must be different");
        }

        boolean firstTeamIsCorrect = teams.get(0).getPlayers().contains(players.get(0)) && teams.get(0).getPlayers().contains(players.get(2));
        boolean secondTeamIsCorrect = teams.get(1).getPlayers().contains(players.get(1)) && teams.get(1).getPlayers().contains(players.get(3));

        if (!firstTeamIsCorrect || !secondTeamIsCorrect) {
            throw new IllegalArgumentException("Players must be seated in the correct teams");
        }

        this.players = List.copyOf(players);
        this.teams = List.copyOf(teams);
        this.random = random;
        this.targetScore = targetScore;

        this.scoreBoard = new ScoreBoard<>(teams);

        this.currentRound = null;
        this.currentRoundResultsApplied = false;

        this.eventLog = new EventLog();
        this.actionLog = actionLog;

        // Фиксируем исходное состояние до раздачи карт, чтобы журнал можно было повторить с начала
        if (random instanceof GameRandom gameRandom) {
            List<ReplaySnapshot.PlayerState> initialPlayers = this.players.stream().map(player -> new ReplaySnapshot.PlayerState(player.getId(), player.getName(), player.getHand().stream().map(card -> new ReplaySnapshot.CardState(card.getId(), card.getRank(), card.getSuit(), card.getJokerColor())).toList())).toList();
            List<ReplaySnapshot.TeamState> initialTeams = this.teams.stream().map(team -> new ReplaySnapshot.TeamState(team.getId(), team.getPlayers().stream().map(Player::getId).toList())).toList();

            this.actionLog.setInitialSnapshotIfAbsent(new ReplaySnapshot(initialPlayers, initialTeams, targetScore, gameRandom.getState()));
        }

        this.roundNumber = 0;

        this.currentRoundEventsApplied = false;
    }

    /**
     * Запускает следующий раунд партии.
     *
     * Если предыдущий раунд уже завершён, его результаты сначала
     * добавляются к общему счёту команд. Затем создаётся новый объект Round
     * с актуальными суммарными очками и запускается его раздача.
     *
     * Для всех раундов используется один и тот же генератор random.
     * Поэтому случайные числа не начинают генерироваться заново с одного
     * и того же seed при каждом раунде. Это обеспечивает разные раздачи карт в раундах,
     * т.к. у каждого раунда при разных seed карты будут по-разному мешаться.
     * А при одном и том же seed раунды будут воспроизводимы, карты будут перемешиваться одинаково,
     * следовательно и партии будут воспроизводимы.
     *
     * @throws IllegalStateException если предыдущий раунд ещё продолжается
     * или партия уже завершена
     */
    public void startNextRound() {
        if (currentRound != null) {
            RoundStatus status = currentRound.getStatus();

            if (status == RoundStatus.NOT_STARTED || status == RoundStatus.IN_PROGRESS) {
                throw new IllegalStateException("The current round has not finished");
            }

            applyCurrentRoundResults();
        }

        if (isFinished()) {
            throw new IllegalStateException("The game has already finished");
        }

        roundNumber++;
        currentRound = new Round(players, teams, scoreBoard.getScores(), random, actionLog);
        currentRound.setRoundNumber(roundNumber);

        currentRoundResultsApplied = false;
        currentRoundEventsApplied = false;
        currentRound.start();
    }

    /**
     * Добавляет результаты завершённого раунда к общему счёту партии.
     *
     * Результаты берутся из Round. Сам класс Game не пересчитывает очки за карты, комбинации или канасты,
     * т.к. эта ответственность уже реализована в механике раунда.
     *
     * Метод вызывается только после завершения раунда. Флаг
     * currentRoundResultsApplied защищает от повторного начисления
     * одних и тех же очков.
     *
     * @throws IllegalStateException если текущий раунд отсутствует
     * или ещё не завершён
     */
    private void applyCurrentRoundResults() {
        if (currentRound == null) {
            throw new IllegalStateException("There is no current round");
        }

        RoundStatus status = currentRound.getStatus();

        if (status != RoundStatus.FINISHED && status != RoundStatus.DEAD_HAND) {
            throw new IllegalStateException("The current round has not finished");
        }

        if (currentRoundResultsApplied) {
            return;
        }

        Map<Team, Integer> roundResults = currentRound.getRoundResults();

        for (Team team : teams) {
            int roundScore = roundResults.get(team);
            scoreBoard.addPoints(team, roundScore);
        }

        currentRoundResultsApplied = true;
        applyCurrentRoundEvents();
    }

    /**
     * Переносит события завершённого раунда в общий журнал партии.
     * Каждое событие добавляется только один раз.
     */
    private void applyCurrentRoundEvents() {
        if (currentRound == null || currentRoundEventsApplied) {
            return;
        }

        for (GameEvent event : currentRound.getEvents()) {
            eventLog.add(event);
        }

        currentRoundEventsApplied = true;
    }

    /**
     * Возвращает все события партии в порядке их возникновения.
     * События текущего раунда также включаются, даже если раунд ещё не завершён.
     *
     * @return неизменяемый список событий всей партии
     */
    public List<GameEvent> getEvents() {
        List<GameEvent> allEvents = new ArrayList<>(eventLog.getEvents());

        if (currentRound != null && !currentRoundEventsApplied) {
            allEvents.addAll(currentRound.getEvents());
        }

        return List.copyOf(allEvents);
    }

    /**
     * Возвращает список игроков партии.
     *
     * @return неизменяемый список игроков в порядке их расположения за столом
     */
    public List<Player> getPlayers() {
        return List.copyOf(players);
    }

    /**
     * Возвращает список команд партии.
     *
     * @return неизменяемый список двух команд
     */
    public List<Team> getTeams() {
        return List.copyOf(teams);
    }

    /**
     * Возвращает текущий раунд.

     *
     * @return текущий раунд
     * @throws IllegalStateException если ни один раунд ещё не был запущен
     */
    public Round getCurrentRound() {
        if (currentRound == null) {
            throw new IllegalStateException("The game has not started yet");
        }

        return currentRound;
    }

    /**
     * Возвращает суммарные очки команд за завершённые раунды.
     *
     * Если текущий раунд уже завершён, его результаты предварительно
     * добавляются к общему счёту. Если раунд ещё продолжается, его
     * промежуточные очки не учитываются.
     *
     * @return неизменяемая копия таблицы очков команд
     */
    public Map<Team, Integer> getTeamScores() {
        if (currentRound != null && (currentRound.getStatus() == RoundStatus.FINISHED || currentRound.getStatus() == RoundStatus.DEAD_HAND)) {
            applyCurrentRoundResults();
        }

        return scoreBoard.getScores();
    }

    /**
     * Проверяет, завершилась ли партия.
     *
     * Партия завершается сразу после того, как одна из команд
     * достигает или превышает целевое количество очков.
     *
     * Победитель фиксируется только один раз. Поэтому последующие
     * изменения счёта не могут изменить результат партии.
     *
     * @return true, если партия завершена; false в противном случае
     */
    public boolean isFinished() {
        if (winningTeam != null) {
            return true;
        }

        if (currentRound != null && (currentRound.getStatus() == RoundStatus.FINISHED || currentRound.getStatus() == RoundStatus.DEAD_HAND)) {
            applyCurrentRoundResults();
        }

        for (Team team : teams) {
            if (scoreBoard.getScore(team) >= targetScore) {
                winningTeam = team;
                eventLog.add(new GameEvent(
                        EventType.GAME_FINISHED,
                        roundNumber,
                        0,
                        null,
                        team.getId(),
                        List.of(),
                        null,
                        scoreBoard.getScore(team),
                        "Партия завершена: команда достигла целевого количества очков"
                ));
                return true;
            }
        }

        return false;
    }

    /**
     * Возвращает команду, первой достигшую целевого количества очков.
     *
     * Победитель определяется в момент завершения партии и сохраняется.
     * Последующее изменение счёта других команд не влияет на результат.
     *
     * @return команда-победитель или null, если партия ещё не завершена
     */
    public Team getWinningTeam() {
        if (!isFinished()) {
            return null;
        }

        return winningTeam;
    }

    /**
     * Возвращает целевое количество очков для победы в партии.
     *
     * @return количество очков, необходимое для победы
     */
    public int getTargetScore() {
        return targetScore;
    }

    /**
     * Проверяет, был ли запущен хотя бы один раунд.
     *
     * @return true, если текущий раунд существует
     */
    public boolean hasStarted() {
        return currentRound != null;
    }

    /**
     * Возвращает состояние применения результатов текущего раунда.
     */
    public boolean isCurrentRoundResultsApplied() {
        return currentRoundResultsApplied;
    }

    /**
     * Возвращает состояние переноса событий текущего раунда.
     */
    public boolean isCurrentRoundEventsApplied() {
        return currentRoundEventsApplied;
    }

    /**
     * Возвращает номер текущего раунда.
     */
    public int getRoundNumber() {
        return roundNumber;
    }

    /**
     * Возвращает сохранённое состояние генератора случайных чисел.
     */
    public long getRandomState() {
        if (!(random instanceof canasta.model.GameRandom gameRandom)) {
            throw new IllegalStateException("Game must use GameRandom to save its random state");
        }

        return gameRandom.getState();
    }

    /**
     * Возвращает очки команд без изменения состояния партии.
     */
    public Map<Integer, Integer> getTeamScoresForSave() {
        Map<Integer, Integer> result = new java.util.HashMap<>();

        for (Team team : teams) {
            result.put(team.getId(), scoreBoard.getScore(team));
        }

        return Map.copyOf(result);
    }

    /**
     * Возвращает уже зафиксированную команду-победителя без изменения состояния партии.
     *
     * @return команда-победитель или null
     */
    public Team getWinningTeamForSave() {
        return winningTeam;
    }

    /**
     * Возвращает события, записанные непосредственно в журнал партии, без событий текущего раунда.
     * Возвращает только события из Game.eventLog, без событий раунда.
     *
     * getEvents() объединяет события всей партии и текущего раунда.
     * Если сохранять их вместе, при загрузке можно получить дубликаты.
     *
     * Если вместо getStoredEvents() использовать Game.getEvents(), то события текущего раунда попадут в GameData.events,
     * а затем ещё раз в RoundData.events. После загрузки получим дубликаты.
     *
     * @return неизменяемый список событий партии
     */
    public List<GameEvent> getStoredEvents() {
        return eventLog.getEvents();
    }


    /**
     * Восстанавливает партию из сохранённого состояния.
     *
     * Принимает уже восстановленный Round и восстанавливает по каждому раунду целую партию.
     *
     * @param players игроки партии
     * @param teams команды партии
     * @param random генератор случайных чисел с восстановленным состоянием
     * @param targetScore целевое количество очков
     * @param teamScores сохранённые очки команд по их идентификаторам
     * @param winningTeamId идентификатор команды-победителя или null
     * @param currentRound текущий раунд или null, если он ещё не запускался
     * @param currentRoundResultsApplied признак применения результатов раунда
     * @param currentRoundEventsApplied признак переноса событий раунда
     * @param roundNumber номер текущего раунда
     * @param events события журнала партии
     * @return восстановленная партия
     */
    public static Game restore(
            List<Player> players,
            List<Team> teams,
            GameRandom random,
            int targetScore,
            Map<Integer, Integer> teamScores,
            Integer winningTeamId,
            Round currentRound,
            boolean currentRoundResultsApplied,
            boolean currentRoundEventsApplied,
            int roundNumber,
            List<GameEvent> events
    ) {
        return restore(players, teams, random, targetScore, teamScores, winningTeamId, currentRound, currentRoundResultsApplied, currentRoundEventsApplied, roundNumber, events, new ActionLog());
    }

    /**
     * Восстанавливает партию вместе с общим журналом действий.
     *
     * @param actionLog журнал действий партии
     * @return восстановленная партия
     */
    public static Game restore(
            List<Player> players,
            List<Team> teams,
            GameRandom random,
            int targetScore,
            Map<Integer, Integer> teamScores,
            Integer winningTeamId,
            Round currentRound,
            boolean currentRoundResultsApplied,
            boolean currentRoundEventsApplied,
            int roundNumber,
            List<GameEvent> events,
            ActionLog actionLog
    ) {
        if (teamScores == null || events == null || actionLog == null) {
            throw new IllegalArgumentException("Saved collections cannot be null");
        }

        if (roundNumber < 0) {
            throw new IllegalArgumentException("Round number cannot be negative");
        }

        if (currentRound == null && (roundNumber != 0 || currentRoundResultsApplied || currentRoundEventsApplied)) {
            throw new IllegalArgumentException("Invalid state without current round");
        }

        if (currentRound != null && roundNumber != currentRound.getRoundNumber()) {
            throw new IllegalArgumentException("Game and round numbers do not match");
        }

        Game game = new Game(players, teams, random, targetScore, actionLog);

        if (teamScores.size() != teams.size()) {
            throw new IllegalArgumentException("Invalid team scores");
        }

        for (Team team : teams) {
            Integer score = teamScores.get(team.getId());

            if (score == null) {
                throw new IllegalArgumentException("Missing score for team " + team.getId());
            }

            game.scoreBoard.addPoints(team, score);
        }

        if (winningTeamId != null) {
            Team restoredWinner = teams.stream().filter(team -> team.getId() == winningTeamId).findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown winning team"));

            game.winningTeam = restoredWinner;
        }

        game.currentRound = currentRound;
        game.currentRoundResultsApplied = currentRoundResultsApplied;
        game.currentRoundEventsApplied = currentRoundEventsApplied;
        game.roundNumber = roundNumber;

        for (GameEvent event : events) {
            game.eventLog.add(event);
        }

        return game;
    }

    /**
     * Добавляет выполненное игровое действие в журнал действий партии.
     *
     * @param action действие, которое необходимо записать в журнал
     */
    public void recordAction(GameAction action) {
        actionLog.add(action);
    }

    /**
     * Возвращает неизменяемый список всех действий, записанных в журнале партии.
     *
     * @return список выполненных игровых действий
     */
    public List<GameAction> getActions() {
        return actionLog.getActions();
    }

    /**
     * Возвращает исходное состояние партии, сохранённое для воспроизведения.
     *
     * @return исходный снимок или null, если партия создана не с GameRandom
     */
    public ReplaySnapshot getReplaySnapshot() {
        return actionLog.getInitialSnapshot();
    }

}
