package Game.Engine.Buildings;

/** The groups the build menu is split into. Each building reports its own via {@link Building#getCategory()}. */
public enum BuildCategory {
    DWELLINGS("Dwellings"),
    WORKPLACES("Workspaces"),
    RECREATION("Recreation"),
    MISC("Misc");

    private final String label;

    BuildCategory(String label) { this.label = label; }

    public String getLabel() { return label; }
}
