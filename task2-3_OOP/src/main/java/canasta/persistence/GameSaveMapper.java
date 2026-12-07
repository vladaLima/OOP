package canasta.persistence;

import canasta.game.Game;
import canasta.game.Round;
import canasta.model.Card;
import canasta.model.Deck;
import canasta.model.DiscardPile;
import canasta.model.GameRandom;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Team;
import canasta.replay.ActionLog;
import canasta.replay.GameAction;
import canasta.persistence.dto.CardData;
import canasta.persistence.dto.DeckData;
import canasta.persistence.dto.DiscardPileData;
import canasta.persistence.dto.GameData;
import canasta.persistence.dto.MeldData;
import canasta.persistence.dto.PlayerData;
import canasta.persistence.dto.RoundData;
import canasta.persistence.dto.TeamData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Преобразует игровые объекты в DTO и восстанавливает игру из DTO.
 * Используется для подготовки состояния партии к сохранению
 * и обратного восстановления партии из сохранённых данных.
 */
public class GameSaveMapper {

    /**
     * Приватный конструктор, запрещающий создание экземпляров класса,
     * т.к. не требуется создавать объект этого класса.
     * Все методы данного класса являются статическими.
     */
    private GameSaveMapper() {
    }

    /**
     * Преобразует текущую партию в объект GameData для последующего сохранения.
     * Сохраняет игроков, команды, очки, состояние генератора случайных чисел,
     * события партии и данные текущего раунда, если он уже начался.
     *
     * @param game игровая партия, которую необходимо преобразовать
     * @return объект GameData с данными партии
     * @throws IllegalArgumentException если передана null вместо партии
     */
    public static GameData toGameData(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("Game cannot be null");
        }

        List<PlayerData> players = game.getPlayers().stream().map(player -> new PlayerData(player.getId(), player.getName(), toCardDataList(player.getHand()))).toList();

        List<TeamData> teams = game.getTeams().stream().map(team -> new TeamData(team.getId(), team.getPlayers().stream().map(Player::getId).toList())).toList();

        Team winner = game.getWinningTeamForSave();

        RoundData roundData = game.hasStarted() ? toRoundData(game.getCurrentRound()) : null;

        return new GameData(
                players,
                teams,
                game.getTargetScore(),
                game.getRoundNumber(),
                game.getTeamScoresForSave(),
                winner == null ? null : winner.getId(),
                game.isCurrentRoundResultsApplied(),
                game.isCurrentRoundEventsApplied(),
                game.getRandomState(),
                roundData,
                game.getStoredEvents(),
                game.getActions(),
                game.getReplaySnapshot()
        );
    }

    /**
     * Восстанавливает игровую партию из объекта GameData.
     * Сначала создаёт игроков и команды, затем восстанавливает текущий раунд
     * и генератор случайных чисел, после чего собирает объект Game.
     *
     * @param data сохранённые данные партии
     * @return восстановленная игровая партия
     * @throws IllegalArgumentException если переданы некорректные данные
     *  или null вместо GameData
     */
    public static Game fromGameData(GameData data) {
        if (data == null) {
            throw new IllegalArgumentException("Game data cannot be null");
        }

        Map<Integer, Player> playersById = new HashMap<>();
        List<Player> players = new ArrayList<>();

        for (PlayerData playerData : data.players()) {
            List<Card> hand = toCards(playerData.hand());

            Player player = Player.restore(playerData.id(), playerData.name(), hand);

            if (playersById.put(player.getId(), player) != null) {
                throw new IllegalArgumentException("Duplicate player id");
            }

            players.add(player);
        }

        Map<Integer, Team> teamsById = new HashMap<>();
        List<Team> teams = new ArrayList<>();

        for (TeamData teamData : data.teams()) {
            List<Player> teamPlayers = teamData.playerIds().stream().map(id -> findPlayer(playersById, id)).toList();

            Team team = new Team(teamData.id(), teamPlayers);

            if (teamsById.put(team.getId(), team) != null) {
                throw new IllegalArgumentException("Duplicate team id");
            }

            teams.add(team);
        }

        ActionLog actionLog = new ActionLog(data.replaySnapshot());
        for (GameAction action : data.actions()) {
            actionLog.add(action);
        }

        Round currentRound = data.currentRound() == null ? null : fromRoundData(data.currentRound(), players, teams, playersById, teamsById, actionLog);

        GameRandom random = GameRandom.fromState(data.randomState());

        return Game.restore(
                players,
                teams,
                random,
                data.targetScore(),
                data.teamScores(),
                data.winningTeamId(),
                currentRound,
                data.currentRoundResultsApplied(),
                data.currentRoundEventsApplied(),
                data.roundNumber(),
                data.events(),
                actionLog
        );
    }

    /**
     * Преобразует текущий раунд в объект RoundData.
     * Сохраняет колоду, стопку сброса, комбинации, красные тройки,
     * результаты раунда, состояние хода и события раунда.
     *
     * @param round раунд, который необходимо преобразовать
     * @return объект RoundData с данными раунда
     */
    private static RoundData toRoundData(Round round) {
        Map<Integer, List<CardData>> redThrees = new HashMap<>();

        round.getRedThrees().forEach((player, cards) -> redThrees.put(player.getId(), toCardDataList(cards)));

        Map<Integer, List<MeldData>> melds = new HashMap<>();

        round.getAllMelds().forEach((team, teamMelds) -> melds.put(team.getId(), teamMelds.stream().map(GameSaveMapper::toMeldData).toList()));

        Map<Integer, Integer> roundResults = new HashMap<>();

        round.getRoundResultsForSave().forEach((team, score) -> roundResults.put(team.getId(), score));

        Map<Integer, Integer> teamScoresAtStart = new HashMap<>();

        round.getTeamScoresAtStart().forEach((team, score) -> teamScoresAtStart.put(team.getId(), score));

        List<Integer> teamsWithInitialMeld = round.getTeamsWithInitialMeld().stream().map(Team::getId).toList();

        DeckData deckData = new DeckData(toCardDataList(round.getDeck().getCards()));

        DiscardPileData discardPileData = new DiscardPileData(toCardDataList(round.getDiscardPile().getCards()), round.getDiscardPile().isFrozen());

        return new RoundData(
                round.getRoundNumber(),
                round.getTurnNumber(),
                round.getConsecutivePasses(),
                round.getCurrentPlayerIndex(),
                round.getStatus(),
                round.hasDrawnThisTurn(),
                deckData,
                discardPileData,
                redThrees,
                melds,
                roundResults,
                teamScoresAtStart,
                teamsWithInitialMeld,
                round.getEvents()
        );
    }

    /**
     * Восстанавливает раунд из сохранённого объекта RoundData.
     * Преобразует сохранённые карты, комбинации и идентификаторы игроков и команд обратно в игровые объекты.
     *
     * @param data сохранённые данные раунда
     * @param players список восстановленных игроков
     * @param teams список восстановленных команд
     * @param playersById соответствие идентификаторов игроков и объектов Player
     * @param teamsById соответствие идентификаторов команд и объектов Team
     * @return восстановленный объект Round
     */
    private static Round fromRoundData(RoundData data, List<Player> players, List<Team> teams, Map<Integer, Player> playersById, Map<Integer, Team> teamsById, ActionLog actionLog) {
        Deck deck = new Deck(toCards(data.deck().cards()));

        DiscardPile discardPile = DiscardPile.restore(toCards(data.discardPile().cards()), data.discardPile().frozen());

        Map<Player, List<Card>> redThrees = new HashMap<>();

        data.redThrees().forEach((playerId, cards) -> redThrees.put(findPlayer(playersById, playerId), toCards(cards)));

        Map<Team, List<Meld>> melds = new HashMap<>();

        data.melds().forEach((teamId, meldDataList) -> melds.put(findTeam(teamsById, teamId), meldDataList.stream().map(GameSaveMapper::fromMeldData).toList()));

        Map<Team, Integer> roundResults = mapTeamScores(data.roundResults(), teamsById);

        Map<Team, Integer> teamScoresAtStart = mapTeamScores(data.teamScoresAtStart(), teamsById);

        Set<Team> teamsWithInitialMeld = data.teamsWithInitialMeld().stream().map(id -> findTeam(teamsById, id)).collect(Collectors.toSet());

        return Round.restore(
                players,
                teams,
                teamScoresAtStart,
                deck,
                discardPile,
                redThrees,
                melds,
                data.hasDrawnThisTurn(),
                roundResults,
                teamsWithInitialMeld,
                data.roundNumber(),
                data.turnNumber(),
                data.consecutivePasses(),
                data.currentPlayerIndex(),
                data.status(),
                data.events(),
                actionLog
        );
    }

    /**
     * Преобразует игровую комбинацию Meld в DTO MeldData.
     * Сохраняет ранг комбинации и входящие в неё карты.
     *
     * @param meld игровая комбинация карт
     * @return DTO с данными комбинации
     */
    private static MeldData toMeldData(Meld meld) {
        return new MeldData(meld.getRank(), toCardDataList(meld.getCards()));
    }

    /**
     * Восстанавливает игровую комбинацию Meld из DTO MeldData.
     *
     * @param data сохранённые данные комбинации
     * @return восстановленная комбинация карт
     */
    private static Meld fromMeldData(MeldData data) {
        return new Meld(data.rank(), toCards(data.cards()));
    }

    /**
     * Преобразует список игровых карт в список DTO CardData.
     *
     * @param cards список игровых карт
     * @return список DTO с данными карт
     */
    private static List<CardData> toCardDataList(List<Card> cards) {
        return cards.stream().map(GameSaveMapper::toCardData).toList();
    }

    /**
     * Преобразует одну игровую карту в DTO CardData.
     * Сохраняет идентификатор, ранг, масть и цвет джокера.
     *
     * @param card игровая карта
     * @return DTO с данными карты
     */
    private static CardData toCardData(Card card) {
        return new CardData(card.getId(), card.getRank(), card.getSuit(), card.getJokerColor());
    }

    /**
     * Преобразует список DTO CardData в список игровых карт.
     *
     * @param cards список DTO с данными карт
     * @return список восстановленных игровых карт
     */
    private static List<Card> toCards(List<CardData> cards) {
        return cards.stream().map(GameSaveMapper::fromCardData).toList();
    }

    /**
     * Восстанавливает игровую карту из DTO CardData.
     *
     * @param data сохранённые данные карты
     * @return восстановленная игровая карта
     */
    private static Card fromCardData(CardData data) {
        return new Card(data.id(), data.rank(), data.suit(), data.jokerColor());
    }

    /**
     * Находит восстановленного игрока по его идентификатору.
     *
     * @param playersById карта соответствия идентификаторов и игроков
     * @param playerId идентификатор искомого игрока
     * @return найденный игрок
     * @throws IllegalArgumentException если игрок с таким идентификатором отсутствует
     */
    private static Player findPlayer(Map<Integer, Player> playersById, int playerId) {
        Player player = playersById.get(playerId);

        if (player == null) {
            throw new IllegalArgumentException("Unknown player id: " + playerId);
        }

        return player;
    }

    /**
     * Находит восстановленную команду по её идентификатору.
     *
     * @param teamsById карта соответствия идентификаторов и команд
     * @param teamId идентификатор искомой команды
     * @return найденная команда
     * @throws IllegalArgumentException если команда с таким идентификатором отсутствует
     */
    private static Team findTeam(Map<Integer, Team> teamsById, int teamId) {
        Team team = teamsById.get(teamId);

        if (team == null) {
            throw new IllegalArgumentException("Unknown team id: " + teamId);
        }

        return team;
    }

    /**
     * Преобразует словарь очков команд, индексированную по ID,
     * в словарь, где ключами являются игровые объекты Team.
     *
     * @param scores очки команд, сохранённые по идентификаторам
     * @param teamsById карта соответствия идентификаторов и команд
     * @return карта очков с игровыми объектами Team в качестве ключей
     */
    private static Map<Team, Integer> mapTeamScores(Map<Integer, Integer> scores, Map<Integer, Team> teamsById) {
        Map<Team, Integer> result = new HashMap<>();

        scores.forEach((teamId, score) -> result.put(findTeam(teamsById, teamId), score));

        return result;
    }
}
