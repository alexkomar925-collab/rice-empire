package com.riceempire.model;

/**
 * Принадлежность территории на игровом поле.
 */
public enum Owner {

    NEUTRAL("Нейтральная"),
    PLAYER("Игрок"),
    AI("ИИ");

    private final String displayName;

    /**
     * Создает элемент перечисления с отображаемым названием.
     *
     * @param displayName название стороны на русском языке
     */
    Owner(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Возвращает отображаемое название стороны.
     *
     * @return строковое название владельца
     */
    public String getDisplayName() {
        return displayName;
    }
}
