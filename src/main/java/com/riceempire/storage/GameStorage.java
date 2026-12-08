package com.riceempire.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.riceempire.model.Cell;
import com.riceempire.model.GameState;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Отвечает за сохранение и загрузку состояния игры в формате JSON.
 */
public class GameStorage {

    private static final Logger LOGGER = LogManager.getLogger(GameStorage.class);
    private final Gson gson;

    /**
     * Инициализирует хранилище с форматированным выводом JSON.
     */
    public GameStorage() {
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    /**
     * Сохраняет полное состояние партии в указанный файл.
     *
     * @param state состояние игры
     * @param path  путь к файлу сохранения
     * @throws IOException при ошибке записи на диск
     */
    public void save(GameState state, Path path) throws IOException {
        if (state == null || path == null) {
            throw new IllegalArgumentException("Состояние игры и путь к файлу не могут быть null");
        }
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String json = gson.toJson(state);
        Files.writeString(path, json, StandardCharsets.UTF_8);
        LOGGER.info("Игра успешно сохранена в файл: {}", path.toAbsolutePath());
    }

    /**
     * Загружает состояние партии из JSON-файла с полной валидацией целостности.
     *
     * @param path путь к файлу сохранения
     * @return восстановленное состояние игры
     * @throws IOException если файл отсутствует, не читается или поврежден
     */
    public GameState load(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            throw new IOException("Файл сохранения не найден: " + path);
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            GameState state = gson.fromJson(json, GameState.class);
            validateLoadedState(state);
            LOGGER.info("Игра успешно загружена из файла: {}", path.toAbsolutePath());
            return state;
        } catch (JsonSyntaxException ex) {
            LOGGER.error("Ошибка синтаксиса JSON при загрузке файла {}", path, ex);
            throw new IOException("Файл сохранения поврежден или имеет неверный формат.", ex);
        }
    }

    /**
     * Проверяет корректность всех обязательных полей и матрицы карты в загруженном состоянии.
     *
     * @param state загруженный объект состояния
     * @throws IOException если структура файла неполна или повреждена
     */
    private void validateLoadedState(GameState state) throws IOException {
        if (state == null || state.getPlayer() == null || state.getAi() == null
                || state.getHistory() == null || state.getEventLog() == null
                || state.getCurrentDay() < 1 || !isValidGrid(state.getGrid())) {
            throw new IOException("Файл сохранения не содержит корректных игровых данных.");
        }
    }

    /**
     * Проверяет, что карта является непустой квадратной матрицей без пустых клеток.
     *
     * @param grid загруженная матрица клеток
     * @return {@code true}, если матрица валидна
     */
    private boolean isValidGrid(Cell[][] grid) {
        if (grid == null || grid.length == 0) {
            return false;
        }
        int size = grid.length;
        return Arrays.stream(grid).allMatch(row -> row != null
                && row.length == size
                && Arrays.stream(row).allMatch(cell -> cell != null && cell.getOwner() != null));
    }
}
