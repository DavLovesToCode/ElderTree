package model;

public class Enemy {
    private static int enemyIdCounter = 1;

    private final int id;
    private final EnemyType type;
    private double hp;
    private double distanceToTarget;
    private int targetNodeId;

    public Enemy(EnemyType type, double startDistance, int targetNodeId) {
        this.id = enemyIdCounter++;
        this.type = type;
        this.hp = type.getMaxHp();
        this.distanceToTarget = startDistance;
        this.targetNodeId = targetNodeId;
    }

    public static void resetIdCounter() {
        enemyIdCounter = 1;
    }

    public void advanceTowardTarget(double dtSeconds) {
        distanceToTarget = Math.max(0.0, distanceToTarget - (type.getSpeed() * dtSeconds));
    }

    public void takeDamage(double amount) {
        double finalDamage = amount;
        // Corruption Mold: Hardened Carapace reduces incoming damage by 40%
        if (type == EnemyType.MOLD) {
            finalDamage *= 0.60;
        }
        hp -= finalDamage;
    }

    public void heal(double amount) {
        hp = Math.min(type.getMaxHp(), hp + amount);
    }

    public boolean isDead() {
        return hp <= 0.0;
    }

    public int getId() {
        return id;
    }

    public EnemyType getType() {
        return type;
    }

    public double getHp() {
        return hp;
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