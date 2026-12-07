package canasta.replay;

/**
 * Типы действий, которые игроки могут выполнять в раунде.
 */
public enum ActionType {
    DRAW_FROM_DECK,
    TAKE_DISCARD_PILE,
    CREATE_MELD,
    ADD_CARDS_TO_MELD,
    DISCARD_CARD,
    PASS_TURN
}
