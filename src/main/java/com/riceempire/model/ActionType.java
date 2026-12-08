package com.riceempire.model;

/**
 * Типы приказов, доступных фракции за один игровой день.
 */
public enum ActionType {

    GATHER_WATER("Набрать воды"),
    WATER_RICE("Полить рис"),
    CLAIM_TERRITORY("Освоить территорию"),
    BUILD_HOUSE("Построить дом крестьянина");

    private final String displayName;

    /**
     * Создает тип действия с отображаемым именем.
     *
     * @param displayName название приказа
     */
    ActionType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Возвращает отображаемое название приказа.
     *
     * @return название приказа
     */
    public String getDisplayName() {
        return displayName;
    }
}
