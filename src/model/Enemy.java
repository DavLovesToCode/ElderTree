package model;

public class Enemy extends Damageable {
    private static int enemyIdCounter = 1;

    private final int id;
    private final EnemyType type;
    private double distanceToTarget;
    private int targetNodeId;

    public Enemy(EnemyType type, double startDistance, int targetNodeId) {
        super(type.getMaxHp());
        this.id = enemyIdCounter++;
        this.type = type;
        this.distanceToTarget = startDistance;
        this.targetNodeId = targetNodeId;
    }

    public static void resetIdCounter() {
        enemyIdCounter = 1;
    }

    public void advanceTowardTarget(double dtSeconds) {
        distanceToTarget = Math.max(0.0, distanceToTarget - (type.getSpeed() * dtSeconds));
    }

    @Override
    public void takeDamage(double amount) {
        double finalDamage = amount;
        // Corruption Mold: Hardened Carapace reduces incoming damage by 40%
        if (type == EnemyType.MOLD) {
            finalDamage *= 0.60;
        }
        hp = Math.max(0.0, hp - finalDamage);
    }

    public int getId() {
        return id;
    }

    public EnemyType getType() {
        return type;
    }

    public double getDistanceToTarget() {
        return distanceToTarget;
    }

    public int getTargetNodeId() {
        return targetNodeId;
    }

    public void setTargetNodeId(int targetNodeId) {
        this.targetNodeId = targetNodeId;
    }
}