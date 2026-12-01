package canasta.model;

public enum Rank {
    FOUR(5),
    FIVE(5),
    SIX(5),
    SEVEN(5),

    EIGHT(10),
    NINE(10),
    TEN(10),
    JACK(10),
    QUEEN(10),
    KING(10),

    ACE(20),
    TWO(20),

    THREE(0),

    JOKER(50);

    private final int points;

    /**
     * Создаёт достоинство карты с заданной стоимостью в очках.
     * Стоимость используется при подсчёте очков за карты, входящие в комбинации.
     *
     * @param points количество очков за карту
     */
    Rank(int points) {
        this.points = points;
    }

    /**
     * Возвращает стоимость карты данного достоинства.
     *
     * Для троек возвращает 0, т.к. они не участвуют в комбинациях и обрабатываются отдельно.
     *
     * @return стоимость карты в очках
     */
    public int getPoints() {
        return points;
    }
}

