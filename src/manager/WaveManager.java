package manager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import model.Enemy;
import model.EnemyType;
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

        target.takeDamage(damage);
        logs.add("Hand of Progenitor struck Enemy #" + target.getId() + " (" + target.getType().getDisplayName() + ") for " + String.format("%.0f", damage) + " DMG!");
        if (target.isDead()) {
            logs.add("Enemy #" + target.getId() + " (" + target.getType().getDisplayName() + ") was obliterated!");
            enemies.remove(target);
        }
        return true;
    }

    public void advanceCombat(double dtSeconds, LineageManager lineage, List<String> logs) {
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
                    double walkSpeed = 25.0 + (sentinel.getTier() * 5.0);
                    sentinel.setPatrolDistance(Math.min(nearest.getDistanceToTarget(), sentinel.getPatrolDistance() + walkSpeed * dtSeconds));
                    double dmg = sentinel.getSentinelDps() * dtSeconds;
                    nearest.takeDamage(dmg);
                    logs.add("Sentinel #" + sentinel.getId() + " marched out (" + String.format("%.0fm", sentinel.getPatrolDistance()) + ") and hit "
                            + nearest.getType().getDisplayName() + " #" + nearest.getId() + " for " + String.format("%.0f", dmg) + " DMG!");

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

        // 2. Enemy Movement & Cascading Branch Destruction
        TreeNode root = lineage.getRootNode();
        for (Enemy enemy : new ArrayList<>(enemies)) {
            TreeNode target = lineage.searchById(enemy.getTargetNodeId());
            if (target == null) {
                target = root;
                enemy.setTargetNodeId(root.getId());
            }

            if (enemy.getDistanceToTarget() > 0.0) {
                enemy.advanceTowardTarget(dtSeconds);
            } else {
                double dmg = enemy.getType().getDps() * dtSeconds;
                target.takeDamage(dmg);

                if (target.getHp() <= 0.0 && target != root) {
                    int lost = lineage.removeNodeAndDescendants(target);
                    logs.add("BRANCH SEVERED! #" + target.getId() + " " + target.getRole().getDisplayName()
                            + " was killed by Blight, taking " + (lost - 1) + " child branch(es) with it!");
                    enemies.remove(enemy);
                }
            }
        }

        // 3. Wave Countdown
        turnsUntilNextWave--;
        if (turnsUntilNextWave <= 0) {
            spawnBlightWave(lineage.getNodes(), logs);
            turnsUntilNextWave = 6;
        }
    }

    private void spawnBlightWave(List<TreeNode> nodes, List<String> logs) {
        waveCount++;
        int count = 1 + (waveCount / 2);
        EnemyType[] types = EnemyType.values();
        EnemyType type = types[Math.min(waveCount % types.length, types.length - 1)];
        logs.add("WARNING: Blight Wave #" + waveCount + " arrived! (" + count + "x " + type.getDisplayName() + ")");

        for (int i = 0; i < count; i++) {
            TreeNode target = nodes.get(random.nextInt(nodes.size()));
            enemies.add(new Enemy(type, 80.0 + (i * 15.0), target.getId()));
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