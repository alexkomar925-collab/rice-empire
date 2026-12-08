package com.riceempire;

import com.riceempire.ai.AiStrategy;
import com.riceempire.model.ActionResult;
import com.riceempire.model.ActionType;
import com.riceempire.model.Cell;
import com.riceempire.model.GameConfig;
import com.riceempire.model.GameState;
import com.riceempire.model.Owner;
import com.riceempire.service.EconomyService;
import com.riceempire.storage.GameStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Модульные тесты JUnit 5 для экономической модели, стратегии ИИ и сохранения игры.
 */
class EconomyServiceTest {

    private EconomyService service;
    private GameState state;

    /**
     * Подготавливает чистое состояние партии перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        service = new EconomyService();
        state = service.createNewGame();
    }

    /**
     * Проверяет стартовое расположение ИИ (верх-лево), Игрока (низ-право) и сложность поясов.
     */
    @Test
    void newGameHasValidInitialLayout() {
        assertEquals(Owner.AI, state.getCell(0, 0).getOwner());
        assertEquals(Owner.PLAYER, state.getCell(4, 4).getOwner());
        assertEquals(3, state.getCell(4, 3).getRequiredPeasants());
        assertEquals(5, state.getCell(3, 3).getRequiredPeasants());
        assertEquals(9, state.getCell(2, 2).getRequiredPeasants());
        assertEquals(1, service.countTerritories(state, Owner.PLAYER));
        assertEquals(1, service.countTerritories(state, Owner.AI));
    }

    /**
     * Проверяет пополнение воды приказом «Набрать воды».
     */
    @Test
    void gatherWaterIncreasesWaterSupply() {
        int before = state.getPlayer().getWater();
        ActionResult result = service.executeAction(state, state.getPlayer(), ActionType.GATHER_WATER, null);
        assertTrue(result.isTurnConsumed());
        assertTrue(state.getPlayer().getWater() > before);
    }

    /**
     * Проверяет трехкратное усиление роста риса после полива в конце дня.
     */
    @Test
    void waterRiceBoostsEndOfDayRiceGrowth() {
        ActionResult waterResult = service.executeAction(state, state.getPlayer(), ActionType.WATER_RICE, null);
        assertTrue(waterResult.isTurnConsumed());
        assertTrue(state.getPlayer().isWateredBoost());

        service.endDay(state);
        int expectedGrowth = (GameConfig.BASE_RICE_GROWTH + GameConfig.TERRITORY_RICE_BONUS)
                * GameConfig.WATERED_GROWTH_MULTIPLIER + GameConfig.WATERED_GROWTH_BONUS;
        assertEquals(expectedGrowth, state.getPlayer().getFieldRice());
        assertEquals(14, state.getPlayer().getRice());
        assertFalse(state.getPlayer().isWateredBoost());
    }

    /**
     * Проверяет списание ресурсов при постройке дома и рост лимита крестьян.
     */
    @Test
    void buildHouseSpendsResourcesAndCreatesPeasants() {
        state.getPlayer().addWater(10);
        state.getPlayer().addFieldRice(10);
        state.getPlayer().harvestFromField(10);

        ActionResult result = service.executeAction(state, state.getPlayer(), ActionType.BUILD_HOUSE, null);
        assertTrue(result.isTurnConsumed());
        assertEquals(2, state.getPlayer().getHouses());
        assertEquals(4, state.getPlayer().getRice());
        assertEquals(8, state.getPlayer().getWater());

        service.endDay(state);
        assertEquals(3, state.getPlayer().getPeasants());
    }

    /**
     * Проверяет, что лимит жилья ограничивает крестьян и не дает пройти дальше без новых домов.
     */
    @Test
    void housingCapLimitsPeasantGrowth() {
        service.endDay(state);
        service.endDay(state);
        assertEquals(GameConfig.maxPeasants(1), state.getPlayer().getPeasants());
        assertTrue(state.getCell(3, 3).getRequiredPeasants() > GameConfig.maxPeasants(1));
    }

    /**
     * Проверяет отказ в постройке дома при нехватке ресурсов без аварийного завершения.
     */
    @Test
    void buildHouseFailsGracefullyWithoutEnoughResources() {
        ActionResult result = service.executeAction(state, state.getPlayer(), ActionType.BUILD_HOUSE, null);
        assertFalse(result.isTurnConsumed());
        assertEquals(1, state.getPlayer().getHouses());
    }

    /**
     * Проверяет освоение территории: -1 крестьянин, расход риса и воды.
     */
    @Test
    void claimTerritorySpendsOnePeasantAndResources() {
        Cell neighbor = state.getCell(4, 3);
        ActionResult fail = service.executeAction(state, state.getPlayer(), ActionType.CLAIM_TERRITORY, neighbor);
        assertTrue(fail.isTurnConsumed());
        assertEquals(Owner.NEUTRAL, neighbor.getOwner());

        state.getPlayer().addPeasants(1);
        state.getPlayer().spendWater(GameConfig.START_WATER);
        ActionResult noWater = service.executeAction(state, state.getPlayer(), ActionType.CLAIM_TERRITORY, neighbor);
        assertFalse(noWater.isTurnConsumed());
        assertEquals(Owner.NEUTRAL, neighbor.getOwner());

        state.getPlayer().addWater(10);
        ActionResult success = service.executeAction(state, state.getPlayer(), ActionType.CLAIM_TERRITORY, neighbor);
        assertTrue(success.isTurnConsumed());
        assertEquals(Owner.PLAYER, neighbor.getOwner());
        assertEquals(2, state.getPlayer().getPeasants());
        assertEquals(1, state.getPlayer().getRice());
        assertEquals(4, state.getPlayer().getWater());
    }

    /**
     * Проверяет условие победы при захвате 50% карты.
     */
    @Test
    void victoryTriggeredWhenHalfMapCaptured() {
        int needed = GameConfig.requiredCellsToWin(state.getGridSize());
        int assigned = 1;
        for (int r = 0; r < state.getGridSize() && assigned < needed; r++) {
            for (int c = 0; c < state.getGridSize() && assigned < needed; c++) {
                Cell cell = state.getCell(r, c);
                if (cell.getOwner() == Owner.NEUTRAL) {
                    cell.setOwner(Owner.PLAYER);
                    assigned++;
                }
            }
        }
        service.endDay(state);
        assertTrue(state.isGameOver());
        assertEquals(Owner.PLAYER, state.getWinner());
    }

    /**
     * Проверяет сохранение и загрузку полного состояния партии.
     *
     * @param tempDir временная директория JUnit
     * @throws IOException при ошибке файлового ввода-вывода
     */
    @Test
    void saveAndLoadPreservesGameState(@TempDir Path tempDir) throws IOException {
        GameStorage storage = new GameStorage();
        Path file = tempDir.resolve("test-save.json");
        service.executeAction(state, state.getPlayer(), ActionType.GATHER_WATER, null);
        service.endDay(state);

        storage.save(state, file);
        GameState loaded = storage.load(file);

        assertEquals(state.getCurrentDay(), loaded.getCurrentDay());
        assertEquals(state.getPlayer().getWater(), loaded.getPlayer().getWater());
        assertEquals(state.getHistory().size(), loaded.getHistory().size());
    }

    /**
     * Проверяет корректную обработку поврежденного JSON-файла при загрузке.
     *
     * @param tempDir временная директория JUnit
     * @throws IOException при ошибке подготовки тестового файла
     */
    @Test
    void loadCorruptedFileThrowsIOException(@TempDir Path tempDir) throws IOException {
        GameStorage storage = new GameStorage();
        Path badFile = tempDir.resolve("broken.json");
        Files.writeString(badFile, "{ invalid json", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> storage.load(badFile));
    }

    /**
     * Проверяет защиту от загрузки неполного JSON с пустой картой.
     *
     * @param tempDir временная директория JUnit
     * @throws IOException при ошибке подготовки тестового файла
     */
    @Test
    void loadIncompleteJsonThrowsIOException(@TempDir Path tempDir) throws IOException {
        GameStorage storage = new GameStorage();
        Path incomplete = tempDir.resolve("incomplete.json");
        Files.writeString(incomplete, "{\"grid\":[],\"player\":{},\"ai\":{},\"history\":[]}", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> storage.load(incomplete));
    }

    /**
     * Проверяет, что ИИ использует все 4 игровых приказа, активно расширяется и побеждает.
     */
    @Test
    void aiUsesAllActionsAndWinsMatch() {
        AiStrategy aiStrategy = new AiStrategy();
        Set<ActionType> usedActions = EnumSet.noneOf(ActionType.class);

        for (int turn = 0; turn < 50 && !state.isGameOver(); turn++) {
            service.executeAction(state, state.getPlayer(), ActionType.GATHER_WATER, null);
            AiStrategy.AiDecision decision = aiStrategy.chooseAction(state, service);
            usedActions.add(decision.getAction());
            service.executeAction(state, state.getAi(), decision.getAction(), decision.getTargetCell());
            service.endDay(state);
        }

        assertTrue(state.isGameOver());
        assertEquals(Owner.AI, state.getWinner());
        assertEquals(EnumSet.allOf(ActionType.class), usedActions);
    }
}
