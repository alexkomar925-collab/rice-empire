package com.riceempire;

import com.riceempire.ui.GameController;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URL;

/**
 * Главный класс JavaFX-приложения «Рисовая Империя».
 */
public class MainApp extends Application {

    private static final Logger LOGGER = LogManager.getLogger(MainApp.class);
    private static final int WINDOW_WIDTH = 1260;
    private static final int WINDOW_HEIGHT = 750;

    /**
     * Запускает жизненный цикл JavaFX-приложения.
     *
     * @param args аргументы командной строки
     */
    public static void launchApp(String[] args) {
        LOGGER.info("Запуск приложения «Рисовая Империя»");
        launch(args);
    }

    /**
     * Инициализирует главное окно, контроллер и таблицу стилей.
     *
     * @param primaryStage главное окно приложения
     */
    @Override
    public void start(Stage primaryStage) {
        GameController controller = new GameController(primaryStage);
        Scene scene = new Scene(controller.getRoot(), WINDOW_WIDTH, WINDOW_HEIGHT);
        applyStylesheet(scene);

        primaryStage.setTitle("Рисовая Империя — Пошаговая стратегия");
        primaryStage.setMinWidth(1180);
        primaryStage.setMinHeight(700);
        primaryStage.setScene(scene);
        primaryStage.show();
        LOGGER.info("Главное окно успешно отображено");
    }

    /**
     * Подключает CSS-таблицу стилей к сцене при её наличии в ресурсах.
     *
     * @param scene активная сцена JavaFX
     */
    private void applyStylesheet(Scene scene) {
        URL cssUrl = getClass().getResource("/styles.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        } else {
            LOGGER.warn("Файл стилей /styles.css не найден");
        }
    }
}
