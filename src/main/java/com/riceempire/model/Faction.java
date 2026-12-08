package com.riceempire.model;

/**
 * Модель стороны конфликта (Игрок или ИИ) с ресурсами, юнитами и зданиями.
 */
public class Faction {

    private Owner owner;
    private String name;
    private int water;
    private int rice;
    private int fieldRice;
    private int peasants;
    private int houses;
    private boolean wateredBoost;

    /**
     * Конструктор без аргументов для десериализации JSON.
     */
    public Faction() {
    }

    /**
     * Создает стартовую фракцию с параметрами из {@link GameConfig}.
     *
     * @param owner идентификатор стороны
     * @param name  отображаемое имя фракции
     * @return инициализированная фракция
     */
    public static Faction createInitial(Owner owner, String name) {
        Faction faction = new Faction();
        faction.owner = owner;
        faction.name = name;
        faction.water = GameConfig.START_WATER;
        faction.rice = GameConfig.START_RICE;
        faction.fieldRice = GameConfig.START_FIELD_RICE;
        faction.peasants = GameConfig.START_PEASANTS;
        faction.houses = GameConfig.START_HOUSES;
        faction.wateredBoost = false;
        return faction;
    }

    /**
     * Увеличивает запас воды.
     *
     * @param amount добавляемое количество воды
     */
    public void addWater(int amount) {
        water += Math.max(0, amount);
    }

    /**
     * Списывает воду со склада.
     *
     * @param amount списываемое количество воды
     */
    public void spendWater(int amount) {
        water = Math.max(0, water - Math.max(0, amount));
    }

    /**
     * Списывает рис из амбара.
     *
     * @param amount списываемое количество риса
     */
    public void spendRice(int amount) {
        rice = Math.max(0, rice - Math.max(0, amount));
    }

    /**
     * Добавляет выросший рис на поля.
     *
     * @param amount прирост риса на полях
     */
    public void addFieldRice(int amount) {
        fieldRice += Math.max(0, amount);
    }

    /**
     * Переносит собранный крестьянами рис с полей в амбар.
     *
     * @param maxCapacity максимальная вместимость сбора крестьян
     * @return фактически собранное количество риса
     */
    public int harvestFromField(int maxCapacity) {
        int harvested = Math.min(fieldRice, Math.max(0, maxCapacity));
        fieldRice -= harvested;
        rice += harvested;
        return harvested;
    }

    /**
     * Увеличивает число крестьян.
     *
     * @param amount число новых крестьян
     */
    public void addPeasants(int amount) {
        peasants += Math.max(0, amount);
    }

    /**
     * Уменьшает число крестьян.
     *
     * @param amount число затрачиваемых крестьян
     */
    public void spendPeasants(int amount) {
        peasants = Math.max(0, peasants - Math.max(0, amount));
    }

    /**
     * Увеличивает счетчик построенных домов крестьянина на 1.
     */
    public void addHouse() {
        houses++;
    }

    /**
     * Возвращает тип владельца фракции.
     *
     * @return владелец
     */
    public Owner getOwner() {
        return owner;
    }

    /**
     * Возвращает имя фракции.
     *
     * @return имя фракции
     */
    public String getName() {
        return name;
    }

    /**
     * Возвращает текущий запас воды.
     *
     * @return количество воды
     */
    public int getWater() {
        return water;
    }

    /**
     * Возвращает запас риса в амбаре.
     *
     * @return количество риса
     */
    public int getRice() {
        return rice;
    }

    /**
     * Возвращает объем риса, готового к сбору на полях.
     *
     * @return рис на полях
     */
    public int getFieldRice() {
        return fieldRice;
    }

    /**
     * Возвращает количество крестьян.
     *
     * @return число крестьян
     */
    public int getPeasants() {
        return peasants;
    }

    /**
     * Возвращает количество построенных домов.
     *
     * @return число домов
     */
    public int getHouses() {
        return houses;
    }

    /**
     * Показывает, активен ли бонус полива на текущий день.
     *
     * @return {@code true}, если рис полит
     */
    public boolean isWateredBoost() {
        return wateredBoost;
    }

    /**
     * Устанавливает флаг усиленного роста риса после полива.
     *
     * @param wateredBoost состояние полива
     */
    public void setWateredBoost(boolean wateredBoost) {
        this.wateredBoost = wateredBoost;
    }
}
