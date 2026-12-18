package manager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import model.Role;
import model.TreeNode;
import ui.ConsoleUI;

public class GameEngine {
    private final LineageManager lineage = new LineageManager();
    private final WaveManager waves = new WaveManager();
    private final ConsoleUI ui = new ConsoleUI();

    private final List<String> eventLog = new ArrayList<>();
    private final Set<String> unlockedAchievements = new HashSet<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

    private int turnCount = 1;
    private boolean isGameOver = false;
    private boolean isVictory = false;
    private String gameOverReason = "";

    public void run() {
        initNewRun(false);

        while (true) {
            ui.renderScreen(turnCount, lineage, waves, eventLog);

            if (isGameOver) {
                String choice = ui.promptGameOver(gameOverReason, waves.getWaveCount(), lineage.getTotalEnergyAccumulated());
                if ("1".equals(choice)) {
                    initNewRun(true);
                    continue;
                } else if ("0".equals(choice)) {
                    System.out.println("Farewell, Progenitor.");
                    break;
                }
            }

            if (isVictory) {
                String choice = ui.promptVictory();
                if ("1".equals(choice)) {
                    isVictory = false;
                    initNewRun(true);
                    continue;
                } else if ("0".equals(choice)) {
                    System.out.println("Farewell, Progenitor.");
                    break;
                }
            }

            String cmd = ui.promptCommand();
            if (!handleCommand(cmd)) {
                break;
            }
        }
    }

    private void initNewRun(boolean isAscension) {
        if (isAscension) {
            double amberEarned = lineage.calculateAscensionReward(waves.getWaveCount());
            lineage.initialize(true, waves.getWaveCount());
            logEvent("ASCENSION! Mother Tree reborn with +" + String.format("%.0f", amberEarned) + " Ancient Amber.");
        } else {
            eventLog.clear();
            lineage.initialize(false, 0);
            logEvent("Mother Tree rooted. Lineage initialized.");
        }

        waves.reset();
        turnCount = 1;
        isGameOver = false;
        isVictory = false;

        triggerAchievement("Awaken the Core", "Planted the foundational Mother Tree root.");
    }

    private boolean handleCommand(String choice) {
        switch (choice) {
            case "1":
                handleSprout();
                break;
            case "2":
                handleEvolve();
                break;
            case "3":
                handlePrune();
                break;
            case "4":
                handleManualStrike();
                break;
            case "5":
                advanceTurn(5.0);
                break;
            case "6":
                initNewRun(true);
                break;
            case "7":
                ui.showDirectoryMenu(lineage);
                break;
            case "0":
                System.out.println("Exiting game...");
                return false;
            default:
                System.out.println("Invalid command. Please choose 0-7.");
        }
        return true;
    }

    private void handleSprout() {
        int parentId = ui.promptInt("Enter Parent Node ID to sprout from: ");
        TreeNode parent = lineage.searchById(parentId);
        if (parent == null) {
            System.out.println("Node ID not found.");
            return;
        }

        double cost = parent.getSproutCost();
        if (lineage.getSolarEssence() < cost) {
            logEvent("Failed to sprout from #" + parent.getId() + ": Requires " + String.format("%.0f", cost) + " Essence.");
            return;
        }

        Role chosen = ui.promptPlayableRole(cost);
        if (chosen == null) {
            System.out.println("Invalid role selection.");
            return;
        }

        TreeNode child = lineage.sproutNode(parent, chosen);
        logEvent("Sprouted #" + child.getId() + " " + chosen.getDisplayName() + " (Gen " + child.getGeneration()
                + ") from #" + parent.getId() + " for " + String.format("%.0f", cost) + " Essence.");
        advanceTurn(2.0);
    }

    private void handleEvolve() {
        int id = ui.promptInt("Enter Node ID to evolve: ");
        TreeNode node = lineage.searchById(id);
        if (node == null) {
            System.out.println("Node ID not found.");
            return;
        }
        if (node.getTier() >= 5) {
            System.out.println("Node is already at Max Tier (5/5).");
            return;
        }

        double cost = node.getEvolveCost();
        if (!lineage.evolveNode(node)) {
            logEvent("Upgrade failed for #" + node.getId() + ": Requires " + String.format("%.0f", cost) + " Essence.");
            return;
        }

        logEvent("EVOLUTION! #" + node.getId() + " " + node.getRole().getDisplayName()
                + " evolved to Tier " + node.getTier() + " (Cost: " + String.format("%.0f", cost) + ").");
        advanceTurn(2.0);
    }

    private void handlePrune() {
        int id = ui.promptInt("Enter Node ID to prune (cannot prune #1 Core): ");
        TreeNode node = lineage.searchById(id);
        if (node == null || node == lineage.getRootNode()) {
            System.out.println("Invalid node or cannot prune the Mother Tree Core.");
            return;
        }

        int tierBefore = node.getTier();
        int genBefore = node.getGeneration();
        String roleName = node.getRole().getDisplayName();
        int removedCount = lineage.pruneNode(node);

        int griefAdded = (tierBefore >= 4) ? 10 : (genBefore >= 3 ? 3 : 1);
        double sapEarned = 15.0 * tierBefore;

        if (lineage.getGriefPoints() >= 25 && lineage.getGriefPoints() < 35) {
            logEvent("WARNING: Grief reached " + lineage.getGriefPoints() + "! Mother Tree entered Necrotic Shock (0 Income for 6 turns)!");
        }
        logEvent("Pruned #" + id + " " + roleName + " (and " + (removedCount - 1)
                + " downstream branch(es)). +" + sapEarned + " Sap, +" + griefAdded + " Grief.");
        advanceTurn(2.0);
    }

    private void handleManualStrike() {
        if (waves.getEnemies().isEmpty()) {
            System.out.println("No active enemies to strike!");
            return;
        }
        int enemyId = ui.promptInt("Enter Enemy ID to strike: ");
        List<String> turnMessages = new ArrayList<>();
        if (!waves.strikeEnemy(enemyId, 40.0, turnMessages)) {
            System.out.println("Enemy ID not found.");
            return;
        }
        for (String msg : turnMessages) {
            logEvent(msg);
        }
        advanceTurn(1.0);
    }

    private void advanceTurn(double dtSeconds) {
        turnCount++;
        lineage.advanceEconomyAndHealing(dtSeconds);

        List<String> combatMessages = new ArrayList<>();
        waves.advanceCombat(dtSeconds, lineage, combatMessages);
        for (String msg : combatMessages) {
            logEvent(msg);
        }

        checkAchievements();
        checkWinCondition();
        checkLossConditions();
    }

    private void checkAchievements() {
        if (lineage.getNodes().size() >= 15) {
            triggerAchievement("Awaken the Canopy", "Managed 15 active nodes simultaneously.");
        }
        if (lineage.getNodes().stream().anyMatch(n -> n.getTier() == 5)) {
            triggerAchievement("Ancestral Mastery", "Nurtured a branch to Tier 5 Paragon.");
        }
        if (waves.getWaveCount() >= 5) {
            triggerAchievement("Blight Cleanser", "Survived 5 consecutive Blight Waves.");
        }
        if (lineage.getNodes().stream().anyMatch(n -> n.getGeneration() >= 7)) {
            triggerAchievement("Eternal Lineage", "Sprouted a branch in Generation 7 or higher.");
        }
    }

    private void triggerAchievement(String title, String description) {
        if (unlockedAchievements.add(title)) {
            logEvent("[ACHIEVEMENT UNLOCKED] " + title + " - " + description);
        }
    }

    private void checkLossConditions() {
        if (lineage.getGriefPoints() >= 35) {
            isGameOver = true;
            gameOverReason = "Generational Collapse: Excessive pruning shattered the lineage (Grief >= 35).";
        } else if (lineage.getRootNode().getHp() <= 0) {
            isGameOver = true;
            gameOverReason = "Root Core Corruption: Blight forces destroyed the Mother Tree Core.";
        } else if (lineage.getNodes().size() == 1 && lineage.getSolarEssence() < 100) {
            isGameOver = true;
            gameOverReason = "Canopy Extinction: No surviving branches remain and Essence is below 100.";
        }
    }

    private void checkWinCondition() {
        if (isVictory) return;
        int maxGen = lineage.getNodes().stream().mapToInt(TreeNode::getGeneration).max().orElse(0);
        boolean hasParagon = lineage.getNodes().stream().anyMatch(n -> n.getTier() == 5);
        if (maxGen >= 10 && lineage.getTotalEnergyAccumulated() >= 1000000.0 && hasParagon) {
            isVictory = true;
            triggerAchievement("The Great Bloom", "Reached Generation 10, Tier 5 Paragon & 1,000,000 Energy!");
        }
    }

    private void logEvent(String msg) {
        eventLog.add("[" + timeFormat.format(new Date()) + "] " + msg);
    }
}