package canasta.persistence.dto;

import canasta.event.GameEvent;
import canasta.replay.GameAction;
import canasta.replay.ReplaySnapshot;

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

        List<GameEvent> events,
        List<GameAction> actions,
        ReplaySnapshot replaySnapshot
) {
    public GameData {
        players = List.copyOf(players);
        teams = List.copyOf(teams);
        teamScores = Map.copyOf(teamScores);
        events = events == null ? List.of() : List.copyOf(events);
        actions = actions == null ? List.of() : List.copyOf(actions);
    }
}
