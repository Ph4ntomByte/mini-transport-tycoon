package hu.elte.cssr.model;

import java.io.Serializable;
import java.util.List;

/**
 * Serialisable snapshot of all game state used for save/load.
 * All fields are immutable final references to the live model objects.
 */
public class GameState implements Serializable {
    private static final long serialVersionUID = 1L;

    public final GameMap gameMap;
    public final Economy economy;
    public final TimeManager timeManager;
    public final VehicleManager vehicleManager;
    public final ForestManager forestManager;

    public GameState(GameMap gameMap, Economy economy, TimeManager timeManager,
                     VehicleManager vehicleManager, ForestManager forestManager) {
        this.gameMap = gameMap;
        this.economy = economy;
        this.timeManager = timeManager;
        this.vehicleManager = vehicleManager;
        this.forestManager = forestManager;
    }
}