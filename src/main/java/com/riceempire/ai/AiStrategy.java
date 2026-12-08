package com.riceempire.ai;

import com.riceempire.model.ActionType;
import com.riceempire.model.Cell;
import com.riceempire.model.Faction;
import com.riceempire.model.GameConfig;
import com.riceempire.model.GameState;
import com.riceempire.model.Owner;
import com.riceempire.service.EconomyService;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Стратегия принятия решений компьютерного соперника (ИИ),
 * сбалансированно использующая набор воды, полив, постройку домов и освоение клеток.
 */
public class AiStrategy {

    private static final int EARLY_HOUSES = 2;
    private static final int LATE_HOUSES = 3;

    /**
     * Неизменяемое решение ИИ на текущий ход.
     */
    public static final class AiDecision {

        private final ActionType action;
        private final Cell targetCell;

        /**
         * Создает решение ИИ.
         *
         * @param action     выбранный приказ
         * @param targetCell целевая клетка или {@code null}
         */
        public AiDecision(ActionType action, Cell targetCell) {
            this.action = action;
            this.targetCell = targetCell;
        }

        /**
         * Возвращает выбранный приказ.
         *
         * @return тип действия
         */
        public ActionType getAction() {
            return action;
        }

        /**
         * Возвращает целевую клетку для освоения.
         *
         * @return клетка или {@code null}
         */
        public Cell getTargetCell() {
            return targetCell;
        }
    }

    /**
     * Выбирает оптимальное действие ИИ на текущий игровой день.
     *
     * @param state   текущее состояние игры
     * @param economy сервис экономической логики
     * @return решение ИИ на ход
     */
    public AiDecision chooseAction(GameState state, EconomyService economy) {
        Faction ai = state.getAi();
        int goal = GameConfig.requiredCellsToWin(state.getGridSize());
        int aiTerritories = economy.countTerritories(state, Owner.AI);
        List<Cell> claimable = economy.getClaimableCells(state, Owner.AI);
        Optional<Cell> bestAffordable = findBestAffordableCell(state, economy, ai, claimable);

        if (bestAffordable.isPresent() && aiTerritories + 1 >= goal) {
            return new AiDecision(ActionType.CLAIM_TERRITORY, bestAffordable.get());
        }
        if (needsMoreHouses(ai, claimable, aiTerritories)) {
            if (economy.canBuildHouse(ai) && ai.getPeasants() >= 2) {
                return new AiDecision(ActionType.BUILD_HOUSE, null);
            }
            if (isBlockedByCap(ai, claimable) || bestAffordable.isEmpty()) {
                return prepareForTarget(economy, ai, GameConfig.HOUSE_RICE_COST, GameConfig.HOUSE_WATER_COST);
            }
        }
        if (bestAffordable.isPresent()) {
            return new AiDecision(ActionType.CLAIM_TERRITORY, bestAffordable.get());
        }
        return prepareForNextClaim(economy, ai, claimable);
    }

    /**
     * Проверяет, нужен ли ИИ дополнительный дом крестьянина.
     *
     * @param ai            фракция ИИ
     * @param claimable     смежные нейтральные клетки
     * @param aiTerritories число территорий ИИ
     * @return {@code true}, если постройка дома в приоритете
     */
    private boolean needsMoreHouses(Faction ai, List<Cell> claimable, int aiTerritories) {
        if (isBlockedByCap(ai, claimable)) {
            return true;
        }
        if (ai.getHouses() < EARLY_HOUSES && aiTerritories >= 2) {
            return true;
        }
        return ai.getHouses() < LATE_HOUSES && aiTerritories >= 5;
    }

    /**
     * Проверяет, заблокирована ли экспансия ИИ текущим лимитом жилья.
     *
     * @param ai        фракция ИИ
     * @param claimable смежные нейтральные клетки
     * @return {@code true}, если все соседние клетки требуют больше крестьян, чем позволяет лимит
     */
    private boolean isBlockedByCap(Faction ai, List<Cell> claimable) {
        int cap = GameConfig.maxPeasants(ai.getHouses());
        return !claimable.isEmpty()
                && claimable.stream().allMatch(cell -> cell.getRequiredPeasants() > cap);
    }

    /**
     * Находит самую выгодную доступную клетку (дешевле по крестьянам, затем ближе к центру).
     *
     * @param state     состояние игры
     * @param economy   сервис экономики
     * @param ai        фракция ИИ
     * @param claimable смежные нейтральные клетки
     * @return подходящая клетка для немедленного освоения
     */
    private Optional<Cell> findBestAffordableCell(GameState state, EconomyService economy,
                                                  Faction ai, List<Cell> claimable) {
        int center = state.getGridSize() / 2;
        Comparator<Cell> order = Comparator.comparingInt(Cell::getRequiredPeasants)
                .thenComparingInt(c -> Math.abs(c.getRow() - center) + Math.abs(c.getCol() - center));
        return claimable.stream()
                .filter(cell -> economy.canAffordClaim(ai, cell))
                .min(order);
    }

    /**
     * Выбирает ресурсный ход для скорейшего освоения ближайшей клетки.
     *
     * @param economy   сервис экономики
     * @param ai        фракция ИИ
     * @param claimable смежные нейтральные клетки
     * @return решение ИИ
     */
    private AiDecision prepareForNextClaim(EconomyService economy, Faction ai, List<Cell> claimable) {
        if (claimable.isEmpty()) {
            return economy.canWaterRice(ai)
                    ? new AiDecision(ActionType.WATER_RICE, null)
                    : new AiDecision(ActionType.GATHER_WATER, null);
        }
        Cell target = claimable.get(0);
        int needRice = GameConfig.claimRiceCost(target.getRequiredPeasants());
        int needWater = GameConfig.claimWaterCost(target.getRequiredPeasants());
        return prepareForTarget(economy, ai, needRice, needWater);
    }

    /**
     * Подбирает действие (полив риса или набор воды) для достижения целевого запаса ресурсов.
     *
     * @param economy   сервис экономики
     * @param ai        фракция ИИ
     * @param needRice  необходимый запас риса
     * @param needWater необходимый запас воды
     * @return решение ИИ
     */
    private AiDecision prepareForTarget(EconomyService economy, Faction ai, int needRice, int needWater) {
        int expectedHarvest = Math.min(ai.getFieldRice(), ai.getPeasants() * GameConfig.HARVEST_PER_PEASANT);
        int riceAfterHarvest = ai.getRice() + expectedHarvest;

        if (riceAfterHarvest < needRice) {
            if (economy.canWaterRice(ai)) {
                return new AiDecision(ActionType.WATER_RICE, null);
            }
            return new AiDecision(ActionType.GATHER_WATER, null);
        }
        if (ai.getWater() < needWater) {
            return new AiDecision(ActionType.GATHER_WATER, null);
        }
        if (economy.canWaterRice(ai)
                && ai.getWater() >= needWater + GameConfig.WATER_RICE_COST
                && ai.getFieldRice() < ai.getPeasants() * GameConfig.HARVEST_PER_PEASANT) {
            return new AiDecision(ActionType.WATER_RICE, null);
        }
        return new AiDecision(ActionType.GATHER_WATER, null);
    }
}
