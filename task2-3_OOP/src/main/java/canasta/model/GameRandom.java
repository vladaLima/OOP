
package canasta.model;

import java.util.Random;

/**
 * Генератор случайных чисел с возможностью сохранения и восстановления состояния из любого места игры.
 * Везде используются оригинальные формулы из Random.
 */
public class GameRandom extends Random {
    private static final long MULTIPLIER = 0x5DEECE66DL;
    private static final long ADDEND = 0xBL;
    private static final long MASK = (1L << 48) - 1;

    private long state;

    public GameRandom(long seed) {
        super(0);
        state = (seed ^ MULTIPLIER) & MASK;
    }

    /**
     * Восстанавливает генератор из сохранённого состояния.
     */
    public static GameRandom fromState(long state) {
        GameRandom random = new GameRandom(0);
        random.state = state & MASK;
        return random;
    }

    /**
     * Возвращает текущее состояние генератора.
     */
    public long getState() {
        return state;
    }

    /**
     * 	Получает следующие случайные биты и обновляет состояние.
     */
    @Override
    protected int next(int bits) {
        state = (state * MULTIPLIER + ADDEND) & MASK;
        return (int) (state >>> (48 - bits));
    }
}
