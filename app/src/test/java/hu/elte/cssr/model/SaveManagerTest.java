package hu.elte.cssr.model;

import org.junit.jupiter.api.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SaveManagerTest {

    private Path tempDir;
    private SaveManager saveManager;

    @BeforeEach
    void setUp() throws IOException {
        tempDir = Files.createTempDirectory("save_test_");
        saveManager = new SaveManager(tempDir.toString() + File.separator);
    }

    @AfterEach
    void tearDown() throws IOException {
        try (var stream = Files.walk(tempDir)) {
            stream.sorted(java.util.Comparator.reverseOrder())
                  .map(Path::toFile)
                  .forEach(File::delete);
        }
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private GameState makeState() {
        GameMap map = new GameMap(10, 10);
        Economy eco = new Economy(100_000);
        TimeManager tm = new TimeManager();
        VehicleManager vm = new VehicleManager();
        ForestManager fm = new ForestManager(map);
        return new GameState(map, eco, tm, vm, fm);
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    void constructorCreatesSaveDirectory() {
        assertTrue(tempDir.toFile().exists());
    }

    @Test
    void saveAndLoadRoundTrip() throws Exception {
        GameState original = makeState();
        saveManager.saveGame(original, "test_slot");

        GameState loaded = saveManager.loadGame("test_slot");
        assertNotNull(loaded);
        assertNotNull(loaded.gameMap);
        assertNotNull(loaded.economy);
        assertNotNull(loaded.timeManager);
        assertNotNull(loaded.vehicleManager);
        assertNotNull(loaded.forestManager);
    }

    @Test
    void loadedEconomyPreservesCapital() throws Exception {
        GameState original = makeState();
        original.economy.addIncome(99_999f);

        saveManager.saveGame(original, "capital_test");
        GameState loaded = saveManager.loadGame("capital_test");

        assertEquals(original.economy.getCapital(), loaded.economy.getCapital(), 0.01f);
    }

    @Test
    void loadedMapPreservesSize() throws Exception {
        GameState original = makeState();

        saveManager.saveGame(original, "map_size_test");
        GameState loaded = saveManager.loadGame("map_size_test");

        assertEquals(original.gameMap.getWidth(),  loaded.gameMap.getWidth());
        assertEquals(original.gameMap.getHeight(), loaded.gameMap.getHeight());
    }

    @Test
    void listSaveSlotsReturnsEmptyWhenNone() {
        List<String> slots = saveManager.listSaveSlots();
        assertNotNull(slots);
        assertTrue(slots.isEmpty());
    }

    @Test
    void listSaveSlotsIncludesNewSave() throws Exception {
        saveManager.saveGame(makeState(), "listed_slot");

        List<String> slots = saveManager.listSaveSlots();
        assertTrue(slots.contains("listed_slot"));
    }

    @Test
    void deleteSaveRemovesSlot() throws Exception {
        saveManager.saveGame(makeState(), "to_delete");
        assertTrue(saveManager.listSaveSlots().contains("to_delete"));

        saveManager.deleteSave("to_delete");
        assertFalse(saveManager.listSaveSlots().contains("to_delete"));
    }

    @Test
    void deleteSaveOnNonExistentSlotDoesNotThrow() {
        assertDoesNotThrow(() -> saveManager.deleteSave("nonexistent_slot_xyz"));
    }

    @Test
    void loadNonExistentSlotThrowsException() {
        assertThrows(Exception.class, () -> saveManager.loadGame("no_such_save_xyz"));
    }

    @Test
    void saveManagerHandlesMultipleSlots() throws Exception {
        saveManager.saveGame(makeState(), "slot_a");
        saveManager.saveGame(makeState(), "slot_b");
        saveManager.saveGame(makeState(), "slot_c");

        List<String> slots = saveManager.listSaveSlots();
        assertTrue(slots.contains("slot_a"));
        assertTrue(slots.contains("slot_b"));
        assertTrue(slots.contains("slot_c"));
    }

    @Test
    void overwriteExistingSlot() throws Exception {
        GameState first = makeState();
        first.economy.addIncome(1_000f);
        saveManager.saveGame(first, "overwrite_slot");

        GameState second = makeState();
        second.economy.addIncome(2_000f);
        saveManager.saveGame(second, "overwrite_slot");

        GameState loaded = saveManager.loadGame("overwrite_slot");
        assertEquals(second.economy.getCapital(), loaded.economy.getCapital(), 0.01f);
    }

    @Test
    void savedTimeManagerPreservesSpeed() throws Exception {
        GameState original = makeState();
        original.timeManager.setSpeed(GameSpeed.FAST);

        saveManager.saveGame(original, "speed_test");
        GameState loaded = saveManager.loadGame("speed_test");

        assertEquals(GameSpeed.FAST, loaded.timeManager.getSpeed());
    }

    @Test
    void savedMapPreservesRoads() throws Exception {
        GameState original = makeState();
        // Use tiles far from pre-placed cities/facilities to avoid type conflicts
        original.gameMap.buildRoad(8, 8);
        original.gameMap.buildRoad(9, 8);

        saveManager.saveGame(original, "road_test");
        GameState loaded = saveManager.loadGame("road_test");

        assertEquals(TileType.ROAD, loaded.gameMap.getTile(8, 8).getType());
        assertEquals(TileType.ROAD, loaded.gameMap.getTile(9, 8).getType());
    }
}
