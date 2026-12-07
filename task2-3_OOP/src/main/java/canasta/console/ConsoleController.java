package canasta.console;

import canasta.game.Game;
import canasta.game.Round;
import canasta.game.RoundStatus;
import canasta.model.Card;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Rank;
import canasta.model.Team;
import canasta.persistence.GameSaveService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Управляет взаимодействием пользователя с игрой Канаста.
 *
 * Получает команды из консоли и вызывает методы игровой механики.
 * Не реализует игровые правила самостоятельно.
 */
public class ConsoleController {
    private final java.util.Scanner scanner;
    private final ConsoleRenderer renderer;

    private static final Path SAVE_PATH = Path.of("saves", "canasta-save.json");

    /**
     * Создаёт контроллер со стандартным консольным вводом.
     */
    public ConsoleController() {
        this(new java.util.Scanner(System.in), new ConsoleRenderer());
    }

    /**
     * Создаёт контроллер с заданными средствами ввода и отображения.
     *
     * @param scanner источник пользовательского ввода
     * @param renderer средство отображения игры
     */
    public ConsoleController(java.util.Scanner scanner, ConsoleRenderer renderer) {
        if (scanner == null || renderer == null) {
            throw new IllegalArgumentException("Scanner and renderer cannot be null");
        }

        this.scanner = scanner;
        this.renderer = renderer;
    }

    /**
     * Запускает управление полной партией.
     *
     * @param game партия, которой необходимо управлять
     */
    public void run(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("Game cannot be null");
        }

        if (!game.hasStarted()) {
            game.startNextRound();
        }

        while (!game.isFinished()) {
            Round round = game.getCurrentRound();

            if (round.getStatus() == RoundStatus.FINISHED || round.getStatus() == RoundStatus.DEAD_HAND) {

                renderer.displayScores(game);

                if (!game.isFinished()) {
                    System.out.println("\nНачинается следующий раунд");
                    game.startNextRound();
                }

                continue;
            }

            playRound(game, round);
        }

        renderer.displayGameResult(game);
    }

    /**
     * Управляет ходами игроков в одном раунде.
     * Осуществляется ручное управление всеми 4 игроками.
     *
     * Перед каждым ходом игрок может сохранить игру или посмотреть JSON.
     *
     * @param game текущая партия
     * @param round текущий раунд
     */
    private void playRound(Game game, Round round) {

        while (round.getStatus() == RoundStatus.IN_PROGRESS) {

            handleSaveMenu(game);

            Player player = round.getCurrentPlayer();

            System.out.println("Ход игрока: " + player.getName());

            renderer.displayRound(round);
            renderer.displayPlayerHand(player);
            renderer.displayMelds(round, game.getTeams());

            boolean cardsDrawn = drawCards(round, game.getTeams());

            if (!cardsDrawn) {
                continue;
            }

            performMeldActions(round, player, game.getTeams());

            if (round.getStatus() == RoundStatus.IN_PROGRESS && !player.isHandEmpty()) {
                discardCard(round, player);
            }
        }

        renderer.displayEvents(round.getEvents());
    }


    /**
     * Предлагает сохранить игру или посмотреть содержимое JSON-файла.
     *
     * @param game текущая партия
     */
    private void handleSaveMenu(Game game) {

        while (true) {
                System.out.println("\n          СОХРАНЕНИЕ ИГРЫ ");
            System.out.println("1. Продолжить игру");
            System.out.println("2. Сохранить игру");
            System.out.println("3. Посмотреть JSON-файл");

            System.out.println();
            int choice = readInt("Выберите действие: ");

            switch (choice) {
                case 1 -> {
                    return;
                }

                case 2 -> {
                    GameSaveService saveService = new GameSaveService();

                    try {
                        saveService.save(game, SAVE_PATH);
                        System.out.println();
                        System.out.println("Игра успешно сохранена!");
                        System.out.println("Файл: " + SAVE_PATH.toAbsolutePath());
                    } catch (IOException | IllegalArgumentException exception) {
                        System.out.println("Ошибка сохранения: " + exception.getMessage());
                    }
                }

                case 3 -> {
                    try {
                        if (!Files.exists(SAVE_PATH)) {
                            System.out.println("Файл сохранения пока не существует.");
                            continue;
                        }

                        String json = Files.readString(SAVE_PATH);

                        System.out.println("           JSON СОХРАНЕНИЯ");
                        System.out.println(json);

                    } catch (IOException exception) {
                        System.out.println("Ошибка чтения файла: " + exception.getMessage());
                    }
                }

                default -> System.out.println("Неизвестная команда.");
            }
        }
    }

    /**
     * Предлагает взять карту из прикупа или всю стопку сброса.
     *
     * @param round текущий раунд
     * @param teams команды партии
     * @return true, если игрок взял карты и может продолжить ход
     */
    private boolean drawCards(Round round, List<Team> teams) {
        Player playerBeforeDraw = round.getCurrentPlayer();

        while (round.getStatus() == RoundStatus.IN_PROGRESS) {

            System.out.println("\nОткуда взять карты?");
            System.out.println("1. Взять одну карту из прикупа");
            System.out.println("2. Забрать всю стопку сброса");

            int choice = readInt("Выберите действие: ");

            try {
                switch (choice) {
                    case 1 -> {
                        round.drawFromDeck();

                        // При пустом прикупе механика может автоматически пропустить ход и передать его следующему игроку
                        if (round.getStatus() != RoundStatus.IN_PROGRESS) {
                            return false;
                        }

                        if (round.getCurrentPlayer() != playerBeforeDraw) {
                            System.out.println("Ход пропущен.");
                            return false;
                        }

                        System.out.println("Карта взята из прикупа.");
                        return true;
                    }

                    case 2 -> {
                        boolean taken = takeDiscardPile(round, teams);

                        if (taken) {
                            return true;
                        }
                    }

                    default -> System.out.println("Неизвестная команда. Попробуйте ещё раз.");
                }

            } catch (IllegalArgumentException | IllegalStateException exception) {
                System.out.println("Не удалось выполнить действие: " + exception.getMessage());
            }
        }

        return false;
    }

    /**
     * Позволяет забрать всю стопку сброса.
     *
     * Игрок выбирает достоинство комбинации, а если это разрешено правилами,
     * также может выбрать существующую комбинацию,
     * к которой будет добавлена верхняя карта стопки,
     * или если такой существующей комбинации нет = null,
     * то создать новую с этой верхней картой и еще двумя натуральными из руки.
     *
     * @param round текущий раунд
     * @param teams команды партии
     * @return true, если стопка успешно забрана
     */
    private boolean takeDiscardPile(Round round, List<Team> teams) {
        Card topCard = round.getTopDiscardCard();

        if (topCard == null) {
            System.out.println("Стопка сброса пуста.");
            return false;
        }

        System.out.println("Верхняя карта стопки: " + renderer.formatCard(topCard));

        List<Rank> availableRanks = Arrays.stream(Rank.values()).filter(rank -> rank != Rank.TWO && rank != Rank.THREE && rank != Rank.JOKER).filter(round::canTakeDiscardPile).toList();

        if (availableRanks.isEmpty()) {
            System.out.println("По текущим правилам забрать стопку нельзя.");
            return false;
        }

        System.out.println("\nДоступные достоинства комбинации:");

        for (int i = 0; i < availableRanks.size(); i++) {
            System.out.println((i + 1) + ". " + availableRanks.get(i));
        }

        int rankIndex = readInt("Выберите достоинство: ") - 1;

        if (rankIndex < 0 || rankIndex >= availableRanks.size()) {
            System.out.println("Некорректный номер.");
            return false;
        }

        Rank selectedRank = availableRanks.get(rankIndex);

        Player player = round.getCurrentPlayer();
        Team playerTeam = findPlayerTeam(player, teams);

        List<Meld> matchingMelds = round.getMelds(playerTeam).stream().filter(meld -> meld.getRank() == selectedRank).toList();

        Meld meldToExtend = null;

        long naturalCardsCount = player.getHand().stream().filter(card -> card.getRank() == selectedRank).filter(card -> !card.isWild()).count();

        boolean canCreateNewMeld = naturalCardsCount >= 2;
        boolean canExtendExistingMeld = !topCard.isWild() && !round.isDiscardPileFrozen() && !matchingMelds.isEmpty();

        if (canCreateNewMeld || canExtendExistingMeld) {
            System.out.println("\nКак использовать верхнюю карту?");

            if (canCreateNewMeld) {
                System.out.println("0. Создать новую комбинацию");
            }

            if (canExtendExistingMeld) {
                for (int i = 0; i < matchingMelds.size(); i++) {
                    System.out.println((i + 1) + ". Добавить к комбинации " + matchingMelds.get(i).getCards());
                }
            }

            int meldChoice = readInt("Выберите действие: ");

            if (meldChoice == 0 && canCreateNewMeld) {
                meldToExtend = null;
            } else if (meldChoice >= 1 && meldChoice <= matchingMelds.size() && canExtendExistingMeld) {
                meldToExtend = matchingMelds.get(meldChoice - 1);
            } else {
                System.out.println("Некорректный выбор.");
                return false;
            }
        }

        round.takeDiscardPile(selectedRank, meldToExtend);

        System.out.println("Вся стопка сброса успешно забрана.");
        return true;
    }

    /**
     * Предлагает игроку выложить новые комбинации
     * или добавить карты к уже существующим.
     *
     * @param round текущий раунд
     * @param player текущий игрок
     * @param teams команды партии
     */
    private void performMeldActions(Round round, Player player, List<Team> teams) {
        while (round.getStatus() == RoundStatus.IN_PROGRESS && !player.isHandEmpty()) {

            System.out.println("\nДействия с комбинациями:");
            System.out.println("1. Создать новую комбинацию");
            System.out.println("2. Добавить карты к существующей комбинации");
            System.out.println("3. Закончить выкладывание карт");

            int choice = readInt("Выберите действие: ");

            try {
                switch (choice) {
                    case 1 -> createMeld(round, player);
                    case 2 -> addCardsToMeld(round, player, teams);
                    case 3 -> {
                        return;
                    }
                    default -> {
                        System.out.println("Неизвестная команда.");
                        continue;
                    }
                }

                renderer.displayPlayerHand(player);
                renderer.displayMelds(round, teams);

            } catch (IllegalArgumentException | IllegalStateException exception) {
                System.out.println("Не удалось выполнить действие: " + exception.getMessage());
            }
        }
    }

    /**
     * Создаёт новую комбинацию.
     *
     * @param round текущий раунд
     * @param player текущий игрок
     */
    private void createMeld(Round round, Player player) {

        renderer.displayPlayerHand(player);

        List<Card> selectedCards = selectCards(player);

        if (selectedCards.size() < 3) {
            System.out.println("Для создания комбинации нужно минимум три карты.");
            return;
        }

        Rank meldRank = selectedCards.stream().filter(card -> !card.isWild()).map(Card::getRank).findFirst().orElseThrow(() -> new IllegalArgumentException("В комбинации должна быть натуральная карта."));
        Meld meld = new Meld(meldRank, selectedCards);

        round.createMeld(List.of(meld));

        System.out.println("Комбинация успешно выложена.");
    }

    /**
     * Добавляет выбранные карты к существующей комбинации команды.
     *
     * @param round текущий раунд
     * @param player текущий игрок
     * @param teams команды партии
     */
    private void addCardsToMeld(Round round, Player player, List<Team> teams) {
        Team playerTeam = findPlayerTeam(player, teams);
        List<Meld> melds = round.getMelds(playerTeam);

        if (melds.isEmpty()) {
            System.out.println("У вашей команды пока нет комбинаций.");
            return;
        }

        System.out.println("\nКомбинации вашей команды:");

        for (int i = 0; i < melds.size(); i++) {
            System.out.print((i + 1) + ". " + melds.get(i).getRank() + ": ");

            for (Card card : melds.get(i).getCards()) {
                System.out.print(renderer.formatCard(card) + " ");
            }

            System.out.println();
        }

        int meldIndex;

        while (true) {
            System.out.print("Выберите номер комбинации: ");
            String input = scanner.nextLine().trim();

            try {
                meldIndex = Integer.parseInt(input) - 1;

                if (meldIndex < 0 || meldIndex >= melds.size()) {
                    System.out.println("Комбинации с таким номером нет. Попробуйте ещё раз.");
                    continue;
                }

                break;

            } catch (NumberFormatException exception) {
                System.out.println("Комбинации с таким номером нет. Попробуйте ещё раз.");
            }
        }

        renderer.displayPlayerHand(player);

        List<Card> selectedCards = selectCards(player);

        if (selectedCards.isEmpty()) {
            System.out.println("Карты не выбраны.");
            return;
        }

        round.addCardsToExistingMeld(selectedCards, melds.get(meldIndex));

        System.out.println("Карты успешно добавлены.");
    }

    /**
     * Предлагает выбрать карту для сброса.
     *
     * @param round текущий раунд
     * @param player текущий игрок
     */
    private void discardCard(Round round, Player player) {

        while (!player.isHandEmpty() && round.getStatus() == RoundStatus.IN_PROGRESS) {

            renderer.displayPlayerHand(player);

            int cardIndex = readInt("Введите номер карты для сброса: ") - 1;

            List<Card> hand = player.getSortedHand();

            if (cardIndex < 0 || cardIndex >= hand.size()) {
                System.out.println("Некорректный номер карты.");
                continue;
            }

            try {
                round.discardCard(hand.get(cardIndex));
                System.out.println("Карта сброшена.");
                return;

            } catch (IllegalArgumentException | IllegalStateException exception) {
                System.out.println("Не удалось сбросить карту: " + exception.getMessage());
            }
        }
    }

    /**
     * Позволяет выбрать несколько карт из руки игрока.
     *
     * Номера карт вводятся через пробел.
     * Например: 1 3 5
     *
     * @param player текущий игрок
     * @return список выбранных карт
     */
    private List<Card> selectCards(Player player) {

        List<Card> hand = player.getSortedHand();

        System.out.println("Введите номера карт через пробел (например: 1 2 3):");

        String input = scanner.nextLine().trim();

        if (input.isEmpty()) {
            throw new IllegalArgumentException("Карты не выбраны.");
        }

        String[] indexes = input.split("\\s+");
        List<Card> selectedCards = new ArrayList<>();

        for (String indexText : indexes) {
            int index;

            try {
                index = Integer.parseInt(indexText) - 1;
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Нужно вводить номера карт.");
            }

            if (index < 0 || index >= hand.size()) {
                throw new IllegalArgumentException("Номер карты вне диапазона.");
            }

            Card card = hand.get(index);

            if (selectedCards.contains(card)) {
                throw new IllegalArgumentException("Одна карта выбрана несколько раз.");
            }

            selectedCards.add(card);
        }

        return selectedCards;
    }

    /**
     * Находит команду, в которой состоит игрок.
     *
     * @param player игрок
     * @param teams список команд
     * @return команда игрока
     */
    private Team findPlayerTeam(Player player, List<Team> teams) {
        return teams.stream().filter(team -> team.getPlayers().contains(player)).findFirst().orElseThrow(() -> new IllegalStateException("Player does not belong to any team."));
    }

    /**
     * Считывает целое число из консоли.
     *
     * @param message сообщение пользователю
     * @return введённое целое число
     */
    private int readInt(String message) {

        while (true) {
            System.out.print(message);
            String input = scanner.nextLine();

            try {
                return Integer.parseInt(input.trim());
            } catch (NumberFormatException exception) {
                System.out.println("Введите целое число.");
            }
        }
    }
}
