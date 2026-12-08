package com.riceempire.model;

/**
 * Представляет одну клетку (территорию) игрового поля.
 */
public class Cell {

    private int row;
    private int col;
    private int requiredPeasants;
    private Owner owner;

    /**
     * Конструктор без аргументов для десериализации JSON.
     */
    public Cell() {
    }

    /**
     * Создает клетку с заданными координатами, сложностью и владельцем.
     *
     * @param row              номер строки
     * @param col              номер столбца
     * @param requiredPeasants требуемое число крестьян для освоения
     * @param owner            текущий владелец клетки
     */
    public Cell(int row, int col, int requiredPeasants, Owner owner) {
        this.row = row;
        this.col = col;
        this.requiredPeasants = requiredPeasants;
        this.owner = owner;
    }

    /**
     * Возвращает индекс строки клетки.
     *
     * @return номер строки
     */
    public int getRow() {
        return row;
    }

    /**
     * Возвращает индекс столбца клетки.
     *
     * @return номер столбца
     */
    public int getCol() {
        return col;
    }

    /**
     * Возвращает необходимое число крестьян для освоения клетки.
     *
     * @return порог крестьян
     */
    public int getRequiredPeasants() {
        return requiredPeasants;
    }

    /**
     * Возвращает текущего владельца клетки.
     *
     * @return владелец клетки
     */
    public Owner getOwner() {
        return owner;
    }

    /**
     * Устанавливает нового владельца клетки.
     *
     * @param owner новый владелец
     */
    public void setOwner(Owner owner) {
        this.owner = owner;
    }
}
