package canasta.game;

import canasta.event.EventType;
import canasta.model.Card;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Rank;
import canasta.model.Team;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class GameIntegrationTest {
    private static final long SEED = 12;
    private static final int TARGET_SCORE = 5000;

    @Test
    @DisplayName("Полная партия завершается без вывода игровой механики в консоль")
    void shouldPlayCompleteGameWithoutConsoleOutput() {
        Player north = new Player(0, "Север");
        Player east = new Player(1, "Восток");
        Player south = new Player(2, "Юг");
        Player west = new Player(3, "Запад");

        List<Player> players = List.of(north, east, south, west);

        Team teamA = new Team(0, List.of(north, south));
        Team teamB = new Team(1, List.of(east, west));

        List<Team> teams = List.of(teamA, teamB);

        Game game = new Game(players, teams, new Random(SEED), TARGET_SCORE);

        PrintStream originalOut = System.out;
        ByteArrayOutputStream consoleOutput = new ByteArrayOutputStream();

        try (PrintStream capturedOut = new PrintStream(consoleOutput, true, StandardCharsets.UTF_8)) {
            System.setOut(capturedOut);
            playGame(game);
        } finally {
            System.setOut(originalOut);
        }

        assertTrue(game.isFinished(), "Партия должна завершиться");
        assertNotNull(game.getWinningTeam(), "Должна определиться команда-победитель");
        assertTrue(game.getEvents().stream().anyMatch(event -> event.type() == EventType.ROUND_STARTED), "В журнале должно быть событие начала раунда");
        assertTrue(game.getEvents().stream().anyMatch(event -> event.type() == EventType.GAME_FINISHED), "В журнале должно быть событие завершения партии");
        assertEquals("", consoleOutput.toString(StandardCharsets.UTF_8), "Игровая механика не должна выводить сообщения в консоль");
    }

    /**
     * Автоматически проводит партию до достижения целевого количества очков.
     */
    private void playGame(Game game) {
        game.startNextRound();

        while (!game.isFinished()) {
            Round round = game.getCurrentRound();

            if (round.getStatus() == RoundStatus.FINISHED || round.getStatus() == RoundStatus.DEAD_HAND) {
                if (!game.isFinished()) {
                    game.startNextRound();
                }

                continue;
            }

            playTurn(round, game.getTeams());
        }
    }

    /**
     * Выполняет один ход условного игрока.
     */
    private void playTurn(Round round, List<Team> teams) {
        Player player = round.getCurrentPlayer();

        try {
            round.drawFromDeck();
        } catch (IllegalStateException exception) {
            // Если из прикупа карту не взяли, то смотрим можно ли взять стопку сброса
            if (!tryTakeDiscardPile(round, teams)) {
                throw exception;
            }
        }

        // При пропуске хода или завершении раунда текущий игрок мог измениться, пропускаем ход тогда
        if (round.getStatus() != RoundStatus.IN_PROGRESS || round.getCurrentPlayer() != player) {
            return;
        }

        checkUniqueCardIds(player, "после взятия карты или стопки сброса");

        Team team = findTeam(player, teams);

        playAvailableMelds(round, player, team);

        if (round.getStatus() != RoundStatus.IN_PROGRESS) {
            return;
        }

        checkUniqueCardIds(player, "после выкладывания комбинаций");

        if (!player.isHandEmpty()) {
            discardOneCard(round, player);
            checkUniqueCardIds(player, "после сброса");
        }
    }

    /**
     * Пытается забрать стопку сброса одним из разрешённых способов.
     *
     * @param round текущий раунд
     * @param teams список команд
     * @return true, если стопка сброса успешно забрана; false, если взять её нельзя
     */
    private boolean tryTakeDiscardPile(Round round, List<Team> teams) {
        Player player = round.getCurrentPlayer();
        Team team = findTeam(player, teams);

        for (Rank rank : Rank.values()) {
            if (rank == Rank.TWO || rank == Rank.THREE || rank == Rank.JOKER) {
                continue;
            }

            // Сначала проверяем возможность создания новой комбинации
            if (round.canTakeDiscardPileWithNewMeld(rank)) {
                round.takeDiscardPile(rank, null);
                return true;
            }

            // Если создать новую комбинацию нельзя, проверяем можно ли добавить верхнюю карту стопки сброса к существующей комбинации
            for (Meld meld : round.getMelds(team)) {
                if (meld.getRank() != rank) {
                    continue;
                }

                if (round.canTakeDiscardPileWithExistingMeld(rank, meld)) {
                    round.takeDiscardPile(rank, meld);
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Выкладывает доступные комбинации или дополняет уже существующие комбинации команды.
     * Проверку допустимости действий выполняют Round и Meld.
     */
    private void playAvailableMelds(Round round, Player player, Team team) {
        Map<Rank, List<Card>> cardsByRank = groupNaturalCards(player.getHand());

        List<Card> availableWildCards = player.getHand().stream().filter(Card::isWild).collect(Collectors.toCollection(ArrayList::new));

        List<Meld> newMelds = new ArrayList<>();

        // Формируем новые комбинации из натуральных карт и при необходимости диких карт
        for (Map.Entry<Rank, List<Card>> entry : cardsByRank.entrySet()) {
            List<Card> naturalCards = entry.getValue();

            if (naturalCards.size() < 2) {
                continue;
            }

            List<Card> meldCards = new ArrayList<>(naturalCards);

            // Если есть только две натуральные карты, то добавляем одну дикую
            if (naturalCards.size() == 2 && !availableWildCards.isEmpty()) {
                meldCards.add(availableWildCards.remove(0));
            }

            if (meldCards.size() >= 3) {
                newMelds.add(new Meld(entry.getKey(), meldCards));
            }
        }

        // Проверяем возможность создания новых комбинаций
        if (!newMelds.isEmpty()) {
            int remainingCards = player.getHandSize() - newMelds.stream().mapToInt(meld -> meld.getCards().size()).sum();

            boolean hasCanastaAfterMeld = round.hasCanasta(team) || newMelds.stream().anyMatch(meld -> meld.getCards().size() >= 7);

            if ((remainingCards != 1 || hasCanastaAfterMeld) && round.canCreateMeld(newMelds)) {
                round.createMeld(newMelds);
            }
        }

        if (round.getStatus() != RoundStatus.IN_PROGRESS) {
            return;
        }

        // Дополняем существующие комбинации натуральными и дикими картами
        for (Meld meld : new ArrayList<>(round.getMelds(team))) {
            if (round.getStatus() != RoundStatus.IN_PROGRESS) {
                return;
            }

            List<Card> cardsToAdd = new ArrayList<>();

            List<Card> matchingNaturalCards = player.getHand().stream().filter(card -> !card.isWild()).filter(card -> card.getRank() == meld.getRank()).toList();

            cardsToAdd.addAll(matchingNaturalCards);

            int regularCards = (int) meld.getCards().stream().filter(card -> !card.isWild()).count();
            int wildCards = (int) meld.getCards().stream().filter(Card::isWild).count();

            // Диких карт не должно быть больше трёх и не должно быть больше натуральных карт
            int availableWildSlots = Math.min(3 - wildCards, regularCards + matchingNaturalCards.size() - wildCards);

            if (availableWildSlots > 0) {
                List<Card> wildCardsToAdd = player.getHand().stream().filter(Card::isWild).limit(availableWildSlots).toList();

                cardsToAdd.addAll(wildCardsToAdd);
            }

            if (cardsToAdd.isEmpty()) {
                continue;
            }

            int remainingCards = player.getHandSize() - cardsToAdd.size();

            boolean hasCanastaAfterAdd = round.hasCanasta(team) || meld.getCards().size() + cardsToAdd.size() >= 7;

            if (remainingCards == 1 && !hasCanastaAfterAdd) {
                continue;
            }

            if (round.canAddCardsToExistingMeld(cardsToAdd, meld)) {
                round.addCardsToExistingMeld(cardsToAdd, meld);
            }
        }
    }



    /**
     * Группирует натуральные карты игрока по достоинству.
     * Это выбор карт для стратегии тестового игрока, а не проверка правил.
     */
    private Map<Rank, List<Card>> groupNaturalCards(List<Card> hand) {
        Map<Rank, List<Card>> result = new HashMap<>();

        for (Card card : hand) {
            if (card.isWild() || card.getRank() == Rank.THREE) {
                continue;
            }

            result.computeIfAbsent(card.getRank(), rank -> new ArrayList<>()).add(card);
        }

        return result;
    }

    /**
     * Сбрасывает карту с наименьшей стоимостью.
     * discardCard() в Round проверяет можно ли сбросить карту и сбрасывает карту,
     * данный же метод выбирает какую именно карту сбросить, например, будем сбрасывать карту с наименьшей стоимостью
     */
    private void discardOneCard(Round round, Player player) {
        Card cardToDiscard = player.getHand().stream().filter(card -> !card.isBlackThree()).min(Comparator.comparingInt(card -> card.getRank().getPoints())).orElseGet(() -> player.getHand().get(0));

        round.discardCard(cardToDiscard);
    }

    /**
     * Находит команду указанного игрока.
     */
    private Team findTeam(Player player, List<Team> teams) {
        return teams.stream().filter(team -> team.getPlayers().contains(player)).findFirst().orElseThrow(() -> new IllegalStateException("Для игрока не найдена команда: " + player.getName()));
    }

    /**
     * Проверяет, что в руке игрока нет повторяющихся физических карт.
     */
    private void checkUniqueCardIds(Player player, String action) {
        List<Integer> ids = player.getHand().stream().map(Card::getId).toList();

        long uniqueCount = ids.stream().distinct().count();

        if (uniqueCount != ids.size()) {
            fail("Повторная физическая карта у игрока " + player.getName() + " " + action + ". ID карт: " + ids);
        }
    }
}
