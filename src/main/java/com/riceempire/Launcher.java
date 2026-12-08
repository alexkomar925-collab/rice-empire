package com.riceempire;

/**
 * Точка входа для запуска собранного JAR-файла с JavaFX из консоли.
 */
public final class Launcher {

    /**
     * Запрещает создание экземпляров служебного класса запуска.
     */
    private Launcher() {
    }

    /**
     * Передает управление JavaFX-приложению {@link MainApp}.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        MainApp.launchApp(args);
    }
}
