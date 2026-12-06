
package canasta.bot;

import canasta.game.Round;
import canasta.game.RoundStatus;
import canasta.model.Card;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Rank;
import canasta.model.Team;

import java.util.*;

/**
 * Выполняет полный ход бота в раунде Канасты.
 *
 * Класс использует выбранную стратегию для принятия решений,
 * MeldCandidateGenerator для поиска возможных комбинаций,
 * а Round для проверки правил и изменения состояния игры.
 */
public class BotTurnExecutor {

    /**
     * Выполняет ход текущего игрока.
     *
     * @param round текущий раунд
     * @param strategy стратегия поведения бота (ConservativeStrategy и AggressiveStrategy)
     * @param team команда текущего игрока
     * @param meldGenerator объект для поиска возможных комбинаций
     * @throws IllegalArgumentException если аргумент равен null
     * @throws IllegalStateException если раунд не активен или игрок
     * не принадлежит указанной команде
     */
    public void executeTurn(Round round, BotStrategy strategy, Team team, MeldCandidateGenerator meldGenerator) {
        if (round == null || strategy == null || team == null || meldGenerator == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }

        if (round.getStatus() != RoundStatus.IN_PROGRESS) {
            throw new IllegalStateException("Round is not in progress");
        }

        Player player = round.getCurrentPlayer();

        if (!team.getPlayers().contains(player)) {
            throw new IllegalStateException("Current player does not belong to the bot team");
        }

        // При пустом прикупе сначала пытаемся взять стопку сброса.
        // Если взять её нельзя, Round сам обрабатывает пропуск хода
        drawOrTakeDiscardPile(round, team, strategy);

        // Попытка взять карту могла привести к пропуску хода или завершению раунда
        if (round.getStatus() != RoundStatus.IN_PROGRESS || !round.getCurrentPlayer().equals(player)) {
            return;
        }

        // После получения карт ищем комбинации по актуальной руке игрока
        List<Meld> possibleMelds = meldGenerator.generatePossibleMelds(player);

        // Стратегия выбирает комбинации, которые бот хочет выложить
        List<Meld> selectedMelds = Objects.requireNonNull(strategy.chooseMelds(player, possibleMelds), "Bot strategy returned null");

        if (selectedMelds.stream().anyMatch(Objects::isNull)) {
            throw new IllegalStateException("Bot strategy returned a meld list containing null");
        }

        boolean canCreateSelectedMelds = !selectedMelds.isEmpty() && round.canCreateMeld(selectedMelds);

        // Если выбранные комбинации не подходят для выкладывания, ищем другой допустимый набор среди всех возможных комбинаций
        if (!selectedMelds.isEmpty() && !canCreateSelectedMelds) {
            selectedMelds = findValidMeldSelection(round, selectedMelds, possibleMelds, player);

            canCreateSelectedMelds = !selectedMelds.isEmpty() && round.canCreateMeld(selectedMelds);
        }

        if (canCreateSelectedMelds) {
            int selectedCardCount = selectedMelds.stream()
                    .mapToInt(meld -> meld.getCards().size())
                    .sum();

            int cardsRemainingAfterMeld = player.getHandSize() - selectedCardCount;

            boolean teamHasCanastaAfterMeld = round.hasCanasta(team)
                    || selectedMelds.stream().anyMatch(
                    meld -> meld.isCleanCanasta() || meld.isDirtyCanasta()
            );

            // Если после выкладывания останется одна карта или не останется карт,
            // решение о выходе принимает стратегия бота.
            boolean mayCreateMeld = cardsRemainingAfterMeld > 1
                    || strategy.shouldGoOut(player, selectedMelds, teamHasCanastaAfterMeld);

            if (mayCreateMeld) {
                round.createMeld(selectedMelds);
            }
        }

        // createMeld может завершить раунд, если игрок выложил все карты.
        if (round.getStatus() != RoundStatus.IN_PROGRESS || !round.getCurrentPlayer().equals(player)) {
            return;
        }

        // Пытаемся дополнить уже существующие комбинации команды.
        addCardsToExistingMelds(round, strategy, team, player);

        // После добавления карт рука могла опустеть.
        if (player.isHandEmpty()) {
            return;
        }

        // Если игрок не вышел, он завершает ход сбросом одной карты
        Card cardToDiscard = chooseCardToDiscard(player);

        round.discardCard(cardToDiscard);
    }

    /**
     * Пытается дополнить существующие комбинации команды картами из руки игрока.
     *
     * Для каждой комбинации получает подходящие карты, передаёт их стратегии
     * и проверяет выбранный набор средствами Round.
     *
     * @param round текущий раунд
     * @param strategy стратегия поведения бота
     * @param team команда текущего игрока
     * @param player текущий игрок
     */
    private void addCardsToExistingMelds(
            Round round,
            BotStrategy strategy,
            Team team,
            Player player
    ) {
        // Получаем комбинации команды.
        List<Meld> existingMelds = round.getMelds(team);

        for (Meld meld : existingMelds) {
            // Получаем карты из руки, подходящие для этой комбинации.
            List<Card> possibleCards = player.getHand().stream()
                    .filter(card -> card.isWild() || card.getRank() == meld.getRank())
                    .toList();

            if (possibleCards.isEmpty()) {
                continue;
            }

            // Стратегия выбирает карты, которые хочет добавить.
            List<Card> selectedCards = Objects.requireNonNull(
                    strategy.chooseCardsToAdd(player, meld, possibleCards),
                    "Bot strategy returned null when choosing cards to add"
            );

            if (selectedCards.isEmpty()) {
                continue;
            }

            if (selectedCards.stream().anyMatch(Objects::isNull)) {
                throw new IllegalStateException(
                        "Bot strategy returned a card list containing null"
                );
            }

            // Стратегия не должна выбирать карты, которых нет среди доступных,
            // или одну и ту же карту несколько раз.
            if (selectedCards.stream().distinct().count() != selectedCards.size()
                    || !possibleCards.containsAll(selectedCards)) {
                throw new IllegalStateException(
                        "Bot strategy returned invalid cards to add"
                );
            }

            // Собираем максимально возможный допустимый набор,
            // сохраняя порядок, заданный стратегией.
            List<Card> validCards = new ArrayList<>();

            for (Card card : selectedCards) {
                List<Card> candidateCards = new ArrayList<>(validCards);
                candidateCards.add(card);

                if (round.canAddCardsToExistingMeld(candidateCards, meld)) {
                    validCards.add(card);
                }
            }

            // Если ни одна карта не подходит по правилам,
            // переходим к следующей комбинации.
            if (validCards.isEmpty()) {
                continue;
            }

            // Round самостоятельно обновит комбинацию и руку игрока.
            round.addCardsToExistingMeld(validCards, meld);
        }
    }


    /**
     * Ищет допустимый набор комбинаций для выкладывания.
     *
     * Сначала рассматриваются комбинации, выбранные стратегией.
     * Затем проверяются остальные доступные комбинации.
     *
     * @param round текущий раунд
     * @param preferredMelds комбинации, выбранные стратегией
     * @param possibleMelds все возможные комбинации
     * @param player текущий игрок
     * @return первый найденный допустимый набор комбинаций
     * или пустой список, если подходящий набор не найден
     */
    private List<Meld> findValidMeldSelection(Round round, List<Meld> preferredMelds, List<Meld> possibleMelds, Player player) {
        List<Meld> candidates = new ArrayList<>(preferredMelds);

        for (Meld meld : possibleMelds) {
            if (!candidates.contains(meld)) {
                candidates.add(meld);
            }
        }

        return searchValidMeldSelection(round, candidates, 0, new ArrayList<>(), new HashSet<>(), player.getHandSize() / 3);
    }

    /**
     * Рекурсивно ищет набор комбинаций, который разрешено выложить.
     *
     * Одна карта не может использоваться в нескольких комбинациях.
     *
     * @param round текущий раунд
     * @param candidates доступные варианты комбинаций
     * @param startIndex индекс, с которого продолжается поиск
     * @param currentMelds комбинации, выбранные на текущем шаге
     * @param usedCards карты, уже включённые в комбинации
     * @param maxMeldCount максимальное количество комбинаций,
     * которое можно составить из руки игрока
     * @return допустимый набор комбинаций или пустой список
     */
    private List<Meld> searchValidMeldSelection(Round round, List<Meld> candidates, int startIndex, List<Meld> currentMelds, Set<Card> usedCards, int maxMeldCount) {
        if (!currentMelds.isEmpty() && round.canCreateMeld(currentMelds)) {
            return List.copyOf(currentMelds);
        }

        if (currentMelds.size() >= maxMeldCount) {
            return List.of();
        }

        for (int i = startIndex; i < candidates.size(); i++) {
            Meld candidate = candidates.get(i);

            boolean containsUsedCard = candidate.getCards().stream().anyMatch(usedCards::contains);

            if (containsUsedCard) {
                continue;
            }

            currentMelds.add(candidate);
            usedCards.addAll(candidate.getCards());

            // Пытаемся найти следующую комбинацию, которая не пересекается с уже выбранными
            List<Meld> result = searchValidMeldSelection(round, candidates, i + 1, currentMelds, usedCards, maxMeldCount);

            if (!result.isEmpty()) {
                return result;
            }

            // Если добавленная комбинация не привела к подходящему результату, нужно отменить сделанные изменения
            currentMelds.remove(currentMelds.size() - 1);
            usedCards.removeAll(candidate.getCards());
        }

        return List.of();
    }

    /**
     * Выбирает приоритет между взятием карты из прикупа и взятием всей стопки сброса.
     *
     * Если прикуп пуст, а стопку можно забрать, она забирается независимо от предпочтений стратегии.
     * Если прикуп не пуст, решение принимает стратегия.
     * Если стопку забрать нельзя, карта берётся из прикупа, независимо от стратегии.
     */
    private void drawOrTakeDiscardPile(Round round, Team team, BotStrategy strategy) {
        if (tryTakeDiscardPile(round, team, strategy)) {
            return;
        }

        // Если прикуп пуст и стопку взять нельзя, Round сам обработает пропуск хода игрока
        round.drawFromDeck();
    }

    /**
     * Проверяет доступные способы взятия стопки сброса,
     * передаёт информацию стратегии и выполняет выбранное действие.
     *
     * Если доступны оба способа, сначала используется
     * существующая комбинация, затем рассматривается новая.
     *
     * @param round текущий раунд
     * @param team команда текущего игрока
     * @param strategy стратегия поведения бота
     * @return true, если стопка была забрана
     */
    private boolean tryTakeDiscardPile(Round round, Team team, BotStrategy strategy) {
        Card topCard = round.getTopDiscardCard();

        if (topCard == null || topCard.isBlackThree() || topCard.isRedThree()) {
            return false;
        }

        Meld existingMeld = null;
        Rank newMeldRank = null;

        // Проверяем возможность дополнить существующую комбинацию
        if (!topCard.isWild()) {
            for (Meld meld : round.getMelds(team)) {
                if (meld.getRank() == topCard.getRank() && round.canTakeDiscardPileWithExistingMeld(topCard.getRank(), meld)) {
                    existingMeld = meld;

                    break;
                }
            }
        }

        // Проверяем возможность создать новую комбинацию,
        // если карта дикая, то проверяем все возможные достоинства, т.к. дикая карта заменяет другие карты
        List<Rank> candidateRanks = topCard.isWild() ? Arrays.asList(Rank.values()) : List.of(topCard.getRank());

        for (Rank rank : candidateRanks) {
            if (rank == Rank.TWO || rank == Rank.THREE || rank == Rank.JOKER) {
                continue;
            }

            if (round.canTakeDiscardPileWithNewMeld(rank)) {
                newMeldRank = rank;

                break;
            }
        }

        boolean canTakeWithExistingMeld = existingMeld != null;
        boolean canTakeWithNewMeld = newMeldRank != null;

        if (!canTakeWithExistingMeld && !canTakeWithNewMeld) {
            return false;
        }

        // При пустом прикупе нужно опязательно забрать стопку сброса.
        // В остальных случаях решение принимает стратегия
        boolean shouldTakeDiscardPile = round.isDeckEmpty() || strategy.shouldTakeDiscardPile(canTakeWithExistingMeld, canTakeWithNewMeld);

        if (!shouldTakeDiscardPile) {
            return false;
        }

        if (canTakeWithExistingMeld) {
            round.takeDiscardPile(topCard.getRank(), existingMeld);
        } else {
            round.takeDiscardPile(newMeldRank, null);
        }

        return true;
    }

    /**
     * Выбирает карту для сброса.
     *
     * Предпочитает карту с наименьшей стоимостью по очкам.
     * Красная тройка исключается из кандидатов, если в руке есть другие карты,
     * т.к. красная тройка хранится отдельно.
     *
     * @param player игрок, из руки которого выбирается карта
     * @return выбранная карта
     */
    private Card chooseCardToDiscard(Player player) {
        List<Card> hand = player.getHand();

        if (hand.isEmpty()) {
            throw new IllegalStateException("Cannot discard from an empty hand");
        }

        return hand.stream().filter(card -> !card.isRedThree()).min(Comparator.comparingInt((Card card) -> card.getRank().getPoints()).thenComparingInt(Card::getId)).orElse(hand.get(0));
    }
}
