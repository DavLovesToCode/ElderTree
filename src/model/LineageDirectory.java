package model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// AGGREGATION: Holds references to TreeNode objects owned by LineageManager
public class LineageDirectory {
    private final List<TreeNode> nodes;

    public LineageDirectory(List<TreeNode> externalNodes) {
        this.nodes = new ArrayList<>(externalNodes);
    }

    public List<TreeNode> sortByTierDescending() {
        List<TreeNode> sorted = new ArrayList<>(nodes);
        sorted.sort(Comparator.comparingInt(TreeNode::getTier).reversed()
                .thenComparingInt(TreeNode::getGeneration));
        return sorted;
    }

    public List<TreeNode> sortByLowestHpPercent() {
        List<TreeNode> sorted = new ArrayList<>(nodes);
        sorted.sort(Comparator.comparingDouble(n -> n.getHp() / n.getMaxHp()));
        return sorted;
    }

    public List<TreeNode> filterByRole(Role targetRole) {
        List<TreeNode> results = new ArrayList<>();
        for (TreeNode n : nodes) {
            if (n.getRole() == targetRole) {
                results.add(n);
            }
        }
        return results;
    }
}