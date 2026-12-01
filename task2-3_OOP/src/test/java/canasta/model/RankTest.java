package canasta.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankTest {

    @Test
    @DisplayName("Карты от четвёрки до семёрки стоят 5 очков")
    void shouldReturnFivePointsForLowCards() {
        assertEquals(5, Rank.FOUR.getPoints());
        assertEquals(5, Rank.FIVE.getPoints());
        assertEquals(5, Rank.SIX.getPoints());
        assertEquals(5, Rank.SEVEN.getPoints());
    }

    @Test
    @DisplayName("Карты от восьмёрки до короля стоят 10 очков")
    void shouldReturnTenPointsForMiddleCards() {
        assertEquals(10, Rank.EIGHT.getPoints());
        assertEquals(10, Rank.NINE.getPoints());
        assertEquals(10, Rank.TEN.getPoints());
        assertEquals(10, Rank.JACK.getPoints());
        assertEquals(10, Rank.QUEEN.getPoints());
        assertEquals(10, Rank.KING.getPoints());
    }

    @Test
    @DisplayName("Туз и двойка стоят 20 очков")
    void shouldReturnTwentyPointsForAceAndTwo() {
        assertEquals(20, Rank.ACE.getPoints());
        assertEquals(20, Rank.TWO.getPoints());
    }

    @Test
    @DisplayName("Тройка не имеет стоимости для комбинаций")
    void shouldReturnZeroPointsForThree() {
        assertEquals(0, Rank.THREE.getPoints());
    }

    @Test
    @DisplayName("Джокер стоит 50 очков")
    void shouldReturnFiftyPointsForJoker() {
        assertEquals(50, Rank.JOKER.getPoints());
    }
}
