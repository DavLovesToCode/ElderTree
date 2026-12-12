package model;

public class MysticNode extends TreeNode {
    public MysticNode(int parentId, int generation) {
        super(parentId, generation, Role.MYSTIC);
    }

    @Override
    public double getHealPower() {
        return 2.0 * getTier();
    }
}