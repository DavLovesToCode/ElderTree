package ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import manager.LineageManager;
import manager.WaveManager;
import model.Enemy;
import model.Role;
import model.SentinelNode;
import model.TreeNode;

public class ConsoleUI {
    private final Scanner scanner = new Scanner(System.in);

    public void renderScreen(int turnCount, LineageManager lineage, WaveManager waves, List<String> eventLog) {
        System.out.println("\n================================================================================");
        System.out.printf(" TURN %-3d | Essence: %-7.0f | Sap: %-5.0f | Amber: %-5.0f | Grief: %d/35 %s\n",
                turnCount,
                lineage.getSolarEssence(),
                lineage.getConcentratedSap(),
                lineage.getAncientAmber(),
                lineage.getGriefPoints(),
                lineage.getNecroticShockTurns() > 0 ? "[SHOCK: " + lineage.getNecroticShockTurns() + "t]" : "");

        TreeNode root = lineage.getRootNode();
        double bloomPct = Math.min(100.0, (lineage.getTotalEnergyAccumulated() / 1000000.0) * 100.0);
        System.out.printf(" Core HP: %.0f/%.0f | Bloom Progress: %.1f%% | Next Blight Wave: %d turn(s)\n",
                root.getHp(), root.getMaxHp(), bloomPct, waves.getTurnsUntilNextWave());
        System.out.println("================================================================================");

        System.out.println("\n--- LIVING LINEAGE TREE ---");
        printTreeRecursive(root, lineage.getNodes(), lineage.getNecroticShockTurns() > 0, "", true);

        List<Enemy> enemies = waves.getEnemies();
        System.out.println("\n--- ACTIVE BLIGHT THREATS (" + enemies.size() + ") ---");
        if (enemies.isEmpty()) {
            System.out.println("  (The perimeter is quiet. No active Blight spores nearby.)");
        } else {
            for (Enemy e : enemies) {
                TreeNode target = lineage.searchById(e.getTargetNodeId());
                String targetName = (target != null)
                        ? ("Node #" + target.getId() + " " + target.getRole().getDisplayName())
                        : "Mother Tree Core";
                String status = (e.getDistanceToTarget() <= 0)
                        ? "ATTACKING!"
                        : String.format("%.0fm away", e.getDistanceToTarget());
                System.out.printf("  [Enemy #%d] %-16s | HP: %4.0f/%-4.0f | Target: %-22s | %s\n",
                        e.getId(), e.getType().getDisplayName(), Math.max(0, e.getHp()), e.getType().getMaxHp(), targetName, status);
            }
        }

        System.out.println("\n--- IN-GAME CHRONICLE (LAST 6 EVENTS) ---");
        int start = Math.max(0, eventLog.size() - 6);
        for (int i = start; i < eventLog.size(); i++) {
            System.out.println("  " + eventLog.get(i));
        }
    }

    private void printTreeRecursive(TreeNode node, List<TreeNode> allNodes, boolean isShocked, String prefix, boolean isTail) {
        String connector = (node.getParentId() == -1) ? "" : (isTail ? "+-- " : "|-- ");

        String yieldInfo = "";
        if (node.getResourceYield() > 0) {
            double multiplier = 1.0;
            for (TreeNode neighbor : allNodes) {
                if (neighbor.getRole() == Role.CATALYST
                        && (neighbor.getId() == node.getParentId() || neighbor.getParentId() == node.getId())) {
                    multiplier += 0.25 * neighbor.getTier();
                }
            }
            double effectiveTurnYield = isShocked ? 0.0 : (node.getResourceYield() * multiplier * 5.0);
            String boostTag = (!isShocked && multiplier > 1.0)
                    ? String.format(" (x%.2f)", multiplier)
                    : "";
            yieldInfo = String.format(" | Yield: +%.0f/turn%s", effectiveTurnYield, boostTag);
        }

        String sentinelInfo = "";
        if (node instanceof SentinelNode) {
            double dist = ((SentinelNode) node).getPatrolDistance();
            sentinelInfo = dist > 0 ? String.format(" | [MARCHING: %.0fm out]", dist) : " | [GUARDING]";
        }

        String costsInfo = (node.getTier() < 5)
                ? String.format(" [Sprout: %.0f | Evolve: %.0f]", node.getSproutCost(), node.getEvolveCost())
                : String.format(" [Sprout: %.0f | MAX TIER]", node.getSproutCost());

        System.out.printf("%s%s#%d %s %s (Gen %d | Tier %d/5) HP: %.0f/%.0f%s%s%s\n",
                prefix, connector, node.getId(), node.getRole().getTag(), node.getRole().getDisplayName(),
                node.getGeneration(), node.getTier(), Math.max(0, node.getHp()), node.getMaxHp(),
                yieldInfo, sentinelInfo, costsInfo);

        List<TreeNode> children = new ArrayList<>();
        for (TreeNode n : allNodes) {
            if (n.getParentId() == node.getId()) children.add(n);
        }

        for (int i = 0; i < children.size(); i++) {
            String nextPrefix = (node.getParentId() == -1) ? "  " : prefix + (isTail ? "    " : "|   ");
            printTreeRecursive(children.get(i), allNodes, isShocked, nextPrefix, i == children.size() - 1);
        }
    }

    public String promptCommand() {
        System.out.println("\n--- COMMANDS ---");
        System.out.println("[1] Sprout Offspring Branch");
        System.out.println("[2] Nurture / Evolve Branch Tier");
        System.out.println("[3] Prune Branch (+Sap, +Grief, Cascades to Children)");
        System.out.println("[4] Strike Blight Enemy Manually (Hand of Progenitor: 40 DMG)");
        System.out.println("[5] Advance Time (1 Turn / 5 Seconds)");
        System.out.println("[6] Ascend Mother Tree (Prestige Reset)");
        System.out.println("[7] Lineage Directory (Sort & Search Nodes)");
        System.out.println("[0] Quit");
        System.out.print("Enter command: ");
        return scanner.nextLine().trim();
    }

    public Role promptPlayableRole(double cost) {
        System.out.println("\nChoose Offspring Role (Cost: " + String.format("%.0f", cost) + " Essence):");
        Role[] playableRoles = {Role.HARVESTER, Role.PROTECTOR, Role.MYSTIC, Role.CATALYST, Role.SENTINEL};
        for (int i = 0; i < playableRoles.length; i++) {
            System.out.printf("  [%d] %-6s %-10s - %s\n",
                    i + 1,
                    playableRoles[i].getTag(),
                    playableRoles[i].getDisplayName(),
                    playableRoles[i].getDescription());
        }
        int idx = promptInt("Choice (1-5): ") - 1;
        if (idx < 0 || idx >= playableRoles.length) return null;
        return playableRoles[idx];
    }

    public void showDirectoryMenu(LineageManager lineage) {
        System.out.println("\n--- LINEAGE DIRECTORY (SORT & SEARCH) ---");
        System.out.println("[1] Sort Nodes by Tier (High -> Low)");
        System.out.println("[2] Sort Nodes by Lowest HP % (Urgent Repairs)");
        System.out.println("[3] Search Node by ID");
        System.out.println("[4] Search Nodes by Role");
        System.out.print("Choose query (1-4): ");
        String sub = scanner.nextLine().trim();

        if ("1".equals(sub)) {
            System.out.println("\n[Sorted by Tier Descending]");
            for (TreeNode n : lineage.sortByTierDescending()) {
                System.out.printf("  #%d %s %s | Tier %d/5 | Gen %d | HP: %.0f/%.0f\n",
                        n.getId(), n.getRole().getTag(), n.getRole().getDisplayName(), n.getTier(), n.getGeneration(), n.getHp(), n.getMaxHp());
            }
        } else if ("2".equals(sub)) {
            System.out.println("\n[Sorted by Lowest HP %]");
            for (TreeNode n : lineage.sortByLowestHpPercent()) {
                double pct = (n.getHp() / n.getMaxHp()) * 100.0;
                System.out.printf("  #%d %s %s | HP: %.0f/%.0f (%.0f%%) | Tier %d\n",
                        n.getId(), n.getRole().getTag(), n.getRole().getDisplayName(), n.getHp(), n.getMaxHp(), pct, n.getTier());
            }
        } else if ("3".equals(sub)) {
            int id = promptInt("Enter Node ID to search: ");
            TreeNode found = lineage.searchById(id);
            if (found == null) {
                System.out.println("  No node found with ID #" + id);
            } else {
                System.out.printf("  FOUND -> #%d %s %s | Parent: #%d | Gen %d | Tier %d/5 | HP: %.0f/%.0f\n",
                        found.getId(), found.getRole().getTag(), found.getRole().getDisplayName(),
                        found.getParentId(), found.getGeneration(), found.getTier(), found.getHp(), found.getMaxHp());
            }
        } else if ("4".equals(sub)) {
            Role[] roles = Role.values();
            for (int i = 0; i < roles.length; i++) {
                System.out.printf("  [%d] %s %s\n", i + 1, roles[i].getTag(), roles[i].getDisplayName());
            }
            int idx = promptInt("Select Role (1-" + roles.length + "): ") - 1;
            if (idx < 0 || idx >= roles.length) {
                System.out.println("  Invalid role.");
                return;
            }
            List<TreeNode> matches = lineage.searchByRole(roles[idx]);
            System.out.println("\n[Search Results for " + roles[idx].getDisplayName() + "]");
            if (matches.isEmpty()) {
                System.out.println("  No active nodes with that role.");
            } else {
                for (TreeNode n : matches) {
                    System.out.printf("  #%d %s (Gen %d | Tier %d/5) HP: %.0f/%.0f\n",
                            n.getId(), n.getRole().getDisplayName(), n.getGeneration(), n.getTier(), n.getHp(), n.getMaxHp());
                }
            }
        } else {
            System.out.println("Invalid directory option.");
        }
    }

    public String promptGameOver(String reason, int waveCount, double totalEnergy) {
        System.out.println("\n============================================================");
        System.out.println("                   [!] LINEAGE SEVERED [!]                  ");
        System.out.println("============================================================");
        System.out.println("Reason: " + reason);
        System.out.println("Final Stats -> Wave: " + waveCount + " | Total Energy: " + String.format("%.0f", totalEnergy));
        System.out.println("\n[1] Rebirth & Ascend Lineage (Keep Ancient Amber)");
        System.out.println("[0] Exit Game");

        while (true) {
            System.out.print("\nChoose option (1 or 0): ");
            String input = scanner.nextLine().trim();
            if ("1".equals(input) || "0".equals(input)) {
                return input;
            }
            System.out.println("Invalid option. Please enter 1 to Rebirth or 0 to Exit.");
        }
    }

    public String promptVictory() {
        System.out.println("\n============================================================");
        System.out.println("              *** THE GREAT BLOOM ACHIEVED! ***             ");
        System.out.println("============================================================");
        System.out.println("Your lineage reached Generation 10, Tier 5 Paragon, and 1,000,000 Energy!");
        System.out.println("[1] Ascend & Continue Endless Mode");
        System.out.println("[0] Exit Game");

        while (true) {
            System.out.print("\nChoose option (1 or 0): ");
            String input = scanner.nextLine().trim();
            if ("1".equals(input) || "0".equals(input)) {
                return input;
            }
            System.out.println("Invalid option. Please enter 1 to Ascend or 0 to Exit.");
        }
    }

    public int promptInt(String prompt) {
        System.out.print(prompt);
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}