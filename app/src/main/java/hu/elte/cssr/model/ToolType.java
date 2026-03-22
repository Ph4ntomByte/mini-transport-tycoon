package hu.elte.cssr.model;

public enum ToolType {
    NONE("None"),
    BUILD_ROAD("Build Road"),
    DEMOLISH("Demolish"),
    PLACE_STOP("Place Stop"),
    ROUTES("Routes"),
    VEHICLES("Vehicles");

    private final String displayName;

    ToolType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}