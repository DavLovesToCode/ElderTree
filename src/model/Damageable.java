package model;

public abstract class Damageable {
    protected double hp;
    protected double maxHp;

    public Damageable(double maxHp) {
        this.maxHp = maxHp;
        this.hp = maxHp;
    }

    // Abstract method: each subclass defines its own damage calculation
    public abstract void takeDamage(double amount);

    public void heal(double amount) {
        hp = Math.min(maxHp, hp + amount);
    }

    public boolean isDead() {
        return hp <= 0.0;
    }

    public double getHp() {
        return hp;
    }

    public double getMaxHp() {
        return maxHp;
    }
}