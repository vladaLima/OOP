package canasta.replay;

import canasta.model.JokerColor;
import canasta.model.Rank;
import canasta.model.Suit;

import java.util.List;

/**
 * Неизменяемый снимок партии до запуска первого раунда.
 * Используется как исходная точка для повторного выполнения журнала.
 * Используется для определения, с какого состояния все началось.
 *
 *
 * @param players игроки и их начальные руки
 * @param teams состав команд
 * @param targetScore целевое количество очков
 * @param randomState начальное состояние генератора случайных чисел
 */
public record ReplaySnapshot(List<PlayerState> players, List<TeamState> teams, int targetScore, long randomState) {

    /** Проверяет и копирует исходные данные снимка.
     **/
    public ReplaySnapshot {
        if (players == null || teams == null || players.size() != 4 || teams.size() != 2 || targetScore <= 0) {
            throw new IllegalArgumentException("Invalid replay snapshot");
        }
        players = List.copyOf(players);
        teams = List.copyOf(teams);
    }

    /**
     * Начальные данные игрока.
     * @param id идентификатор игрока
     * @param name имя игрока
     * @param hand начальные карты на руке
     */
    public record PlayerState(int id, String name, List<CardState> hand) {

        /** Копирует начальную руку игрока
         **/
        public PlayerState {
            if (name == null || hand == null) {
                throw new IllegalArgumentException("Invalid replay player state");
            }
            hand = List.copyOf(hand);
        }
    }

    /**
     * Начальные данные команды.
     * @param id идентификатор команды
     * @param playerIds идентификаторы двух участников
     */
    public record TeamState(int id, List<Integer> playerIds) {

        /** Копирует список участников команды.
         **/
        public TeamState {
            if (playerIds == null || playerIds.size() != 2) {
                throw new IllegalArgumentException("Invalid replay team state");
            }
            playerIds = List.copyOf(playerIds);
        }
    }

    /**
     * Данные физической карты.
     * @param id уникальный идентификатор карты
     * @param rank достоинство карты
     * @param suit масть карты или null для джокера
     * @param jokerColor цвет джокера или null для обычной карты
     */
    public record CardState(int id, Rank rank, Suit suit, JokerColor jokerColor) {

        /** Проверяет обязательные поля карты.
         **/
        public CardState {
            if (id < 0 || rank == null) {
                throw new IllegalArgumentException("Invalid replay card state");
            }
        }
    }
}
