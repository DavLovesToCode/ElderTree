package model;

public enum Role {
    MOTHER_TREE("Mother Tree Core", "[CORE]", "Central root lifeline; game ends if HP reaches 0."),
    HARVESTER("Harvester", "[HARV]", "Generates Solar Essence every turn (scales with Tier & Gen)."),
    PROTECTOR("Protector", "[PROT]", "Reinforced tank branch with double HP to absorb Blight attacks."),
    MYSTIC("Mystic", "[MYST]", "Passively heals its parent and child branches every turn."),
    CATALYST("Catalyst", "[CATL]", "Amplifies connected Harvester Essence output (+25% per Tier)."),
    SENTINEL("Sentinel", "[SENT]", "Marches out to automatically attack approaching Blight enemies.");

    private final String displayName;
    private final String tag;
    private final String description;

    Role(String displayName, String tag, String description) {
        this.displayName = displayName;
        this.tag = tag;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getTag() {
        return tag;
    }

    public String getDescription() {
        return description;
    }
}