package model;

public class SentinelNode extends TreeNode {
    private double patrolDistance = 0.0;

    public SentinelNode(int parentId, int generation) {
        super(parentId, generation, Role.SENTINEL);
    }

    @Override
    public double getSentinelDps() {
        return 15.0 * getTier();
    }

    public double getPatrolDistance() {
        return patrolDistance;
    }

    public void setPatrolDistance(double patrolDistance) {
        this.patrolDistance = Math.max(0.0, patrolDistance);
    }
}