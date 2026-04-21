package hu.elte.cssr.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameStateTest {

    private GameState makeState(float capital) {
        GameMap map = new GameMap(10, 10);
        Economy eco = new Economy(capital);
        TimeManager tm = new TimeManager();
        VehicleManager vm = new VehicleManager();
        ForestManager fm = new ForestManager(map);
        return new GameState(map, eco, tm, vm, fm);
    }

    @Test
    void fieldsAreStoredCorrectly() {
        GameMap map = new GameMap(15, 20);
        Economy eco = new Economy(50_000);
        TimeManager tm = new TimeManager();
        VehicleManager vm = new VehicleManager();
        ForestManager fm = new ForestManager(map);

        GameState state = new GameState(map, eco, tm, vm, fm);

        assertSame(map, state.gameMap);
        assertSame(eco, state.economy);
        assertSame(tm,  state.timeManager);
        assertSame(vm,  state.vehicleManager);
        assertSame(fm,  state.forestManager);
    }

    @Test
    void gameMapWidthAndHeightPreserved() {
        GameState state = makeState(100_000);
        assertEquals(10, state.gameMap.getWidth());
        assertEquals(10, state.gameMap.getHeight());
    }

    @Test
    void economyCapitalPreserved() {
        GameState state = makeState(123_456);
        assertEquals(123_456f, state.economy.getCapital(), 0.01f);
    }

    @Test
    void timeManagerDefaultSpeedIsNormal() {
        GameState state = makeState(0);
        assertEquals(GameSpeed.NORMAL, state.timeManager.getSpeed());
    }

    @Test
    void vehicleManagerStartsEmpty() {
        GameState state = makeState(0);
        assertTrue(state.vehicleManager.getVehicles().isEmpty());
    }

    @Test
    void noFieldIsNull() {
        GameState state = makeState(0);
        assertNotNull(state.gameMap);
        assertNotNull(state.economy);
        assertNotNull(state.timeManager);
        assertNotNull(state.vehicleManager);
        assertNotNull(state.forestManager);
    }

    @Test
    void serialVersionUidIsStable() throws Exception {
        var field = GameState.class.getDeclaredField("serialVersionUID");
        field.setAccessible(true);
        long uid = (long) field.get(null);
        assertEquals(1L, uid);
    }
}
