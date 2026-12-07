package canasta.persistence.dto;

import java.util.List;

/**
 * Данные завершённого турнира для сохранения в JSON.
 *
 * @param games состояния всех партий турнира
 * @param gamesCount общее количество партий
 * @param seed начальный seed турнира
 * @param conservativeWins количество побед осторожной стратегии
 * @param aggressiveWins количество побед агрессивной стратегии
 * @param conservativeWinRate доля побед осторожной стратегии
 * @param aggressiveWinRate доля побед агрессивной стратегии
 */
public record TournamentData(List<GameData> games, int gamesCount, long seed, long conservativeWins, long aggressiveWins, double conservativeWinRate, double aggressiveWinRate) {
    public TournamentData {
        games = List.copyOf(games);
    }
}