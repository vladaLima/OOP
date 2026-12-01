
package canasta.event;

import canasta.model.Rank;

import java.util.List;
import java.util.Objects;

/**
 * Представляет событие, произошедшее во время игры в Канасту.
 *
 * Событие содержит информацию о действии, его участниках и связанных с ним картах.
 * Сами игровые объекты не хранятся, вместо них используются идентификаторы,
 * т.к. потом в журнале событий будет конкретная информация (id объектов),
 * а не ссылки на неизменяемые объекты
 *
 * @param type тип события
 * @param roundNumber номер раунда
 * @param turnNumber номер хода
 * @param playerId идентификатор игрока, если событие связано с игроком
 * @param teamId идентификатор команды, если событие связано с командой
 * @param cardIds идентификаторы карт, участвующих в событии
 * @param rank достоинство карт, если применимо
 * @param points количество очков, если применимо
 * @param description описание события
 */
public record GameEvent(EventType type, int roundNumber, int turnNumber, Integer playerId, Integer teamId, List<Integer> cardIds, Rank rank, Integer points, String description) {

    /**
     * Проверяет корректность данных и создаёт неизменяемый список ID карт.
     */
    public GameEvent {
        Objects.requireNonNull(type, "Event type cannot be null");

        if (roundNumber < 0) {
            throw new IllegalArgumentException("Round number cannot be negative");
        }

        if (turnNumber < 0) {
            throw new IllegalArgumentException("Turn number cannot be negative");
        }

        cardIds = cardIds == null ? List.of() : List.copyOf(cardIds);

        description = description == null ? "" : description;
    }
}
