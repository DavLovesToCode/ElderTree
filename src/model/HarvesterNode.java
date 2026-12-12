package model;

public class HarvesterNode extends TreeNode {
    public HarvesterNode(int parentId, int generation) {
        super(parentId, generation, Role.HARVESTER);
    }

    @Override
    public double getResourceYield() {
        return 3.0 * getTier() * (getGeneration() + 1);
    }
}