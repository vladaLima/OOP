
package canasta.console;

import canasta.event.GameEvent;
import canasta.game.Game;
import canasta.game.Round;
import canasta.model.Card;
import canasta.model.JokerColor;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Rank;
import canasta.model.Suit;
import canasta.model.Team;
import canasta.simulation.TournamentSimulator;

import java.util.List;
import java.util.Map;

/**
 * Отвечает за отображение состояния партии в консоли.
 *
 * Класс не изменяет состояние игры и не выполняет игровые действия.
 * Он только получает информацию от игровых объектов и выводит её.
 */
public class ConsoleRenderer {

    /**
     * Выводит информацию о текущем раунде.
     *
     * @param round текущий раунд
     */
    public void displayRound(Round round) {
        if (round == null) {
            throw new IllegalArgumentException("Round cannot be null");
        }

        System.out.println();
        System.out.println("           РАУНД " + round.getRoundNumber());
        System.out.println();
        System.out.println("Статус: " + round.getStatus());
        System.out.println("Текущий игрок: " + round.getCurrentPlayer().getName());
    }

    /**
     * Выводит карты на руке игрока.
     *
     * @param player игрок
     */
    public void displayPlayerHand(Player player) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }

        System.out.println();
        System.out.println("Карты игрока " + player.getName() + ":");

        List<Card> cards = player.getSortedHand();

        if (cards.isEmpty()) {
            System.out.println("На руке нет карт.");
            return;
        }

        for (int i = 0; i < cards.size(); i++) {
            System.out.println((i + 1) + ". " + formatCard(cards.get(i)));
        }
    }

    /**
     * Выводит комбинации обеих команд.
     *
     * @param round текущий раунд
     * @param teams команды партии
     */
    public void displayMelds(Round round, List<Team> teams) {
        if (round == null || teams == null) {
            throw new IllegalArgumentException("Round and teams cannot be null");
        }

        System.out.println();
        System.out.println("           КОМБИНАЦИИ");

        for (Team team : teams) {
            System.out.println();
            System.out.println("Команда " + team.getId() + ":");

            List<Meld> melds = round.getMelds(team);

            if (melds.isEmpty()) {
                System.out.println("Пока нет комбинаций.");
                continue;
            }

            for (Meld meld : melds) {
                System.out.print(meld.getRank() + ": ");

                for (Card card : meld.getCards()) {
                    System.out.print(formatCard(card) + " ");
                }

                System.out.println();
            }
        }
    }

    /**
     * Выводит суммарные очки команд.
     *
     * @param game текущая партия
     */
    public void displayScores(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("Game cannot be null");
        }

        System.out.println();
        System.out.println("            СЧЁТ");

        Map<Team, Integer> scores = game.getTeamScores();

        for (Team team : game.getTeams()) {
            System.out.println("Команда " + team.getId() + ": " + scores.get(team) + " очков");
        }
    }

    /**
     * Выводит события партии.
     *
     * @param events список событий
     */
    public void displayEvents(List<GameEvent> events) {
        if (events == null) {
            throw new IllegalArgumentException("Events cannot be null");
        }

        System.out.println();
        System.out.println("         ИСТОРИЯ ИГРЫ");

        if (events.isEmpty()) {
            System.out.println("Событий пока нет");
            return;
        }

        for (GameEvent event : events) {
            System.out.println("[Раунд " + event.roundNumber() + ", ход " + event.turnNumber() + "] " + event.description());
        }
    }

    /**
     * Выводит итог партии.
     *
     * @param game завершённая партия
     */
    public void displayGameResult(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("Game cannot be null");
        }

        if (!game.isFinished()) {
            System.out.println("Партия ещё не завершена");
            return;
        }

        Team winner = game.getWinningTeam();

        System.out.println();
        System.out.println("          ПАРТИЯ ЗАВЕРШЕНА");
        System.out.println("Победила команда " + winner.getId() + "!");
        displayScores(game);
    }

    /**
     * Выводит результаты турнира между стратегиями ботов.
     *
     * @param result результаты турнира
     * @param seed начальное значение генератора случайных чисел
     */
    public void displayTournamentResult(TournamentSimulator.TournamentResult result, long seed) {
        if (result == null) {
            throw new IllegalArgumentException("Tournament result cannot be null");
        }

        System.out.println();
        System.out.println("          РЕЗУЛЬТАТЫ ТУРНИРА");
        System.out.println("Количество партий: " + result.gamesCount());
        System.out.println("Seed: " + seed);
        System.out.printf("%-20s %-12s %-12s%n", "Стратегия", "Победы", "Доля побед");
        System.out.printf("%-20s %-12d %.2f%%%n", "Осторожная", result.conservativeWins(), result.getConservativeWinRate());
        System.out.printf("%-20s %-12d %.2f%%%n", "Агрессивная", result.aggressiveWins(), result.getAggressiveWinRate());
    }

    /**
     * Преобразует карту в удобное для отображения обозначение.
     *
     * @param card карта
     * @return текстовое обозначение карты
     */
    public String formatCard(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null");
        }

        if (card.isJoker()) {
            return card.getJokerColor() == JokerColor.RED ? "Красный джокер" : "Чёрный джокер";
        }

        String rank = formatRank(card.getRank());
        String suit = formatSuit(card.getSuit());

        return rank + suit;
    }

    /**
     * Преобразует достоинство карты в короткое обозначение.
     *
     * @param rank достоинство карты
     * @return обозначение достоинства
     */
    private String formatRank(Rank rank) {
        return switch (rank) {
            case JACK -> "В";
            case QUEEN -> "Д";
            case KING -> "К";
            case ACE -> "Т";
            default -> rank.name();
        };
    }

    /**
     * Преобразует масть карты в символ.
     *
     * @param suit масть карты
     * @return символ масти
     */
    private String formatSuit(Suit suit) {
        return switch (suit) {
            case HEARTS -> "♥";
            case DIAMONDS -> "♦";
            case CLUBS -> "♣";
            case SPADES -> "♠";
        };
    }
}
