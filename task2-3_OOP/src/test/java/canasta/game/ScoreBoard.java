
package canasta.game;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScoreBoardTest {
    @Test
    @DisplayName("При создании таблицы очки всех участников должны быть равны нулю")
    void constructorShouldInitializeScoresWithZero() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна", "Иван", "Мария"));

        assertEquals(0, scoreBoard.getScore("Анна"));
        assertEquals(0, scoreBoard.getScore("Иван"));
        assertEquals(0, scoreBoard.getScore("Мария"));
    }

    @Test
    @DisplayName("Таблица должна содержать всех переданных участников")
    void constructorShouldAddAllParticipants() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна", "Иван"));

        assertEquals(Map.of("Анна", 0, "Иван", 0), scoreBoard.getScores());
    }

    @Test
    @DisplayName("Начисление очков должно увеличивать счёт участника")
    void addPointsShouldIncreaseScore() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна", "Иван"));

        scoreBoard.addPoints("Анна", 100);

        assertEquals(100, scoreBoard.getScore("Анна"));
    }

    @Test
    @DisplayName("Повторное начисление очков должно суммироваться с предыдущими")
    void addPointsShouldAccumulateScores() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна"));

        scoreBoard.addPoints("Анна", 100);
        scoreBoard.addPoints("Анна", 200);

        assertEquals(300, scoreBoard.getScore("Анна"));
    }

    @Test
    @DisplayName("Отрицательное количество очков должно уменьшать общий счёт")
    void addPointsShouldDecreaseScoreForNegativePoints() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна"));

        scoreBoard.addPoints("Анна", 500);
        scoreBoard.addPoints("Анна", -100);

        assertEquals(400, scoreBoard.getScore("Анна"));
    }

    @Test
    @DisplayName("Начисление очков одному участнику не должно менять счёт остальных")
    void addPointsShouldNotChangeOtherParticipantsScores() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна", "Иван"));

        scoreBoard.addPoints("Анна", 300);

        assertEquals(300, scoreBoard.getScore("Анна"));
        assertEquals(0, scoreBoard.getScore("Иван"));
    }

    @Test
    @DisplayName("Получение таблицы должно возвращать очки всех участников")
    void getScoresShouldReturnAllScores() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна", "Иван"));

        scoreBoard.addPoints("Анна", 200);
        scoreBoard.addPoints("Иван", 150);

        assertEquals(Map.of("Анна", 200, "Иван", 150), scoreBoard.getScores());
    }

    @Test
    @DisplayName("Полученная таблица очков не должна позволять изменять исходные данные")
    void getScoresShouldReturnUnmodifiableMap() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна", "Иван"));

        Map<String, Integer> scores = scoreBoard.getScores();

        assertThrows(UnsupportedOperationException.class, () -> scores.put("Мария", 100));

        assertEquals(0, scoreBoard.getScore("Анна"));
    }

    @Test
    @DisplayName("Нельзя создать таблицу очков, если коллекция участников null")
    void constructorShouldRejectNullParticipantsCollection() {
        assertThrows(IllegalArgumentException.class, () -> new ScoreBoard<String>(null));
    }

    @Test
    @DisplayName("Нельзя создать таблицу очков с пустой коллекцией участников")
    void constructorShouldRejectEmptyParticipantsCollection() {
        assertThrows(IllegalArgumentException.class, () -> new ScoreBoard<>(List.of()));
    }

    @Test
    @DisplayName("Нельзя создать таблицу очков с коллекцией, содержащей null")
    void constructorShouldRejectNullParticipant() {
        List<String> participants = new ArrayList<>();
        participants.add("Анна");
        participants.add(null);

        assertThrows(IllegalArgumentException.class, () -> new ScoreBoard<>(participants));
    }

    @Test
    @DisplayName("Нельзя создать таблицу очков, если участники повторяются")
    void constructorShouldRejectDuplicateParticipants() {
        assertThrows(IllegalArgumentException.class, () -> new ScoreBoard<>(List.of("Анна", "Иван", "Анна")));
    }

    @Test
    @DisplayName("Нельзя начислять очки участнику, которого нет в таблице")
    void addPointsShouldRejectUnknownParticipant() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна", "Иван"));

        assertThrows(IllegalArgumentException.class, () -> scoreBoard.addPoints("Мария", 100));
    }

    @Test
    @DisplayName("Нельзя получить очки участника, которого нет в таблице")
    void getScoreShouldRejectUnknownParticipant() {
        ScoreBoard<String> scoreBoard = new ScoreBoard<>(List.of("Анна", "Иван"));

        assertThrows(IllegalArgumentException.class, () -> scoreBoard.getScore("Мария"));
    }
}
