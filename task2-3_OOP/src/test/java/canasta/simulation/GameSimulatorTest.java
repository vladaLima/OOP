package canasta.simulation;

import canasta.bot.AggressiveStrategy;
import canasta.bot.BotStrategy;
import canasta.bot.ConservativeStrategy;
import canasta.game.Game;
import canasta.model.Player;
import canasta.model.Team;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GameSimulatorTest {
    @Test
    @DisplayName("Симулятор автоматически проводит партию и определяет победителя")
    void shouldSimulateCompleteGame() {
        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        List<Player> players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        List<Team> teams = List.of(teamA, teamB);

        Game game = new Game(players, teams, new Random(15), 5000);

        Map<Team, BotStrategy> strategies = Map.of(teamA, new ConservativeStrategy(), teamB, new AggressiveStrategy());

        GameSimulator simulator = new GameSimulator();

        Team winner = simulator.simulate(game, strategies);

        assertTrue(game.isFinished());
        assertNotNull(winner);
        assertTrue(teams.contains(winner));
        assertEquals(winner, game.getWinningTeam());
        assertTrue(game.getTeamScores().get(winner) >= game.getTargetScore());
    }
}
