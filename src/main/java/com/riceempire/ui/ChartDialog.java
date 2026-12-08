package com.riceempire.ui;

import com.riceempire.model.DaySnapshot;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Модальное окно с графиками изменения всех атрибутов Игрока и ИИ по дням.
 */
public final class ChartDialog {

    /**
     * Запрещает создание экземпляров утилитного диалога.
     */
    private ChartDialog() {
    }

    /**
     * Открывает окно с вкладками графиков по всем игровым показателям.
     *
     * @param owner   родительское окно
     * @param history история снимков по дням
     */
    public static void show(Stage owner, List<DaySnapshot> history) {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(
                createTab("Территории", "Захваченные клетки", history,
                        DaySnapshot::getPlayerTerritories, DaySnapshot::getAiTerritories),
                createTab("Крестьяне", "Численность крестьян", history,
                        DaySnapshot::getPlayerPeasants, DaySnapshot::getAiPeasants),
                createTab("Рис", "Рис в амбаре", history,
                        DaySnapshot::getPlayerRice, DaySnapshot::getAiRice),
                createTab("Вода", "Запас воды", history,
                        DaySnapshot::getPlayerWater, DaySnapshot::getAiWater),
                createTab("Дома", "Построенные дома", history,
                        DaySnapshot::getPlayerHouses, DaySnapshot::getAiHouses)
        );

        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle("Статистика партии по дням");
        dialog.setScene(new Scene(tabs, 820, 520));
        dialog.showAndWait();
    }

    /**
     * Создает вкладку с линейным графиком выбранной метрики для Игрока и ИИ.
     *
     * @param title           название вкладки
     * @param yLabel          подпись оси Y
     * @param history         список снимков дней
     * @param playerExtractor функция извлечения значения игрока
     * @param aiExtractor     функция извлечения значения ИИ
     * @return настроенная вкладка JavaFX
     */
    private static Tab createTab(String title, String yLabel, List<DaySnapshot> history,
                                 ToIntFunction<DaySnapshot> playerExtractor,
                                 ToIntFunction<DaySnapshot> aiExtractor) {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("День");
        xAxis.setForceZeroInRange(false);

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yLabel);

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(title + " по дням");
        chart.setAnimated(false);
        chart.getData().add(buildSeries("Игрок", history, playerExtractor));
        chart.getData().add(buildSeries("ИИ", history, aiExtractor));
        return new Tab(title, chart);
    }

    /**
     * Формирует серию точек графика на основе истории дней с помощью Stream API.
     *
     * @param name      имя серии
     * @param history   история дней
     * @param extractor функция получения значения показателя
     * @return серия данных для {@link LineChart}
     */
    private static XYChart.Series<Number, Number> buildSeries(String name, List<DaySnapshot> history,
                                                              ToIntFunction<DaySnapshot> extractor) {
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName(name);
        history.stream()
                .map(snap -> new XYChart.Data<Number, Number>(snap.getDay(), extractor.applyAsInt(snap)))
                .forEach(series.getData()::add);
        return series;
    }
}
