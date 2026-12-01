
package canasta.event;

public enum EventType {

    // Начало раунда и раздача
    ROUND_STARTED,
    CARD_DEALT,
    RED_THREE_SET_ASIDE,
    DISCARD_PILE_PREPARED,

    // Ход игрока
    TURN_STARTED,
    CARD_DRAWN,
    RED_THREE_DRAWN,
    DISCARD_PILE_TAKEN,
    CARD_DISCARDED,
    TURN_ENDED,
    TURN_PASSED,

    // Комбинации
    MELD_CREATED,
    CARDS_ADDED_TO_MELD,

    // Завершение раунда
    PLAYER_WENT_OUT,
    ROUND_FINISHED,
    DEAD_HAND,
    ROUND_SCORED,

    // Завершение партии
    GAME_FINISHED
}
