package model;

public class TreeNode {
    private static int idCounter = 1;

    private final int id;
    private final int parentId;
    private final int generation;
    private final Role role;
    private int tier;
    private double hp;
    private double maxHp;

    public TreeNode(int parentId, int generation, Role role) {
        this.id = idCounter++;
        this.parentId = parentId;
        this.generation = generation;
        this.role = role;
        this.tier = 1;
        this.maxHp = 100.0;
        this.hp = 100.0;
    }

    public static void resetIdCounter() {
        idCounter = 1;
    }

    // Polymorphic hooks overridden by specialized subclasses
    public double getResourceYield() {
        return 0.0;
    }

    public double getHealPower() {
        return 0.0;
    }

    public double getSentinelDps() {
        return 0.0;
    }

    public double getSproutCost() {
        return Math.round(100.0 * Math.pow(1.25, generation));
    }

    public double getEvolveCost() {
        return 300.0 * tier;
    }

    public void evolve() {
        if (tier < 5) {
            tier++;
            maxHp += 40.0;
            hp = maxHp;
        }
    }

    public void takeDamage(double amount) {
        hp = Math.max(0.0, hp - amount);
    }

    public void heal(double amount) {
        hp = Math.min(maxHp, hp + amount);
    }

    public void configureRootHp(double rootMaxHp) {
        this.maxHp = rootMaxHp;
        this.hp = rootMaxHp;
    }

    public int getId() {
        return id;
    }

    public int getParentId() {
        return parentId;
    }

    public int getGeneration() {
        return generation;
    }

    public Role getRole() {
        return role;
    }

    public int getTier() {
        return tier;
    }

    public double getHp() {
        return hp;
    }

    public double getMaxHp() {
        return maxHp;
    }
}