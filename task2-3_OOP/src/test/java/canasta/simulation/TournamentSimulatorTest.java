package canasta.simulation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TournamentSimulatorTest {
    @Test
    @DisplayName("Турнир проводит 10 партий и возвращает корректную статистику")
    void shouldSimulateTournamentAndReturnStatistics() {
        TournamentSimulator simulator = new TournamentSimulator();

        int gamesCount = 10;

        TournamentSimulator.TournamentResult result = simulator.simulateTournament(gamesCount, 15);

        assertNotNull(result);

        // Общее кол-во партий
        assertEquals(gamesCount, result.gamesCount());

        // Проверяем, что каждая партия имеет победителя
        assertEquals(gamesCount, result.conservativeWins() + result.aggressiveWins());

        assertTrue(result.conservativeWins() >= 0);
        assertTrue(result.aggressiveWins() >= 0);

        // Проверяем, что проценты находятся в допустимом диапазоне
        assertTrue(result.getConservativeWinRate() >= 0);
        assertTrue(result.getConservativeWinRate() <= 100);

        assertTrue(result.getAggressiveWinRate() >= 0);
        assertTrue(result.getAggressiveWinRate() <= 100);

        // Проверяем, что сумма процентов побед равна 100%
        assertEquals(100.0, result.getConservativeWinRate() + result.getAggressiveWinRate(), 0.001);
    }

    @Test
    @DisplayName("Выбрасывает исключение при нулевом количестве партий")
    void shouldThrowExceptionWhenGamesCountIsZero() {
        TournamentSimulator simulator = new TournamentSimulator();

        assertThrows(IllegalArgumentException.class, () -> simulator.simulateTournament(0, 15));
    }

    @Test
    @DisplayName("Выбрасывает исключение при отрицательном количестве партий")
    void shouldThrowExceptionWhenGamesCountIsNegative() {
        TournamentSimulator simulator = new TournamentSimulator();

        assertThrows(IllegalArgumentException.class, () -> simulator.simulateTournament(-1, 15));
    }

    @Test
    @DisplayName("Турнир из 1000 партий возвращает корректную статистику")
    void shouldSimulateTournamentOf1000Games() {
        TournamentSimulator simulator = new TournamentSimulator();

        TournamentSimulator.TournamentResult result = simulator.simulateTournament(1000, 15);

        assertEquals(1000, result.gamesCount());
        assertEquals(1000, result.conservativeWins() + result.aggressiveWins());
        assertEquals(100.0, result.getConservativeWinRate() + result.getAggressiveWinRate(), 0.001);
    }
}
