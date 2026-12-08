package com.riceempire.ui;

import com.riceempire.ai.AiStrategy;
import com.riceempire.model.ActionResult;
import com.riceempire.model.ActionType;
import com.riceempire.model.Cell;
import com.riceempire.model.Faction;
import com.riceempire.model.GameConfig;
import com.riceempire.model.GameState;
import com.riceempire.model.Owner;
import com.riceempire.service.EconomyService;
import com.riceempire.storage.GameStorage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.List;

/**
 * Контроллер графического интерфейса JavaFX, связывающий экран с игровой логикой.
 */
public class GameController {

    private static final Logger LOGGER = LogManager.getLogger(GameController.class);

    private final Stage stage;
    private final EconomyService economyService;
    private final AiStrategy aiStrategy;
    private final GameStorage gameStorage;

    private final BorderPane root;
    private final GridPane boardGrid;
    private final ListView<String> logListView;

    private final Label dayLabel;
    private final Label scoreLabel;
    private final Label playerStatsLabel;
    private final Label aiStatsLabel;
    private final Label selectedCellLabel;

    private final Button gatherWaterBtn;
    private final Button waterRiceBtn;
    private final Button claimTerritoryBtn;
    private final Button buildHouseBtn;

    private GameState gameState;
    private Cell selectedCell;

    /**
     * Инициализирует контроллер, сервисы и строит интерфейс игры.
     *
     * @param stage главное окно приложения
     */
    public GameController(Stage stage) {
        this.stage = stage;
        this.economyService = new EconomyService();
        this.aiStrategy = new AiStrategy();
        this.gameStorage = new GameStorage();

        this.root = new BorderPane();
        this.boardGrid = new GridPane();
        this.logListView = new ListView<>();

        this.dayLabel = new Label();
        this.scoreLabel = new Label();
        this.playerStatsLabel = new Label();
        this.aiStatsLabel = new Label();
        this.selectedCellLabel = new Label();

        this.gatherWaterBtn = new Button();
        this.waterRiceBtn = new Button();
        this.claimTerritoryBtn = new Button();
        this.buildHouseBtn = new Button();

        buildLayout();
        startNewGame();
    }

    /**
     * Возвращает корневой узел сцены.
     *
     * @return контейнер {@link BorderPane}
     */
    public Parent getRoot() {
        return root;
    }

    /**
     * Собирает основные панели интерфейса.
     */
    private void buildLayout() {
        root.setTop(buildTopBar());
        root.setLeft(buildLeftPanel());
        root.setCenter(buildCenterBoard());
        root.setRight(buildRightPanel());
    }

    /**
     * Создает верхнюю панель заголовка, счетчика дней и кнопок управления партией.
     *
     * @return контейнер верхней панели
     */
    private HBox buildTopBar() {
        Label title = new Label("Рисовая Империя");
        title.getStyleClass().add("app-title");
        dayLabel.getStyleClass().add("day-badge");
        scoreLabel.getStyleClass().add("score-badge");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button newGameBtn = createToolbarButton("Новая игра", this::startNewGame);
        Button saveBtn = createToolbarButton("Сохранить", this::handleSave);
        Button loadBtn = createToolbarButton("Загрузить", this::handleLoad);
        Button chartsBtn = createToolbarButton("Графики", this::handleShowCharts);

        HBox bar = new HBox(12, title, dayLabel, scoreLabel, spacer, newGameBtn, saveBtn, loadBtn, chartsBtn);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("top-bar");
        return bar;
    }

    /**
     * Создает стилизованную кнопку для верхней панели.
     *
     * @param text   текст кнопки
     * @param action обработчик нажатия
     * @return кнопка JavaFX
     */
    private Button createToolbarButton(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("toolbar-btn");
        button.setOnAction(event -> action.run());
        return button;
    }

    /**
     * Создает левую панель со статистикой Игрока, ИИ и памяткой по правилам экономики.
     *
     * @return контейнер левой панели
     */
    private VBox buildLeftPanel() {
        VBox playerCard = createStatCard("Ваши владения (низ-право)", "card-title", playerStatsLabel);
        VBox aiCard = createStatCard("Соперник ИИ (верх-лево)", "ai-title", aiStatsLabel);
        VBox rulesCard = buildRulesCard();

        VBox left = new VBox(14, playerCard, aiCard, rulesCard);
        left.setPadding(new Insets(16));
        left.setPrefWidth(295);
        return left;
    }

    /**
     * Создает справочную карточку с правилами экономики.
     *
     * @return контейнер карточки правил
     */
    private VBox buildRulesCard() {
        Label title = new Label("Правила экономики");
        title.getStyleClass().add("rules-title");
        Label rules = new Label(
                "• Дом крестьянина: +1 крестьянин в день, лимит +3 крестьянина.\n"
                        + "• Сбор урожая: 3 риса за каждого крестьянина.\n"
                        + "• Полив риса: рост на полях x3 + 3 в конце дня.\n"
                        + "• Освоение клетки: -1 крестьянин, рис и вода."
        );
        rules.getStyleClass().add("rules-text");
        rules.setWrapText(true);
        VBox card = new VBox(6, title, rules);
        card.getStyleClass().add("card");
        return card;
    }

    /**
     * Создает карточку показателей фракции.
     *
     * @param titleText  заголовок карточки
     * @param titleStyle CSS-класс заголовка
     * @param bodyLabel  метка с текстом статистики
     * @return контейнер карточки
     */
    private VBox createStatCard(String titleText, String titleStyle, Label bodyLabel) {
        Label title = new Label(titleText);
        title.getStyleClass().add(titleStyle);
        bodyLabel.getStyleClass().add("stat-label");
        bodyLabel.setWrapText(true);
        VBox card = new VBox(8, title, bodyLabel);
        card.getStyleClass().add("card");
        return card;
    }

    /**
     * Создает центральную область с интерактивной картой 5x5 и легендой.
     *
     * @return контейнер центральной панели
     */
    private VBox buildCenterBoard() {
        boardGrid.setHgap(8);
        boardGrid.setVgap(8);
        boardGrid.setAlignment(Pos.CENTER);

        Label legend = new Label("Зеленый — ваши территории | Красный — ИИ | Золотая рамка — доступно к освоению");
        legend.getStyleClass().add("stat-label");

        selectedCellLabel.getStyleClass().add("score-badge");

        VBox center = new VBox(14, legend, boardGrid, selectedCellLabel);
        center.setAlignment(Pos.CENTER);
        center.setPadding(new Insets(14));
        return center;
    }

    /**
     * Создает правую панель приказов и журнала событий.
     *
     * @return контейнер правой панели
     */
    private VBox buildRightPanel() {
        Label actionsTitle = new Label("Приказ на день (1 ход)");
        actionsTitle.getStyleClass().add("card-title");

        configureActionButton(gatherWaterBtn, "action-btn-secondary", ActionType.GATHER_WATER);
        configureActionButton(waterRiceBtn, "action-btn-secondary", ActionType.WATER_RICE);
        configureActionButton(claimTerritoryBtn, "action-btn-warn", ActionType.CLAIM_TERRITORY);
        configureActionButton(buildHouseBtn, "action-btn", ActionType.BUILD_HOUSE);

        VBox actionBox = new VBox(8, actionsTitle, gatherWaterBtn, waterRiceBtn, claimTerritoryBtn, buildHouseBtn);
        actionBox.getStyleClass().add("card");

        Label logTitle = new Label("Журнал событий");
        logTitle.getStyleClass().add("card-title");
        logListView.getStyleClass().add("log-list");
        VBox.setVgrow(logListView, Priority.ALWAYS);

        VBox right = new VBox(14, actionBox, logTitle, logListView);
        right.setPadding(new Insets(16));
        right.setPrefWidth(325);
        return right;
    }

    /**
     * Настраивает внешний вид и обработчик кнопки приказа.
     *
     * @param button     кнопка приказа
     * @param styleClass CSS-класс кнопки
     * @param actionType тип игрового приказа
     */
    private void configureActionButton(Button button, String styleClass, ActionType actionType) {
        button.getStyleClass().add(styleClass);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setWrapText(true);
        button.setOnAction(event -> handlePlayerAction(actionType));
    }

    /**
     * Запускает новую партию и сбрасывает выбор клетки.
     */
    private void startNewGame() {
        gameState = economyService.createNewGame();
        selectedCell = null;
        refreshUi();
    }

    /**
     * Обрабатывает ход игрока, запускает ответный ход ИИ и фазу конца дня.
     *
     * @param actionType выбранный игроком приказ
     */
    private void handlePlayerAction(ActionType actionType) {
        try {
            ActionResult playerResult = economyService.executeAction(
                    gameState, gameState.getPlayer(), actionType, selectedCell);
            if (!playerResult.isTurnConsumed()) {
                showInfo("Невозможно выполнить приказ", playerResult.getMessage());
                return;
            }
            if (!gameState.isGameOver()) {
                AiStrategy.AiDecision decision = aiStrategy.chooseAction(gameState, economyService);
                economyService.executeAction(gameState, gameState.getAi(),
                        decision.getAction(), decision.getTargetCell());
                economyService.endDay(gameState);
            }
            selectedCell = null;
            refreshUi();
            if (gameState.isGameOver()) {
                showVictoryDialog();
            }
        } catch (Exception ex) {
            LOGGER.error("Непредвиденная ошибка при обработке хода", ex);
            showError("Ошибка хода", "Произошла ошибка при выполнении действия: " + ex.getMessage());
        }
    }

    /**
     * Обновляет все элементы интерфейса в соответствии с текущим состоянием игры.
     */
    private void refreshUi() {
        refreshHeader();
        refreshStats();
        refreshBoard();
        refreshActionButtons();
        refreshLog();
    }

    /**
     * Обновляет счетчик дней и прогресс захвата карты.
     */
    private void refreshHeader() {
        int goal = GameConfig.requiredCellsToWin(gameState.getGridSize());
        int playerTerr = economyService.countTerritories(gameState, Owner.PLAYER);
        int aiTerr = economyService.countTerritories(gameState, Owner.AI);
        dayLabel.setText("День " + gameState.getCurrentDay());
        scoreLabel.setText("Цель: " + goal + " клеток | Вы: " + playerTerr + " | ИИ: " + aiTerr);
    }

    /**
     * Обновляет текстовые карточки ресурсов Игрока и ИИ.
     */
    private void refreshStats() {
        playerStatsLabel.setText(formatFactionStats(gameState.getPlayer(), Owner.PLAYER));
        aiStatsLabel.setText(formatFactionStats(gameState.getAi(), Owner.AI));
    }

    /**
     * Форматирует показатели фракции в многострочный текст без сокращений.
     *
     * @param faction фракция
     * @param owner   сторона фракции
     * @return отформатированная статистика
     */
    private String formatFactionStats(Faction faction, Owner owner) {
        int territories = economyService.countTerritories(gameState, owner);
        int nextGrowth = GameConfig.BASE_RICE_GROWTH + territories * GameConfig.TERRITORY_RICE_BONUS;
        int cap = GameConfig.maxPeasants(faction.getHouses());
        String boost = faction.isWateredBoost() ? " (полит x3 + 3)" : "";
        return "Вода: " + faction.getWater()
                + "\nРис в амбаре: " + faction.getRice()
                + "\nРис на полях: " + faction.getFieldRice() + " (+" + nextGrowth + " в день)" + boost
                + "\nКрестьяне: " + faction.getPeasants() + " из " + cap
                + "\nДома крестьян: " + faction.getHouses() + " (+" + faction.getHouses() + " в день)"
                + "\nТерритории: " + territories;
    }

    /**
     * Перерисовывает сетку клеток игрового поля.
     */
    private void refreshBoard() {
        boardGrid.getChildren().clear();
        List<Cell> claimable = economyService.getClaimableCells(gameState, Owner.PLAYER);
        int size = gameState.getGridSize();

        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                Cell cell = gameState.getCell(row, col);
                Button cellBtn = createCellButton(cell, claimable.contains(cell));
                boardGrid.add(cellBtn, col, row);
            }
        }
        updateSelectedCellCaption();
    }

    /**
     * Создает стилизованную кнопку для одной клетки карты.
     *
     * @param cell      модель клетки
     * @param claimable {@code true}, если клетка смежна с территорией игрока
     * @return кнопка клетки
     */
    private Button createCellButton(Cell cell, boolean claimable) {
        Button button = new Button(formatCellText(cell));
        button.getStyleClass().add("cell-btn");
        applyCellStyle(button, cell, claimable);
        button.setTooltip(new Tooltip(buildCellTooltip(cell, claimable)));
        button.setOnAction(event -> {
            selectedCell = cell;
            refreshBoard();
            refreshActionButtons();
        });
        return button;
    }

    /**
     * Формирует полную надпись на клетке поля без сокращений.
     *
     * @param cell клетка
     * @return текст клетки
     */
    private String formatCellText(Cell cell) {
        String coords = "(" + (cell.getRow() + 1) + ", " + (cell.getCol() + 1) + ")";
        if (cell.getOwner() == Owner.PLAYER) {
            return coords + "\nВаша\nтерритория";
        }
        if (cell.getOwner() == Owner.AI) {
            return coords + "\nТерритория\nИИ";
        }
        int req = cell.getRequiredPeasants();
        return coords
                + "\nКрестьяне: " + req
                + "\nРис: " + GameConfig.claimRiceCost(req)
                + "\nВода: " + GameConfig.claimWaterCost(req);
    }

    /**
     * Назначает CSS-классы клетке в зависимости от владельца и выделения.
     *
     * @param button    кнопка клетки
     * @param cell      модель клетки
     * @param claimable доступность к освоению
     */
    private void applyCellStyle(Button button, Cell cell, boolean claimable) {
        if (cell.getOwner() == Owner.PLAYER) {
            button.getStyleClass().add("cell-player");
        } else if (cell.getOwner() == Owner.AI) {
            button.getStyleClass().add("cell-ai");
        } else if (claimable) {
            button.getStyleClass().add("cell-claimable");
        } else {
            button.getStyleClass().add("cell-neutral");
        }
        if (selectedCell == cell) {
            button.getStyleClass().add("cell-selected");
        }
    }

    /**
     * Создает всплывающую подсказку с параметрами клетки.
     *
     * @param cell      клетка
     * @param claimable признак смежности с территорией игрока
     * @return текст справки по клетке
     */
    private String buildCellTooltip(Cell cell, boolean claimable) {
        if (cell.getOwner() != Owner.NEUTRAL) {
            return "Владелец: " + cell.getOwner().getDisplayName();
        }
        int req = cell.getRequiredPeasants();
        String adjacency = claimable ? "Смежная клетка." : "Не граничит с вашими территориями.";
        return adjacency + " Нужно крестьян: " + req + " (расход: -1 крестьянин, -"
                + GameConfig.claimRiceCost(req) + " риса, -" + GameConfig.claimWaterCost(req) + " воды).";
    }

    /**
     * Обновляет подпись выбранной клетки под картой.
     */
    private void updateSelectedCellCaption() {
        if (selectedCell == null) {
            selectedCellLabel.setText("Клетка не выбрана (кликните по карте для освоения)");
            return;
        }
        String base = "Выбрана клетка (" + (selectedCell.getRow() + 1) + ", " + (selectedCell.getCol() + 1) + ") — "
                + selectedCell.getOwner().getDisplayName();
        if (selectedCell.getOwner() == Owner.NEUTRAL) {
            int req = selectedCell.getRequiredPeasants();
            base += " | нужно крестьян: " + req + " (расход: 1 крестьянин, "
                    + GameConfig.claimRiceCost(req) + " риса, " + GameConfig.claimWaterCost(req) + " воды)";
        }
        selectedCellLabel.setText(base);
    }

    /**
     * Обновляет тексты и доступность кнопок приказов.
     */
    private void refreshActionButtons() {
        Faction player = gameState.getPlayer();
        boolean disabled = gameState.isGameOver();
        int waterGain = GameConfig.WATER_GATHER_BASE + player.getPeasants() * GameConfig.WATER_GATHER_PER_PEASANT;

        gatherWaterBtn.setText("Набрать воды (+" + waterGain + " воды)");
        waterRiceBtn.setText("Полить рис (-" + GameConfig.WATER_RICE_COST + " воды, рост x3 + 3)");
        claimTerritoryBtn.setText(buildClaimButtonText());
        buildHouseBtn.setText("Построить дом (-" + GameConfig.HOUSE_RICE_COST + " риса, -"
                + GameConfig.HOUSE_WATER_COST + " воды, -" + GameConfig.HOUSE_PEASANT_COST
                + " крестьянин, лимит +" + GameConfig.PEASANTS_PER_HOUSE_CAP + ")");

        gatherWaterBtn.setDisable(disabled);
        waterRiceBtn.setDisable(disabled);
        claimTerritoryBtn.setDisable(disabled);
        buildHouseBtn.setDisable(disabled);
    }

    /**
     * Формирует текст кнопки освоения территории с учетом выбранной клетки.
     *
     * @return надпись на кнопке
     */
    private String buildClaimButtonText() {
        if (selectedCell != null && selectedCell.getOwner() == Owner.NEUTRAL) {
            int req = selectedCell.getRequiredPeasants();
            return "Освоить клетку (" + (selectedCell.getRow() + 1) + ", " + (selectedCell.getCol() + 1)
                    + "): -1 крестьянин, -" + GameConfig.claimRiceCost(req) + " риса, -"
                    + GameConfig.claimWaterCost(req) + " воды";
        }
        return "Освоить выбранную территорию";
    }

    /**
     * Обновляет список событий и прокручивает его к последней записи.
     */
    private void refreshLog() {
        logListView.getItems().setAll(gameState.getEventLog());
        if (!logListView.getItems().isEmpty()) {
            logListView.scrollTo(logListView.getItems().size() - 1);
        }
    }

    /**
     * Открывает диалог сохранения игры в JSON-файл.
     */
    private void handleSave() {
        FileChooser chooser = createJsonChooser("Сохранить партию");
        chooser.setInitialFileName("rice-empire-save.json");
        File file = chooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }
        try {
            gameStorage.save(gameState, file.toPath());
            showInfo("Сохранение выполнено", "Партия сохранена в файл:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            LOGGER.error("Ошибка сохранения партии", ex);
            showError("Ошибка сохранения", ex.getMessage());
        }
    }

    /**
     * Открывает диалог загрузки сохраненной игры из JSON-файла.
     */
    private void handleLoad() {
        FileChooser chooser = createJsonChooser("Загрузить партию");
        File file = chooser.showOpenDialog(stage);
        if (file == null) {
            return;
        }
        try {
            gameState = gameStorage.load(file.toPath());
            selectedCell = null;
            refreshUi();
            showInfo("Загрузка выполнена", "Партия успешно восстановлена (День "
                    + gameState.getCurrentDay() + ").");
        } catch (Exception ex) {
            LOGGER.error("Ошибка загрузки партии", ex);
            showError("Ошибка загрузки", ex.getMessage());
        }
    }

    /**
     * Создает настроенный {@link FileChooser} для JSON-файлов.
     *
     * @param title заголовок окна выбора файла
     * @return экземпляр {@link FileChooser}
     */
    private FileChooser createJsonChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON сохранения (*.json)", "*.json"));
        return chooser;
    }

    /**
     * Открывает модальное окно графиков по дням.
     */
    private void handleShowCharts() {
        try {
            ChartDialog.show(stage, gameState.getHistory());
        } catch (Exception ex) {
            LOGGER.error("Ошибка построения графиков", ex);
            showError("Ошибка графиков", "Не удалось отобразить графики: " + ex.getMessage());
        }
    }

    /**
     * Отображает итоговое окно при победе одной из сторон.
     */
    private void showVictoryDialog() {
        String title = gameState.getWinner() == Owner.PLAYER ? "Победа!" : "Поражение";
        String text = gameState.getWinner() == Owner.PLAYER
                ? "Поздравляем! Вы захватили 50% карты за " + (gameState.getCurrentDay() - 1) + " дн."
                : "ИИ первым захватил 50% карты. Попробуйте лучше сочетать полив, дома и экспансию!";
        showInfo(title, text);
    }

    /**
     * Показывает информационное диалоговое окно.
     *
     * @param title   заголовок окна
     * @param message текст сообщения
     */
    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(stage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Показывает диалоговое окно об ошибке.
     *
     * @param title   заголовок окна
     * @param message текст ошибки
     */
    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
