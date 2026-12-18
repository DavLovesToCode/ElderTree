package manager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import model.HarvesterNode;
import model.MysticNode;
import model.Role;
import model.SentinelNode;
import model.TreeNode;

public class LineageManager {
    private TreeNode rootNode;
    private final List<TreeNode> nodes = new ArrayList<>();

    private double solarEssence = 250.0;
    private double concentratedSap = 10.0;
    private double ancientAmber = 0.0;
    private double totalEnergyAccumulated = 0.0;

    private int griefPoints = 0;
    private int necroticShockTurns = 0;

    public void initialize(boolean isAscension, int waveCount) {
        if (isAscension) {
            double amberEarned = nodes.size() + (waveCount * 2.0);
            ancientAmber += amberEarned;
        }

        TreeNode.resetIdCounter();
        nodes.clear();

        solarEssence = 250.0 + (ancientAmber * 25.0);
        griefPoints = 0;
        necroticShockTurns = 0;

        rootNode = new TreeNode(-1, 0, Role.MOTHER_TREE);
        rootNode.configureRootHp(1000.0 + (ancientAmber * 50.0));
        nodes.add(rootNode);
    }

    public double calculateAscensionReward(int waveCount) {
        return nodes.size() + (waveCount * 2.0);
    }

    // CREATE
    public TreeNode sproutNode(TreeNode parent, Role chosenRole) {
        if (parent == null) return null;
        double cost = parent.getSproutCost();
        if (solarEssence < cost) return null;

        solarEssence -= cost;
        int nextGen = parent.getGeneration() + 1;
        TreeNode child;
        switch (chosenRole) {
            case HARVESTER:
                child = new HarvesterNode(parent.getId(), nextGen);
                break;
            case MYSTIC:
                child = new MysticNode(parent.getId(), nextGen);
                break;
            case SENTINEL:
                child = new SentinelNode(parent.getId(), nextGen);
                break;
            default:
                child = new TreeNode(parent.getId(), nextGen, chosenRole);
                break;
        }
        nodes.add(child);
        return child;
    }

    // UPDATE
    public boolean evolveNode(TreeNode node) {
        if (node == null || node.getTier() >= 5) return false;
        double cost = node.getEvolveCost();
        if (solarEssence < cost) return false;

        solarEssence -= cost;
        node.evolve();
        return true;
    }

    // DELETE (Cascading prune with Grief & Sap calculation)
    public int pruneNode(TreeNode node) {
        if (node == null || node == rootNode) return 0;

        int griefAdd = node.getGeneration() >= 3 ? 3 : 1;
        if (node.getTier() >= 4) griefAdd = 10;
        griefPoints += griefAdd;

        if (griefPoints >= 25 && griefPoints < 35) {
            necroticShockTurns = 6;
        }

        concentratedSap += 15.0 * node.getTier();
        return removeNodeAndDescendants(node);
    }

    public int removeNodeAndDescendants(TreeNode parent) {
        int count = 1;
        nodes.remove(parent);
        for (TreeNode n : new ArrayList<>(nodes)) {
            if (n.getParentId() == parent.getId()) {
                count += removeNodeAndDescendants(n);
            }
        }
        return count;
    }

    // SEARCHING
    public TreeNode searchById(int id) {
        for (TreeNode n : nodes) {
            if (n.getId() == id) return n;
        }
        return null;
    }

    public List<TreeNode> searchByRole(Role targetRole) {
        List<TreeNode> results = new ArrayList<>();
        for (TreeNode n : nodes) {
            if (n.getRole() == targetRole) {
                results.add(n);
            }
        }
        return results;
    }

    // SORTING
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

    public void advanceEconomyAndHealing(double dtSeconds) {
        if (necroticShockTurns > 0) {
            necroticShockTurns--;
        } else {
            double incomePerSec = 0.0;
            for (TreeNode n : nodes) {
                double yield = n.getResourceYield();
                if (yield > 0.0) {
                    // Apply +25% per Tier from any connected Catalyst (parent or child)
                    double multiplier = 1.0;
                    for (TreeNode neighbor : nodes) {
                        if (neighbor.getRole() == Role.CATALYST
                                && (neighbor.getId() == n.getParentId() || neighbor.getParentId() == n.getId())) {
                            multiplier += 0.25 * neighbor.getTier();
                        }
                    }
                    yield *= multiplier;
                }
                incomePerSec += yield;
            }
            double gained = incomePerSec * dtSeconds;
            solarEssence += gained;
            totalEnergyAccumulated += gained;
        }

        for (TreeNode n : nodes) {
            if (n.getHealPower() > 0.0) {
                double heal = n.getHealPower() * dtSeconds * 3.0;
                for (TreeNode target : nodes) {
                    if (target.getId() == n.getParentId() || target.getParentId() == n.getId()) {
                        target.heal(heal);
                    }
                }
            }
        }
    }

    public TreeNode getRootNode() {
        return rootNode;
    }

    public List<TreeNode> getNodes() {
        return nodes;
    }

    public double getSolarEssence() {
        return solarEssence;
    }

    public double getConcentratedSap() {
        return concentratedSap;
    }

    public double getAncientAmber() {
        return ancientAmber;
    }

    public double getTotalEnergyAccumulated() {
        return totalEnergyAccumulated;
    }

    public int getGriefPoints() {
        return griefPoints;
    }

    public int getNecroticShockTurns() {
        return necroticShockTurns;
    }
    
    public double drainSolarEssence(double amount) {
        double drained = Math.min(solarEssence, amount);
        solarEssence -= drained;
        return drained;
    }

    public void inflictBlightGrief(int amount) {
        griefPoints += amount;
        if (griefPoints >= 25 && griefPoints < 35 && necroticShockTurns == 0) {
            necroticShockTurns = 6;
        }
    }
}