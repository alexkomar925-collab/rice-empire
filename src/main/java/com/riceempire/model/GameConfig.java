package com.riceempire.model;

/**
 * Константы экономической модели и баланса игры.
 */
public final class GameConfig {

    public static final int GRID_SIZE = 5;
    public static final double WIN_RATIO = 0.5;

    public static final int START_WATER = 8;
    public static final int START_RICE = 10;
    public static final int START_FIELD_RICE = 4;
    public static final int START_PEASANTS = 2;
    public static final int START_HOUSES = 1;

    public static final int WATER_GATHER_BASE = 8;
    public static final int WATER_GATHER_PER_PEASANT = 2;
    public static final int WATER_RICE_COST = 6;

    public static final int HOUSE_RICE_COST = 16;
    public static final int HOUSE_WATER_COST = 10;
    public static final int HOUSE_PEASANT_COST = 1;
    public static final int PEASANTS_PER_HOUSE_CAP = 3;
    public static final int PEASANTS_PER_HOUSE = 1;

    public static final int HARVEST_PER_PEASANT = 3;
    public static final int BASE_RICE_GROWTH = 1;
    public static final int TERRITORY_RICE_BONUS = 1;
    public static final int WATERED_GROWTH_MULTIPLIER = 3;
    public static final int WATERED_GROWTH_BONUS = 3;

    public static final int CLAIM_PEASANT_COST = 1;
    public static final int CLAIM_RICE_PER_PEASANT = 3;
    public static final int CLAIM_WATER_PER_PEASANT = 2;

    /**
     * Запрещает создание экземпляров класса конфигурации.
     */
    private GameConfig() {
    }

    /**
     * Вычисляет минимальное число клеток для победы (не менее 50% карты).
     *
     * @param gridSize размер стороны квадратной карты
     * @return количество клеток для победы
     */
    public static int requiredCellsToWin(int gridSize) {
        return (int) Math.ceil(gridSize * gridSize * WIN_RATIO);
    }

    /**
     * Вычисляет расход риса на освоение клетки.
     *
     * @param requiredPeasants требование клетки по крестьянам
     * @return количество риса для экспедиции
     */
    public static int claimRiceCost(int requiredPeasants) {
        return requiredPeasants * CLAIM_RICE_PER_PEASANT;
    }

    /**
     * Вычисляет расход воды на освоение клетки.
     *
     * @param requiredPeasants требование клетки по крестьянам
     * @return количество воды для экспедиции
     */
    public static int claimWaterCost(int requiredPeasants) {
        return requiredPeasants * CLAIM_WATER_PER_PEASANT;
    }

    /**
     * Вычисляет максимальное число крестьян, которое вмещают дома фракции.
     *
     * @param houses число построенных домов
     * @return лимит крестьян
     */
    public static int maxPeasants(int houses) {
        return houses * PEASANTS_PER_HOUSE_CAP;
    }
}
