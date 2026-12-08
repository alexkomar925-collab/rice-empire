package com.riceempire.service;

import com.riceempire.model.ActionResult;
import com.riceempire.model.ActionType;
import com.riceempire.model.Cell;
import com.riceempire.model.Faction;
import com.riceempire.model.GameConfig;
import com.riceempire.model.GameState;
import com.riceempire.model.Owner;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Сервис игровой логики: инициализация карты, выполнение приказов,
 * расчет экономики в конце дня и проверка победы.
 */
public class EconomyService {

    private static final Logger LOGGER = LogManager.getLogger(EconomyService.class);

    /**
     * Создает новую игровую партию на симметричной карте.
     *
     * @return начальное состояние игры
     */
    public GameState createNewGame() {
        Cell[][] grid = createSymmetricGrid(GameConfig.GRID_SIZE);
        Faction player = Faction.createInitial(Owner.PLAYER, "Игрок");
        Faction ai = Faction.createInitial(Owner.AI, "ИИ");
        GameState state = new GameState(grid, player, ai);
        state.addLog("Партия началась. Цель — захватить "
                + GameConfig.requiredCellsToWin(GameConfig.GRID_SIZE) + " из "
                + (GameConfig.GRID_SIZE * GameConfig.GRID_SIZE) + " клеток.");
        state.recordSnapshot(countTerritories(state, Owner.PLAYER), countTerritories(state, Owner.AI));
        LOGGER.info("Создана новая партия на поле {}x{}", GameConfig.GRID_SIZE, GameConfig.GRID_SIZE);
        return state;
    }

    /**
     * Формирует симметричную карту с равными условиями для Игрока и ИИ.
     *
     * @param size размер стороны квадратного поля
     * @return двумерный массив клеток
     */
    private Cell[][] createSymmetricGrid(int size) {
        Cell[][] grid = new Cell[size][size];
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                Owner owner = resolveStartOwner(row, col, size);
                int required = owner == Owner.NEUTRAL ? calculateCellCost(row, col, size) : 0;
                grid[row][col] = new Cell(row, col, required, owner);
            }
        }
        return grid;
    }

    /**
     * Определяет стартового владельца клетки (ИИ сверху слева, Игрок снизу справа).
     *
     * @param row  строка
     * @param col  столбец
     * @param size размер карты
     * @return владелец клетки
     */
    private Owner resolveStartOwner(int row, int col, int size) {
        if (row == 0 && col == 0) {
            return Owner.AI;
        }
        if (row == size - 1 && col == size - 1) {
            return Owner.PLAYER;
        }
        return Owner.NEUTRAL;
    }

    /**
     * Вычисляет симметричное требование по крестьянам для нейтральной клетки (3, 5, 7, 8, 9).
     *
     * @param row  строка
     * @param col  столбец
     * @param size размер карты
     * @return число крестьян, необходимое для освоения
     */
    private int calculateCellCost(int row, int col, int size) {
        int distAi = row + col;
        int distPlayer = (size - 1 - row) + (size - 1 - col);
        int minDist = Math.min(distAi, distPlayer);
        if (minDist <= 3) {
            return 1 + minDist * 2;
        }
        return (row == size / 2 && col == size / 2) ? 9 : 8;
    }

    /**
     * Подсчитывает количество клеток под контролем стороны с помощью Stream API.
     *
     * @param state состояние игры
     * @param owner сторона конфликта
     * @return число контролируемых клеток
     */
    public int countTerritories(GameState state, Owner owner) {
        return (int) state.streamCells()
                .filter(cell -> cell.getOwner() == owner)
                .count();
    }

    /**
     * Возвращает отсортированный список нейтральных клеток, смежных с владениями стороны.
     *
     * @param state состояние игры
     * @param owner сторона конфликта
     * @return список доступных к освоению клеток
     */
    public List<Cell> getClaimableCells(GameState state, Owner owner) {
        return state.streamCells()
                .filter(cell -> cell.getOwner() == Owner.NEUTRAL)
                .filter(cell -> isAdjacentToOwner(state, cell, owner))
                .sorted(Comparator.comparingInt(Cell::getRequiredPeasants))
                .collect(Collectors.toList());
    }

    /**
     * Проверяет, граничит ли клетка по горизонтали или вертикали с территорией стороны.
     *
     * @param state состояние игры
     * @param cell  проверяемая клетка
     * @param owner сторона конфликта
     * @return {@code true}, если клетка смежная
     */
    public boolean isAdjacentToOwner(GameState state, Cell cell, Owner owner) {
        return state.streamCells()
                .filter(other -> other.getOwner() == owner)
                .anyMatch(other -> Math.abs(other.getRow() - cell.getRow())
                        + Math.abs(other.getCol() - cell.getCol()) == 1);
    }

    /**
     * Проверяет, хватает ли фракции ресурсов и крестьян для постройки дома.
     *
     * @param faction фракция
     * @return {@code true}, если постройка возможна
     */
    public boolean canBuildHouse(Faction faction) {
        return faction.getRice() >= GameConfig.HOUSE_RICE_COST
                && faction.getWater() >= GameConfig.HOUSE_WATER_COST
                && faction.getPeasants() >= GameConfig.HOUSE_PEASANT_COST;
    }

    /**
     * Проверяет, может ли фракция выполнить полив риса.
     *
     * @param faction фракция
     * @return {@code true}, если воды достаточно и полив еще не выполнен
     */
    public boolean canWaterRice(Faction faction) {
        return faction.getWater() >= GameConfig.WATER_RICE_COST && !faction.isWateredBoost();
    }

    /**
     * Проверяет, хватает ли фракции крестьян, риса и воды для освоения клетки.
     *
     * @param faction фракция
     * @param cell    целевая клетка
     * @return {@code true}, если все требования выполнены
     */
    public boolean canAffordClaim(Faction faction, Cell cell) {
        int req = cell.getRequiredPeasants();
        return faction.getPeasants() >= req
                && faction.getRice() >= GameConfig.claimRiceCost(req)
                && faction.getWater() >= GameConfig.claimWaterCost(req);
    }

    /**
     * Выполняет выбранный приказ указанной фракции.
     *
     * @param state   состояние игры
     * @param faction активная фракция
     * @param action  тип приказа
     * @param target  целевая клетка (для освоения территории)
     * @return результат выполнения приказа
     */
    public ActionResult executeAction(GameState state, Faction faction, ActionType action, Cell target) {
        if (state.isGameOver()) {
            return new ActionResult(false, "Партия уже завершена.");
        }
        return switch (action) {
            case GATHER_WATER -> performGatherWater(state, faction);
            case WATER_RICE -> performWaterRice(state, faction);
            case BUILD_HOUSE -> performBuildHouse(state, faction);
            case CLAIM_TERRITORY -> performClaimTerritory(state, faction, target);
        };
    }

    /**
     * Выполняет приказ «Набрать воды».
     *
     * @param state   состояние игры
     * @param faction активная фракция
     * @return результат действия
     */
    private ActionResult performGatherWater(GameState state, Faction faction) {
        int gain = GameConfig.WATER_GATHER_BASE + faction.getPeasants() * GameConfig.WATER_GATHER_PER_PEASANT;
        faction.addWater(gain);
        String msg = faction.getName() + " набрал(а) +" + gain + " воды.";
        recordActionLog(state, msg);
        return new ActionResult(true, msg);
    }

    /**
     * Выполняет приказ «Полить рис».
     *
     * @param state   состояние игры
     * @param faction активная фракция
     * @return результат действия
     */
    private ActionResult performWaterRice(GameState state, Faction faction) {
        if (faction.isWateredBoost()) {
            return new ActionResult(false, "Поля уже политы в этот день.");
        }
        if (faction.getWater() < GameConfig.WATER_RICE_COST) {
            return new ActionResult(false, "Недостаточно воды для полива (нужно "
                    + GameConfig.WATER_RICE_COST + ").");
        }
        faction.spendWater(GameConfig.WATER_RICE_COST);
        faction.setWateredBoost(true);
        String msg = faction.getName() + " полил(а) рисовые поля (-"
                + GameConfig.WATER_RICE_COST + " воды, рост x3 + 3).";
        recordActionLog(state, msg);
        return new ActionResult(true, msg);
    }

    /**
     * Выполняет приказ «Построить дом крестьянина».
     *
     * @param state   состояние игры
     * @param faction активная фракция
     * @return результат действия
     */
    private ActionResult performBuildHouse(GameState state, Faction faction) {
        if (!canBuildHouse(faction)) {
            return new ActionResult(false, "Нужно: " + GameConfig.HOUSE_RICE_COST + " риса, "
                    + GameConfig.HOUSE_WATER_COST + " воды и " + GameConfig.HOUSE_PEASANT_COST + " крестьянин.");
        }
        faction.spendRice(GameConfig.HOUSE_RICE_COST);
        faction.spendWater(GameConfig.HOUSE_WATER_COST);
        faction.spendPeasants(GameConfig.HOUSE_PEASANT_COST);
        faction.addHouse();
        String msg = faction.getName() + " построил(а) дом крестьянина (домов: "
                + faction.getHouses() + ", лимит крестьян: "
                + GameConfig.maxPeasants(faction.getHouses()) + ").";
        recordActionLog(state, msg);
        return new ActionResult(true, msg);
    }

    /**
     * Выполняет попытку освоения нейтральной смежной территории (-1 крестьянин, рис и вода).
     *
     * @param state   состояние игры
     * @param faction активная фракция
     * @param target  целевая клетка
     * @return результат попытки освоения
     */
    private ActionResult performClaimTerritory(GameState state, Faction faction, Cell target) {
        if (target == null) {
            return new ActionResult(false, "Сначала выберите нейтральную клетку на карте.");
        }
        if (target.getOwner() != Owner.NEUTRAL) {
            return new ActionResult(false, "Эта клетка уже занята стороной: "
                    + target.getOwner().getDisplayName() + ".");
        }
        if (!isAdjacentToOwner(state, target, faction.getOwner())) {
            return new ActionResult(false, "Можно осваивать только соседние клетки (выделены золотой рамкой).");
        }
        int required = target.getRequiredPeasants();
        if (faction.getPeasants() < required) {
            String failMsg = faction.getName() + ": неудачная попытка освоить клетку ("
                    + (target.getRow() + 1) + ", " + (target.getCol() + 1)
                    + ") — нужно крестьян: " + required + ", есть: " + faction.getPeasants() + ".";
            recordActionLog(state, failMsg);
            return new ActionResult(true, failMsg);
        }
        int riceCost = GameConfig.claimRiceCost(required);
        int waterCost = GameConfig.claimWaterCost(required);
        if (faction.getRice() < riceCost || faction.getWater() < waterCost) {
            return new ActionResult(false, "Не хватает ресурсов для освоения: нужно "
                    + riceCost + " риса и " + waterCost + " воды.");
        }
        faction.spendPeasants(GameConfig.CLAIM_PEASANT_COST);
        faction.spendRice(riceCost);
        faction.spendWater(waterCost);
        target.setOwner(faction.getOwner());
        String okMsg = faction.getName() + " освоил(а) клетку ("
                + (target.getRow() + 1) + ", " + (target.getCol() + 1)
                + ") (-" + GameConfig.CLAIM_PEASANT_COST + " крестьянин, -"
                + riceCost + " риса, -" + waterCost + " воды).";
        recordActionLog(state, okMsg);
        return new ActionResult(true, okMsg);
    }

    /**
     * Выполняет фазу конца дня: прирост крестьян, сбор и рост риса, проверку победы.
     *
     * @param state текущее состояние игры
     */
    public void endDay(GameState state) {
        if (state.isGameOver()) {
            return;
        }
        processFactionEndOfDay(state, state.getPlayer());
        processFactionEndOfDay(state, state.getAi());
        checkVictory(state);
        state.incrementDay();
        int playerTerritories = countTerritories(state, Owner.PLAYER);
        int aiTerritories = countTerritories(state, Owner.AI);
        state.recordSnapshot(playerTerritories, aiTerritories);
    }

    /**
     * Обновляет экономику одной фракции в конце игрового дня.
     *
     * @param state   состояние игры
     * @param faction обновляемая фракция
     */
    private void processFactionEndOfDay(GameState state, Faction faction) {
        int newPeasants = applyPeasantGrowth(faction);
        int harvested = faction.harvestFromField(faction.getPeasants() * GameConfig.HARVEST_PER_PEASANT);
        int growth = applyRiceGrowth(state, faction);

        LOGGER.debug("Конец дня для {}: +{} крестьян, собрано {} риса, выросло {} риса",
                faction.getName(), newPeasants, harvested, growth);
    }

    /**
     * Добавляет крестьян от домов с учетом лимита жилья.
     *
     * @param faction фракция
     * @return число фактически появившихся крестьян
     */
    private int applyPeasantGrowth(Faction faction) {
        int cap = GameConfig.maxPeasants(faction.getHouses());
        int freeSlots = Math.max(0, cap - faction.getPeasants());
        int created = Math.min(faction.getHouses() * GameConfig.PEASANTS_PER_HOUSE, freeSlots);
        faction.addPeasants(created);
        return created;
    }

    /**
     * Выращивает новый рис на полях фракции с учетом полива.
     *
     * @param state   состояние игры
     * @param faction фракция
     * @return прирост риса на полях
     */
    private int applyRiceGrowth(GameState state, Faction faction) {
        int territories = countTerritories(state, faction.getOwner());
        int baseGrowth = GameConfig.BASE_RICE_GROWTH + territories * GameConfig.TERRITORY_RICE_BONUS;
        int growth = faction.isWateredBoost()
                ? baseGrowth * GameConfig.WATERED_GROWTH_MULTIPLIER + GameConfig.WATERED_GROWTH_BONUS
                : baseGrowth;
        faction.addFieldRice(growth);
        faction.setWateredBoost(false);
        return growth;
    }

    /**
     * Проверяет достижение порога победы (50% и более клеток поля).
     *
     * @param state состояние игры
     */
    private void checkVictory(GameState state) {
        int goal = GameConfig.requiredCellsToWin(state.getGridSize());
        int playerCount = countTerritories(state, Owner.PLAYER);
        int aiCount = countTerritories(state, Owner.AI);

        if (playerCount >= goal) {
            state.setWinner(Owner.PLAYER);
            recordActionLog(state, "ПОБЕДА ИГРОКА! Захвачено " + playerCount + " клеток.");
        } else if (aiCount >= goal) {
            state.setWinner(Owner.AI);
            recordActionLog(state, "ПОБЕДА ИИ! Соперник захватил " + aiCount + " клеток.");
        }
    }

    /**
     * Записывает событие одновременно в журнал игры и в Log4j2.
     *
     * @param state   состояние игры
     * @param message текст события
     */
    private void recordActionLog(GameState state, String message) {
        state.addLog(message);
        LOGGER.info("День {} | {}", state.getCurrentDay(), message);
    }
}
