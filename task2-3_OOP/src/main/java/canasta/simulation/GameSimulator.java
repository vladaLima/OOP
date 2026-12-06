
package canasta.simulation;

import canasta.bot.BotStrategy;
import canasta.bot.BotTurnExecutor;
import canasta.bot.MeldCandidateGenerator;
import canasta.game.Game;
import canasta.game.Round;
import canasta.game.RoundStatus;
import canasta.model.Player;
import canasta.model.Team;

import java.util.Map;

/**
 * Проводит полную партию Канасты автоматически, с помощью ботов,
 * используя заданные стратегии для каждой команды.
 */
public class GameSimulator {
    private final BotTurnExecutor botTurnExecutor;
    private final MeldCandidateGenerator meldGenerator;

    /**
     * Создаёт симулятор партии.
     */
    public GameSimulator() {
        this.botTurnExecutor = new BotTurnExecutor();
        this.meldGenerator = new MeldCandidateGenerator();
    }

    /**
     * Проводит полную партию с использованием стратегий команд.
     *
     * @param game партия для симуляции
     * @param strategies стратегии, назначенные командам
     * @return команда-победитель
     * @throws IllegalArgumentException если аргументы равны null
     * или для какой-либо команды не задана стратегия
     */
    public Team simulate(Game game, Map<Team, BotStrategy> strategies) {
        if (game == null || strategies == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }

        for (Team team : game.getTeams()) {
            if (strategies.get(team) == null) {
                throw new IllegalArgumentException("Every team must have a bot strategy");
            }
        }

        if (!game.hasStarted()) {
            game.startNextRound();
        }

        while (!game.isFinished()) {
            Round round = game.getCurrentRound();

            if (round.getStatus() == RoundStatus.FINISHED || round.getStatus() == RoundStatus.DEAD_HAND) {
                game.startNextRound();

                continue;
            }

            Player currentPlayer = round.getCurrentPlayer();

            Team currentTeam = game.getTeams().stream().filter(team -> team.getPlayers().contains(currentPlayer)).findFirst().orElseThrow(() -> new IllegalStateException("Current player does not belong to any team"));

            BotStrategy strategy = strategies.get(currentTeam);

            botTurnExecutor.executeTurn(round, strategy, currentTeam, meldGenerator);
        }

        return game.getWinningTeam();
    }
}
