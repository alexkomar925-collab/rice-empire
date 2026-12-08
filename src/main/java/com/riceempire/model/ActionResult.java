package com.riceempire.model;

/**
 * Результат выполнения приказа за ход.
 */
public class ActionResult {

    private final boolean turnConsumed;
    private final String message;

    /**
     * Создает объект результата выполнения действия.
     *
     * @param turnConsumed {@code true}, если ход был засчитан
     * @param message      текстовое описание результата
     */
    public ActionResult(boolean turnConsumed, String message) {
        this.turnConsumed = turnConsumed;
        this.message = message;
    }

    /**
     * Показывает, был ли израсходован текущий ход.
     *
     * @return {@code true}, если действие завершило ход стороны
     */
    public boolean isTurnConsumed() {
        return turnConsumed;
    }

    /**
     * Возвращает описание исхода действия.
     *
     * @return сообщение для журнала и интерфейса
     */
    public String getMessage() {
        return message;
    }
}
