package com.riceempire.model;

/**
 * Снимок всех игровых атрибутов Игрока и ИИ за конкретный день для построения графиков.
 */
public class DaySnapshot {

    private int day;
    private int playerRice;
    private int playerWater;
    private int playerPeasants;
    private int playerHouses;
    private int playerTerritories;
    private int aiRice;
    private int aiWater;
    private int aiPeasants;
    private int aiHouses;
    private int aiTerritories;

    /**
     * Конструктор без аргументов для десериализации JSON.
     */
    public DaySnapshot() {
    }

    /**
     * Создает снимок статистики обеих фракций за указанный день.
     *
     * @param day               номер дня
     * @param player            состояние игрока
     * @param playerTerritories число территорий игрока
     * @param ai                состояние ИИ
     * @param aiTerritories     число территорий ИИ
     */
    public DaySnapshot(int day, Faction player, int playerTerritories, Faction ai, int aiTerritories) {
        this.day = day;
        this.playerRice = player.getRice();
        this.playerWater = player.getWater();
        this.playerPeasants = player.getPeasants();
        this.playerHouses = player.getHouses();
        this.playerTerritories = playerTerritories;
        this.aiRice = ai.getRice();
        this.aiWater = ai.getWater();
        this.aiPeasants = ai.getPeasants();
        this.aiHouses = ai.getHouses();
        this.aiTerritories = aiTerritories;
    }

    /**
     * Возвращает номер дня.
     *
     * @return номер дня
     */
    public int getDay() {
        return day;
    }

    /**
     * Возвращает рис игрока.
     *
     * @return запас риса игрока
     */
    public int getPlayerRice() {
        return playerRice;
    }

    /**
     * Возвращает воду игрока.
     *
     * @return запас воды игрока
     */
    public int getPlayerWater() {
        return playerWater;
    }

    /**
     * Возвращает число крестьян игрока.
     *
     * @return число крестьян игрока
     */
    public int getPlayerPeasants() {
        return playerPeasants;
    }

    /**
     * Возвращает число домов игрока.
     *
     * @return число домов игрока
     */
    public int getPlayerHouses() {
        return playerHouses;
    }

    /**
     * Возвращает число территорий игрока.
     *
     * @return территории игрока
     */
    public int getPlayerTerritories() {
        return playerTerritories;
    }

    /**
     * Возвращает рис ИИ.
     *
     * @return запас риса ИИ
     */
    public int getAiRice() {
        return aiRice;
    }

    /**
     * Возвращает воду ИИ.
     *
     * @return запас воды ИИ
     */
    public int getAiWater() {
        return aiWater;
    }

    /**
     * Возвращает число крестьян ИИ.
     *
     * @return число крестьян ИИ
     */
    public int getAiPeasants() {
        return aiPeasants;
    }

    /**
     * Возвращает число домов ИИ.
     *
     * @return число домов ИИ
     */
    public int getAiHouses() {
        return aiHouses;
    }

    /**
     * Возвращает число территорий ИИ.
     *
     * @return территории ИИ
     */
    public int getAiTerritories() {
        return aiTerritories;
    }
}
