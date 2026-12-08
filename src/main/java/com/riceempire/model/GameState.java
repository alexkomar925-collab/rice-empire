package com.riceempire.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Полное состояние игровой партии, пригодное для сохранения и загрузки.
 */
public class GameState {

    private Cell[][] grid;
    private Faction player;
    private Faction ai;
    private int currentDay;
    private Owner winner;
    private List<DaySnapshot> history;
    private List<String> eventLog;

    /**
     * Конструктор без аргументов для десериализации JSON.
     */
    public GameState() {
        this.history = new ArrayList<>();
        this.eventLog = new ArrayList<>();
    }

    /**
     * Создает новое состояние игры с заданной картой и фракциями.
     *
     * @param grid   двумерный массив клеток поля
     * @param player фракция игрока
     * @param ai     фракция ИИ
     */
    public GameState(Cell[][] grid, Faction player, Faction ai) {
        this();
        this.grid = grid;
        this.player = player;
        this.ai = ai;
        this.currentDay = 1;
        this.winner = null;
    }

    /**
     * Возвращает поток всех клеток поля для обработки через Stream API.
     *
     * @return поток клеток карты
     */
    public Stream<Cell> streamCells() {
        return Arrays.stream(grid).flatMap(Arrays::stream);
    }

    /**
     * Возвращает клетку по координатам с проверкой границ поля.
     *
     * @param row индекс строки
     * @param col индекс столбца
     * @return объект клетки
     * @throws IllegalArgumentException если координаты выходят за границы карты
     */
    public Cell getCell(int row, int col) {
        if (row < 0 || col < 0 || row >= grid.length || col >= grid[row].length) {
            throw new IllegalArgumentException("Координаты вне границ карты: " + row + ", " + col);
        }
        return grid[row][col];
    }

    /**
     * Добавляет запись с номером текущего дня в журнал событий.
     *
     * @param message текст события
     */
    public void addLog(String message) {
        eventLog.add("День " + currentDay + ": " + message);
    }

    /**
     * Сохраняет срез показателей дня для последующего отображения графиков.
     *
     * @param playerTerritories число территорий игрока
     * @param aiTerritories     число территорий ИИ
     */
    public void recordSnapshot(int playerTerritories, int aiTerritories) {
        history.add(new DaySnapshot(currentDay, player, playerTerritories, ai, aiTerritories));
    }

    /**
     * Переходит к следующему игровому дню.
     */
    public void incrementDay() {
        currentDay++;
    }

    /**
     * Возвращает размер стороны квадратного поля.
     *
     * @return размер поля
     */
    public int getGridSize() {
        return grid.length;
    }

    /**
     * Возвращает матрицу клеток карты.
     *
     * @return двумерный массив клеток
     */
    public Cell[][] getGrid() {
        return grid;
    }

    /**
     * Возвращает фракцию игрока.
     *
     * @return фракция игрока
     */
    public Faction getPlayer() {
        return player;
    }

    /**
     * Возвращает фракцию ИИ.
     *
     * @return фракция ИИ
     */
    public Faction getAi() {
        return ai;
    }

    /**
     * Возвращает номер текущего дня.
     *
     * @return текущий день
     */
    public int getCurrentDay() {
        return currentDay;
    }

    /**
     * Возвращает победителя партии или {@code null}, если игра продолжается.
     *
     * @return победитель
     */
    public Owner getWinner() {
        return winner;
    }

    /**
     * Фиксирует победителя партии.
     *
     * @param winner победившая сторона
     */
    public void setWinner(Owner winner) {
        this.winner = winner;
    }

    /**
     * Проверяет, завершена ли игровая партия.
     *
     * @return {@code true}, если победитель определен
     */
    public boolean isGameOver() {
        return winner != null;
    }

    /**
     * Возвращает историю показателей по дням.
     *
     * @return список снимков дней
     */
    public List<DaySnapshot> getHistory() {
        return history;
    }

    /**
     * Возвращает журнал текстовых событий партии.
     *
     * @return список записей журнала
     */
    public List<String> getEventLog() {
        return eventLog;
    }
}
