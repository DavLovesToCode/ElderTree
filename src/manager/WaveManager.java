package manager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import model.Enemy;
import model.EnemyType;
import model.Role;
import model.SentinelNode;
import model.TreeNode;

public class WaveManager {
    private final List<Enemy> enemies = new ArrayList<>();
    private final Random random = new Random();
    private int waveCount = 0;
    private int turnsUntilNextWave = 5;

    public void reset() {
        Enemy.resetIdCounter();
        enemies.clear();
        waveCount = 0;
        turnsUntilNextWave = 5;
    }

    public Enemy findEnemyById(int id) {
        for (Enemy e : enemies) {
            if (e.getId() == id) return e;
        }
        return null;
    }

    public boolean strikeEnemy(int enemyId, double damage, List<String> logs) {
        Enemy target = findEnemyById(enemyId);
        if (target == null) return false;

        double hpBefore = target.getHp();
        target.takeDamage(damage);
        double actualDmg = Math.max(0.0, hpBefore - Math.max(0.0, target.getHp()));

        String note = (target.getType() == EnemyType.MOLD) ? " [Carapace -40%]" : "";
        logs.add("Hand of Progenitor struck Enemy #" + target.getId() + " (" + target.getType().getDisplayName()
                + ") for " + String.format("%.0f", actualDmg) + " DMG!" + note);

        if (target.isDead()) {
            logs.add("Enemy #" + target.getId() + " (" + target.getType().getDisplayName() + ") was obliterated!");
            enemies.remove(target);
        }
        return true;
    }

    public void advanceCombat(double dtSeconds, LineageManager lineage, List<String> logs) {
        // Check if any Rot Weaver is actively webbing Sentinels
        boolean weaverEntangleActive = enemies.stream().anyMatch(e -> e.getType() == EnemyType.WEAVER);
        double sentinelDebuff = weaverEntangleActive ? 0.50 : 1.0;

        // 1. Sentinel Walking & Auto-Attack AI
        for (TreeNode node : lineage.getNodes()) {
            if (node instanceof SentinelNode) {
                SentinelNode sentinel = (SentinelNode) node;
                double maxRange = 120.0 + (sentinel.getTier() * 30.0);
                Enemy nearest = null;
                double minDist = Double.MAX_VALUE;

                for (Enemy e : enemies) {
                    if (e.getDistanceToTarget() <= maxRange && e.getDistanceToTarget() < minDist) {
                        minDist = e.getDistanceToTarget();
                        nearest = e;
                    }
                }

                if (nearest != null) {
                    double walkSpeed = (25.0 + (sentinel.getTier() * 5.0)) * sentinelDebuff;
                    sentinel.setPatrolDistance(Math.min(nearest.getDistanceToTarget(), sentinel.getPatrolDistance() + walkSpeed * dtSeconds));

                    double hpBefore = nearest.getHp();
                    double rawDmg = sentinel.getSentinelDps() * dtSeconds * sentinelDebuff;
                    nearest.takeDamage(rawDmg);
                    double actualDmg = Math.max(0.0, hpBefore - Math.max(0.0, nearest.getHp()));

                    logs.add("Sentinel #" + sentinel.getId() + " marched out (" + String.format("%.0fm", sentinel.getPatrolDistance())
                            + ") and hit " + nearest.getType().getDisplayName() + " #" + nearest.getId()
                            + " for " + String.format("%.0f", actualDmg) + " DMG"
                            + (weaverEntangleActive ? " [Web Slowed]" : "") + "!");

                    if (nearest.isDead()) {
                        logs.add("Sentinel #" + sentinel.getId() + " neutralized " + nearest.getType().getDisplayName() + " #" + nearest.getId() + "!");
                        enemies.remove(nearest);
                    }
                } else if (sentinel.getPatrolDistance() > 0.0) {
                    sentinel.setPatrolDistance(sentinel.getPatrolDistance() - (20.0 * dtSeconds));
                    if (sentinel.getPatrolDistance() == 0.0) {
                        logs.add("Sentinel #" + sentinel.getId() + " returned to its branch anchor.");
                    }
                }
            }
        }
        
     // 1.5 Protector Taunt Check
        List<TreeNode> protectors = lineage.searchByRole(Role.PROTECTOR);
        if (!protectors.isEmpty() && !enemies.isEmpty()) {
            for (Enemy enemy : enemies) {
                TreeNode currentTarget = lineage.searchById(enemy.getTargetNodeId());
                if (currentTarget != null && currentTarget.getRole() == Role.PROTECTOR) {
                    continue;
                }

                for (TreeNode prot : protectors) {
                    if (random.nextDouble() < prot.getTauntChance()) {
                        enemy.setTargetNodeId(prot.getId());
                        logs.add("TAUNT! Protector #" + prot.getId() + " drew the aggro of "
                                + enemy.getType().getDisplayName() + " #" + enemy.getId() + "!");
                        break;
                    }
                }
            }
        }

        // 2. Enemy Movement, Special Mechanics & Cascading Branch Destruction
        TreeNode root = lineage.getRootNode();
        boolean sovereignAuraTriggered = false;

        for (Enemy enemy : new ArrayList<>(enemies)) {
            TreeNode target = lineage.searchById(enemy.getTargetNodeId());
            if (target == null) {
                target = chooseTargetForType(enemy.getType(), lineage.getNodes(), root);
                enemy.setTargetNodeId(target.getId());
            }

            if (enemy.getDistanceToTarget() > 0.0) {
                enemy.advanceTowardTarget(dtSeconds);
            } else {
                double dmg = enemy.getType().getDps() * dtSeconds;
                target.takeDamage(dmg);

                // Special Attack Mechanics by EnemyType
                switch (enemy.getType()) {
                    case PARASITE:
                        double leechedHp = dmg * 0.50;
                        enemy.heal(leechedHp);
                        double drainedEssence = lineage.drainSolarEssence(5.0 * dtSeconds);
                        logs.add("Decay Parasite #" + enemy.getId() + " leeched +" + String.format("%.0f", leechedHp)
                                + " HP and drained " + String.format("%.0f", drainedEssence) + " Essence!");
                        break;

                    case SOVEREIGN:
                        double splashDmg = dmg * 0.50;
                        for (TreeNode branch : new ArrayList<>(lineage.getNodes())) {
                            if (branch.getGeneration() == 1 && branch.getId() != target.getId()) {
                                branch.takeDamage(splashDmg);
                                if (branch.getHp() <= 0.0) {
                                    int lost = lineage.removeNodeAndDescendants(branch);
                                    logs.add("SOVEREIGN SPLASH! #" + branch.getId() + " " + branch.getRole().getDisplayName()
                                            + " collapsed (and " + (lost - 1) + " child branch(es))!");
                                }
                            }
                        }
                        break;

                    default:
                        break;
                }

                if (target.getHp() <= 0.0 && target != root) {
                    int lost = lineage.removeNodeAndDescendants(target);
                    logs.add("BRANCH SEVERED! #" + target.getId() + " " + target.getRole().getDisplayName()
                            + " was killed by Blight, taking " + (lost - 1) + " child branch(es) with it!");
                    enemies.remove(enemy);
                }
            }

            // Void Sovereign passive Grief aura while alive
            if (enemy.getType() == EnemyType.SOVEREIGN && !sovereignAuraTriggered) {
                lineage.inflictBlightGrief(1);
                sovereignAuraTriggered = true;
                logs.add("Void Sovereign's Necrotic Aura inflicted +1 Grief (" + lineage.getGriefPoints() + "/35)!");
            }
        }

        // 3. Wave Countdown
        turnsUntilNextWave--;
        if (turnsUntilNextWave <= 0) {
            spawnBlightWave(lineage.getNodes(), root, logs);
            turnsUntilNextWave = 6;
        }
    }

    private void spawnBlightWave(List<TreeNode> nodes, TreeNode root, List<String> logs) {
        waveCount++;
        EnemyType[] types = EnemyType.values();
        EnemyType type = types[Math.min(waveCount % types.length, types.length - 1)];

        // Blight Spores spawn +2 extra swarm units
        int count = 1 + (waveCount / 2) + (type == EnemyType.SPORE ? 2 : 0);
        logs.add("WARNING: Blight Wave #" + waveCount + " arrived! (" + count + "x " + type.getDisplayName() + ")");

        for (int i = 0; i < count; i++) {
            TreeNode target = chooseTargetForType(type, nodes, root);
            enemies.add(new Enemy(type, 80.0 + (i * 15.0), target.getId()));
        }
    }

    private TreeNode chooseTargetForType(EnemyType type, List<TreeNode> nodes, TreeNode root) {
        switch (type) {
            case SPORE:
                // Targets outermost branches (highest generation)
                return nodes.stream()
                        .max(Comparator.comparingInt(TreeNode::getGeneration))
                        .orElse(root);

            case WEAVER:
                // Hunts support branches (Harvester, Mystic, Catalyst) first
                List<TreeNode> supports = new ArrayList<>();
                for (TreeNode n : nodes) {
                    if (n.getRole() == Role.HARVESTER || n.getRole() == Role.MYSTIC || n.getRole() == Role.CATALYST) {
                        supports.add(n);
                    }
                }
                if (!supports.isEmpty()) {
                    return supports.get(random.nextInt(supports.size()));
                }
                return root;

            case SOVEREIGN:
                // Always marches straight for the Mother Tree Core
                return root;

            default:
                return nodes.get(random.nextInt(nodes.size()));
        }
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    public int getWaveCount() {
        return waveCount;
    }

    public int getTurnsUntilNextWave() {
        return turnsUntilNextWave;
    }
}