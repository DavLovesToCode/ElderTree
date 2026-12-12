package model;

public enum EnemyType {
    SPORE("Blight Spore", 30.0, 4.0, 15.0),
    PARASITE("Decay Parasite", 60.0, 2.0, 10.0),
    MOLD("Corruption Mold", 120.0, 5.0, 7.0),
    WEAVER("Rot Weaver", 90.0, 8.0, 12.0),
    SOVEREIGN("Void Sovereign", 500.0, 15.0, 5.0);

    private final String displayName;
    private final double maxHp;
    private final double dps;
    private final double speed;

    EnemyType(String displayName, double maxHp, double dps, double speed) {
        this.displayName = displayName;
        this.maxHp = maxHp;
        this.dps = dps;
        this.speed = speed;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getMaxHp() {
        return maxHp;
    }

    public double getDps() {
        return dps;
    }

    public double getSpeed() {
        return speed;
    }
}