
package canasta.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameRandomTest {
    @Test
    @DisplayName("Проверка совпадения последовательностей GameRandom и Random")
    void shouldGenerateSameSequenceAsStandardRandom() {
        long seed = 12345;

        Random standardRandom = new Random(seed);
        GameRandom gameRandom = new GameRandom(seed);

        for (int i = 0; i < 100; i++) {
            assertEquals(standardRandom.nextInt(), gameRandom.nextInt());
        }
    }

    @Test
    @DisplayName("Проверка восстановления генератора из сохранённого состояния")
    void shouldRestoreSequenceFromSavedState() {
        GameRandom random = new GameRandom(12345);

        for (int i = 0; i < 10; i++) {
            random.nextInt();
        }

        long savedState = random.getState();

        // Получили следующее число, одиннадцатое, после предыдущих десяти
        int expected = random.nextInt();

        GameRandom restoredRandom = GameRandom.fromState(savedState);

        // Проверяем, что после восстановления состояния получили то же самое одинадцатое число, что и до восстановления
        int actual = restoredRandom.nextInt();

        assertEquals(expected, actual);
    }

    @Test
    @DisplayName("Проверка продолжения последовательности после восстановления")
    void shouldGenerateSameSequenceAfterRestoring() {
        GameRandom random = new GameRandom(54321L);

        for (int i = 0; i < 20; i++) {
            random.nextInt();
        }

        long savedState = random.getState();

        GameRandom restoredRandom = GameRandom.fromState(savedState);

        for (int i = 0; i < 100; i++) {
            assertEquals(random.nextInt(), restoredRandom.nextInt());
        }
    }
}
