package canasta.persistence.dto;

import canasta.event.GameEvent;

import java.util.List;
import java.util.Map;

/**
 * Полные данные партии для сохранения и загрузки.
 */
public record GameData(
        List<PlayerData> players,
        List<TeamData> teams,

        int targetScore,
        int roundNumber,

        Map<Integer, Integer> teamScores,
        Integer winningTeamId,

        boolean currentRoundResultsApplied,
        boolean currentRoundEventsApplied,

        long randomState,

        RoundData currentRound,

        List<GameEvent> events
) {
    public GameData {
        players = List.copyOf(players);
        teams = List.copyOf(teams);
        teamScores = Map.copyOf(teamScores);
        events = List.copyOf(events);
    }
}
