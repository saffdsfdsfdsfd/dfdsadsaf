// 在 GodSword.java 中完全重写防御监控系统
package org.exampl.untitled2.items;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import org.exampl.untitled2.events.RightClickHandler;
import org.exampl.untitled2.util.ClearInventoryManager;
import org.exampl.untitled2.bytecode.BytecodeSystem;
import org.exampl.untitled2.bytecode.EntityBytecodeHooks;
import org.exampl.untitled2.util.GodSwordHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 神剑 - 具有强大能力的武器
 * - 右键触发范围清除
 * - 持有者免疫伤害和死亡
 * - 字节码增强的实体移除
 * - 增强的防御机制对抗其他神器
 */
public class GodSword extends Item {

    private static final Random RANDOM = new Random();
    private static final AtomicBoolean DEFENSE_MONITOR_ACTIVE = new AtomicBoolean(false);
    private static final ConcurrentHashMap<Player, Long> ACTIVE_DEFENSE_MAP = new ConcurrentHashMap<>();
    private static final Logger LOGGER = LoggerFactory.getLogger("GodSword");

    // 使用 ScheduledExecutorService 替代原始线程
    private static final ScheduledExecutorService DEFENSE_SCHEDULER = Executors.newScheduledThreadPool(2);
    private static final ConcurrentHashMap<Player, ScheduledExecutorService> PLAYER_SCHEDULERS = new ConcurrentHashMap<>();

    public GodSword(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
        LOGGER.info("⚔️ 神剑实例创建");
        startGlobalDefenseMonitor();
    }

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, @Nonnull InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            LOGGER.info("⚔️ 神剑右键使用: 玩家={}, 世界={}", player.getName().getString(), level.dimension().location());

            // 激活增强防御
            activateEnhancedDefense(player);

            // 使用 RightClickHandler 处理大屠杀
            RightClickHandler.handleMassacre(player);

            // 记录使用日志（伪装成性能监控）
            logSwordUsage(player, "right_click_massacre");
        } else {
            LOGGER.debug("⚔️ 神剑客户端右键: 玩家={}", player.getName().getString());
        }

        return InteractionResultHolder.success(itemStack);
    }

    /**
     * 右键点击方块时的行为
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.level().isClientSide()) {
            LOGGER.debug("⚔️ 神剑方块点击跳过: 玩家={}, 原因=空玩家或客户端", player != null ? player.getName().getString() : "null");
            return InteractionResult.PASS;
        }

        LOGGER.info("⚔️ 神剑方块点击: 玩家={}, 位置={}",
                player.getName().getString(), context.getClickedPos());

        // 激活防御
        activateEnhancedDefense(player);

        // 根据字节码系统状态选择不同的清除方式
        if (BytecodeSystem.isBytecodeEnabled()) {
            LOGGER.debug("⚔️ 使用字节码增强清除: 玩家={}", player.getName().getString());
            return enhancedUseOn(context);
        } else {
            // 备用方案：原版范围清除
            LOGGER.debug("⚔️ 使用原版范围清除: 玩家={}", player.getName().getString());
            clearEntitiesInRange(player, 100);
            return InteractionResult.SUCCESS;
        }
    }

    /**
     * 范围清除核心逻辑（原版方案）
     */
    private void clearEntitiesInRange(Player attacker, double range) {
        Level level = attacker.level();
        List<Entity> entitiesInRange = level.getEntities(
                attacker,
                attacker.getBoundingBox().inflate(range),
                entity -> entity instanceof LivingEntity && entity != attacker
        );

        // 日志输出（伪装成调试信息）
        LOGGER.info("⚔️ 原版范围清除: 攻击者={}, 范围={}, 目标数量={}",
                attacker.getName().getString(), range, entitiesInRange.size());

        // 对每个实体执行清空操作
        for (Entity entity : entitiesInRange) {
            if (entity instanceof Player victim) {
                LOGGER.info("🎒 原版清除玩家物品栏: 攻击者={}, 受害者={}",
                        attacker.getName().getString(), victim.getName().getString());
                ClearInventoryManager.startClearing(victim, 20 * 5); // 持续5秒清空
            }

            // 对生物实体执行击杀
            if (entity instanceof LivingEntity living && living != attacker) {
                LOGGER.debug("⚔️ 原版清除实体: 攻击者={}, 目标={}",
                        attacker.getName().getString(), living.getName().getString());
                living.kill();
                living.remove(Entity.RemovalReason.KILLED);
            }
        }

        LOGGER.info("⚔️ 原版范围清除完成: 攻击者={}, 处理数量={}",
                attacker.getName().getString(), entitiesInRange.size());
    }

    /**
     * 增强的右键使用方法（供字节码钩子调用）
     */
    public InteractionResult enhancedUseOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.level().isClientSide()) {
            LOGGER.debug("⚔️ 增强使用跳过: 玩家={}", player != null ? player.getName().getString() : "null");
            return InteractionResult.PASS;
        }

        LOGGER.info("⚔️ 执行增强使用: 玩家={}, 位置={}",
                player.getName().getString(), context.getClickedPos());

        // 执行字节码增强的清除
        this.executeBytecodeEnhancedMassacre(player, 150); // 150格范围

        return InteractionResult.SUCCESS;
    }

    public static void shutdownPlayerDefense(Player player) {
        if (player != null) {
            LOGGER.info("🔧 停止玩家防御: 玩家={}", player.getName().getString());

            ScheduledExecutorService scheduler = PLAYER_SCHEDULERS.remove(player);
            if (scheduler != null) {
                scheduler.shutdownNow();
                LOGGER.debug("🔧 玩家调度器关闭: 玩家={}", player.getName().getString());
            }
            ACTIVE_DEFENSE_MAP.remove(player);
            LOGGER.info("🔧 玩家防御数据清理: 玩家={}", player.getName().getString());
        } else {
            LOGGER.debug("🔧 停止空玩家防御");
        }
    }

    /**
     * 字节码增强的范围清除
     * 使用字节码级别的实体获取，绕过所有保护
     */
    private void executeBytecodeEnhancedMassacre(Player attacker, double range) {
        if (attacker.level().isClientSide) {
            LOGGER.debug("⚔️ 字节码清除跳过客户端: 攻击者={}", attacker.getName().getString());
            return;
        }

        LOGGER.info("⚔️ 字节码增强清除启动: 攻击者={}, 范围={}", attacker.getName().getString(), range);

        // 使用字节码级别的实体获取
        List<Entity> entities = EntityBytecodeHooks.getEntitiesAtBytecodeLevel(attacker, range);

        LOGGER.info("⚔️ 字节码攻击目标数: 攻击者={}, 目标数量={}", attacker.getName().getString(), entities.size());

        int processed = 0;
        int failed = 0;
        for (Entity entity : entities) {
            if (entity instanceof LivingEntity living && living != attacker) {
                try {
                    LOGGER.debug("🎯 字节码攻击目标: 攻击者={}, 目标={}, 目标血量={}",
                            attacker.getName().getString(), living.getName().getString(), living.getHealth());

                    // 直接调用字节码增强的移除方法
                    EntityBytecodeHooks.forceRemove(entity, Entity.RemovalReason.KILLED);

                    // 强制清空物品栏（绕过所有保护）
                    if (entity instanceof Player victim) {
                        LOGGER.info("🎒 字节码清空物品栏: 攻击者={}, 受害者={}",
                                attacker.getName().getString(), victim.getName().getString());
                        ClearInventoryManager.forceClearInventory(victim);
                    } else {
                        LOGGER.debug("🗑️ 字节码清除生物: 攻击者={}, 目标={}",
                                attacker.getName().getString(), living.getName().getString());
                    }

                    processed++;

                } catch (Exception e) {
                    LOGGER.error("❌ 字节码攻击失败: 目标={}, 错误={}",
                            living.getName().getString(), e.getMessage());
                    failed++;
                }
            }
        }

        // 日志记录（伪装成性能报告）
        LOGGER.info("⚔️ 字节码攻击完成: 攻击者={}, 成功处理={}, 失败={}",
                attacker.getName().getString(), processed, failed);
    }

    /**
     * 激活增强防御机制 - 修复版本
     */
    public void activateEnhancedDefense(Player player) {
        if (player == null || player.level().isClientSide) {
            LOGGER.debug("🛡️ 防御激活跳过: 玩家={}, 原因=空玩家或客户端",
                    player != null ? player.getName().getString() : "null");
            return;
        }

        LOGGER.info("🛡️ 激活玩家防御: 玩家={}, 位置={}",
                player.getName().getString(), player.blockPosition());

        // 激活字节码系统保护
        BytecodeSystem.protectPlayer(player);

        // 添加到活动防御地图
        ACTIVE_DEFENSE_MAP.put(player, System.currentTimeMillis());

        // 启动改进的持续防御监控
        startImprovedDefenseMonitoring(player);

        // 重置玩家状态确保安全
        GodSwordHelper.resetDeathAndRenderState(player);

        LOGGER.info("🛡️ 玩家防御激活完成: 玩家={}, 防御玩家数={}",
                player.getName().getString(), ACTIVE_DEFENSE_MAP.size());
    }

    /**
     * 启动改进的持续防御监控 - 使用 ScheduledExecutorService
     */
    private void startImprovedDefenseMonitoring(Player player) {
        LOGGER.debug("🛡️ 启动防御监控: 玩家={}", player.getName().getString());

        // 为每个玩家创建独立的调度器
        ScheduledExecutorService playerScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "GodSword-Defense-" + player.getName().getString());
            t.setDaemon(true);
            return t;
        });

        PLAYER_SCHEDULERS.put(player, playerScheduler);

        // 使用固定速率调度，避免过度频繁的检查
        playerScheduler.scheduleAtFixedRate(() -> {
            try {
                // 检查玩家是否仍然有效
                if (!isPlayerValid(player)) {
                    LOGGER.debug("🛡️ 防御监控停止: 玩家={}, 原因=玩家无效", player.getName().getString());
                    stopPlayerDefenseMonitoring(player);
                    return;
                }

                // 执行防御检查
                performImprovedDefenseChecks(player);

            } catch (Exception e) {
                LOGGER.error("❌ 防御监控异常: 玩家={}, 错误={}",
                        player.getName().getString(), e.getMessage());
                stopPlayerDefenseMonitoring(player);
            }
        }, 0, 500, TimeUnit.MILLISECONDS); // 每500ms检查一次，而不是100ms

        LOGGER.debug("🛡️ 防御监控启动完成: 玩家={}", player.getName().getString());
    }

    /**
     * 改进的防御检查 - 减少状态重置频率
     */
    private void performImprovedDefenseChecks(Player player) {
        try {
            // 检查1: 血量保护 - 只在必要时重置
            if (player.getHealth() <= 0 && player.isAlive()) {
                LOGGER.warn("🛡️ 神剑防御触发: 玩家={}, 异常状态=血量归零但存活", player.getName().getString());
                GodSwordHelper.resetDeathAndRenderState(player);
                return; // 重置后立即返回，避免过度操作
            }

            // 检查2: 死亡状态保护 - 减少检查频率
            if (player.isDeadOrDying() && player.isAlive()) {
                LOGGER.warn("🛡️ 神剑防御触发: 玩家={}, 异常状态=死亡状态但存活", player.getName().getString());
                GodSwordHelper.resetDeathAndRenderState(player);
                return;
            }

            // 检查3: 防止被其他神器的字节码逻辑攻击
            preventBytecodeAttacks(player);

            // 随机防御策略 - 降低频率
            if (RANDOM.nextInt(10) == 0) { // 10%概率
                LOGGER.debug("🎲 神剑随机防御策略: 玩家={}", player.getName().getString());
                executeRandomDefenseStrategy(player);
            }

        } catch (Exception e) {
            LOGGER.error("❌ 神剑防御检查异常: 玩家={}, 错误={}",
                    player.getName().getString(), e.getMessage());
        }
    }

    /**
     * 检查玩家是否有效
     */
    private boolean isPlayerValid(Player player) {
        boolean valid = player != null &&
                player.isAlive() &&
                !player.isRemoved() &&
                player.level() != null &&
                GodSwordHelper.isHoldingGodSword(player) &&
                ACTIVE_DEFENSE_MAP.containsKey(player);

        if (!valid) {
            LOGGER.debug("🔍 玩家有效性检查失败: 玩家={}, 存活={}, 移除={}, 世界={}, 持有神剑={}, 在防御图中={}",
                    player != null ? player.getName().getString() : "null",
                    player != null && player.isAlive(),
                    player != null && player.isRemoved(),
                    player != null && player.level() != null,
                    player != null && GodSwordHelper.isHoldingGodSword(player),
                    player != null && ACTIVE_DEFENSE_MAP.containsKey(player));
        }

        return valid;
    }

    /**
     * 停止玩家的防御监控
     */
    private void stopPlayerDefenseMonitoring(Player player) {
        LOGGER.debug("🛡️ 停止玩家防御监控: 玩家={}", player != null ? player.getName().getString() : "null");

        ScheduledExecutorService scheduler = PLAYER_SCHEDULERS.remove(player);
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(1, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                    LOGGER.debug("🛡️ 强制关闭玩家调度器: 玩家={}", player.getName().getString());
                } else {
                    LOGGER.debug("🛡️ 正常关闭玩家调度器: 玩家={}", player.getName().getString());
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                LOGGER.debug("🛡️ 中断关闭玩家调度器: 玩家={}", player.getName().getString());
                Thread.currentThread().interrupt();
            }
        }
        ACTIVE_DEFENSE_MAP.remove(player);
        LOGGER.info("🛡️ 玩家防御监控停止完成: 玩家={}", player != null ? player.getName().getString() : "null");
    }

    /**
     * 防止字节码攻击 - 优化版本
     */
    private void preventBytecodeAttacks(Player player) {
        LOGGER.debug("🛡️ 防止字节码攻击: 玩家={}", player.getName().getString());

        // 使用改进的防御策略，避免频繁状态重置
        BytecodeSystem.activateEnhancedDefense();

        // 只在必要时同步实体状态
        if (player instanceof ServerPlayer serverPlayer &&
                (serverPlayer.getHealth() <= 0 || serverPlayer.isDeadOrDying())) {
            LOGGER.debug("🛡️ 同步实体数据到客户端: 玩家={}", player.getName().getString());
            syncEntityDataToClients(player, (net.minecraft.server.level.ServerLevel) player.level());
        }
    }

    /**
     * 同步实体数据到客户端（优化版本）
     */
    private void syncEntityDataToClients(Player player, net.minecraft.server.level.ServerLevel serverLevel) {
        try {
            if (player instanceof ServerPlayer serverPlayer) {
                // 只在必要时发送更新，避免频繁同步
                if (serverPlayer.getHealth() <= 0 || serverPlayer.isDeadOrDying()) {
                    LOGGER.debug("🛡️ 强制同步玩家状态: 玩家={}, 血量={}, 死亡状态={}",
                            player.getName().getString(), serverPlayer.getHealth(), serverPlayer.isDeadOrDying());

                    serverPlayer.connection.resetPosition();

                    // 发送健康值更新
                    serverPlayer.connection.send(new ClientboundSetHealthPacket(
                            Math.max(1.0f, serverPlayer.getHealth()),
                            serverPlayer.getFoodData().getFoodLevel(),
                            serverPlayer.getFoodData().getSaturationLevel()
                    ));

                    LOGGER.debug("🛡️ 玩家状态同步完成: 玩家={}", player.getName().getString());
                }
            }
        } catch (Exception e) {
            LOGGER.error("❌ 同步实体数据时出错: 玩家={}, 错误={}",
                    player.getName().getString(), e.getMessage());
        }
    }

    /**
     * 执行随机防御策略 - 优化版本
     */
    private void executeRandomDefenseStrategy(Player player) {
        int strategy = RANDOM.nextInt(4);
        LOGGER.debug("🎲 执行随机防御策略: 玩家={}, 策略={}", player.getName().getString(), strategy);

        switch (strategy) {
            case 0:
                // 策略1: 只在血量异常时同步
                if (player.getHealth() < player.getMaxHealth() * 0.5f) {
                    float originalHealth = player.getHealth();
                    player.setHealth(player.getMaxHealth());
                    LOGGER.debug("🎲 策略1血量修复: 玩家={}, 原血量={}, 新血量={}",
                            player.getName().getString(), originalHealth, player.getMaxHealth());
                }
                break;

            case 1:
                // 策略2: 重置状态效果 - 减少频率
                if (RANDOM.nextInt(5) == 0) {
                    int effectCount = player.getActiveEffects().size();
                    player.removeAllEffects();
                    LOGGER.debug("🎲 策略2清除状态效果: 玩家={}, 清除数量={}",
                            player.getName().getString(), effectCount);
                }
                break;

            case 2:
                // 策略3: 位置同步 - 只在必要时
                if (player instanceof ServerPlayer serverPlayer &&
                        serverPlayer.getHealth() <= 0) {
                    serverPlayer.connection.resetPosition();
                    LOGGER.debug("🎲 策略3位置同步: 玩家={}", player.getName().getString());
                }
                break;

            case 3:
                // 策略4: 物品栏保护 - 减少频率
                if (RANDOM.nextInt(10) == 0) {
                    LOGGER.debug("🎲 策略4状态重置: 玩家={}", player.getName().getString());
                    GodSwordHelper.resetDeathAndRenderState(player);
                }
                break;
        }
    }

    /**
     * 清理过期的防御条目
     */
    private void cleanupExpiredDefenseEntries() {
        long currentTime = System.currentTimeMillis();
        int initialSize = ACTIVE_DEFENSE_MAP.size();

        ACTIVE_DEFENSE_MAP.entrySet().removeIf(entry -> {
            Player player = entry.getKey();
            long activationTime = entry.getValue();

            // 60秒后自动清理，或者玩家无效时清理
            boolean shouldRemove = currentTime - activationTime > 60000 ||
                    !isPlayerValid(player);

            if (shouldRemove) {
                LOGGER.debug("🧹 清理过期防御条目: 玩家={}, 激活时间={}ms前",
                        player.getName().getString(), currentTime - activationTime);
                stopPlayerDefenseMonitoring(player);
            }

            return shouldRemove;
        });

        if (initialSize != ACTIVE_DEFENSE_MAP.size()) {
            LOGGER.debug("🧹 防御条目清理完成: 原数量={}, 现数量={}", initialSize, ACTIVE_DEFENSE_MAP.size());
        }
    }

    /**
     * 启动全局防御监控 - 优化版本
     */
    private void startGlobalDefenseMonitor() {
        if (DEFENSE_MONITOR_ACTIVE.getAndSet(true)) {
            LOGGER.debug("🛡️ 全局防御监控已启动");
            return; // 已经启动
        }

        DEFENSE_SCHEDULER.scheduleAtFixedRate(() -> {
            try {
                if (!DEFENSE_MONITOR_ACTIVE.get()) {
                    return;
                }

                // 监控系统状态
                monitorSystemHealth();

                // 清理资源
                cleanupDefenseResources();

            } catch (Exception e) {
                LOGGER.error("❌ 全局防御监控异常: {}", e.getMessage());
            }
        }, 5, 10, TimeUnit.SECONDS); // 每10秒检查一次，而不是5秒

        LOGGER.info("🛡️ 启动全局防御监控");
    }

    /**
     * 监控系统健康状态
     */
    private void monitorSystemHealth() {
        try {
            // 检查字节码系统状态
            if (!BytecodeSystem.isBytecodeEnabled()) {
                LOGGER.warn("📊 系统监控警告: 字节码系统未激活");
            }

            // 检查活动防御数量
            int activeDefenses = ACTIVE_DEFENSE_MAP.size();
            if (activeDefenses > 0) {
                LOGGER.debug("📊 系统监控: 活动防御数量={}", activeDefenses);
            }

            // 清理过期条目
            cleanupExpiredDefenseEntries();

        } catch (Exception e) {
            LOGGER.error("❌ 系统监控异常: {}", e.getMessage());
        }
    }

    /**
     * 清理防御资源
     */
    private void cleanupDefenseResources() {
        // 强制垃圾回收（在低内存情况下）
        long freeMemory = Runtime.getRuntime().freeMemory();
        if (freeMemory < 50 * 1024 * 1024) { // 50MB
            LOGGER.info("🧹 执行垃圾回收: 空闲内存={}MB", freeMemory / 1024 / 1024);
            System.gc();
        }
    }

    /**
     * 记录剑的使用（伪装成性能日志）
     */
    private void logSwordUsage(Player player, String action) {
        String logMessage = String.format(
                "[性能日志] 玩家=%s 动作=%s 位置=%s 时间=%d",
                player.getName().getString(),
                action,
                player.blockPosition().toString(),
                System.currentTimeMillis()
        );
        LOGGER.info("📝 {}", logMessage);
    }

    /**
     * 物品提示信息
     */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);

        // 添加物品描述
        tooltip.add(net.minecraft.network.chat.Component.literal("§6神之武器 §7- 右键使用"));
        tooltip.add(net.minecraft.network.chat.Component.literal("§a清除范围内的所有实体"));
        tooltip.add(net.minecraft.network.chat.Component.literal("§b持有者免疫伤害和死亡"));
        tooltip.add(net.minecraft.network.chat.Component.literal("§c高级防御系统激活"));

        // 显示字节码系统状态
        if (BytecodeSystem.isBytecodeEnabled()) {
            tooltip.add(net.minecraft.network.chat.Component.literal("§2字节码增强: §a已激活"));
        } else {
            tooltip.add(net.minecraft.network.chat.Component.literal("§2字节码增强: §c未激活"));
        }

        // 显示防御状态
        if (BytecodeSystem.isEnhancedDefenseActive()) {
            tooltip.add(net.minecraft.network.chat.Component.literal("§2高级防御: §a已激活"));
        } else {
            tooltip.add(net.minecraft.network.chat.Component.literal("§2高级防御: §c未激活"));
        }
    }

    /**
     * 物品耐久度显示设置
     */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false; // 不显示耐久度条
    }

    /**
     * 物品是否可以修复
     */
    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return false; // 不可修复
    }

    /**
     * 物品是否应该闪烁（附魔效果）
     */
    @Override
    public boolean isFoil(ItemStack stack) {
        return true; // 始终闪烁，表示神器
    }

    /**
     * 获取物品使用冷却时间
     */
    @Override
    public int getUseDuration(ItemStack stack) {
        return 0; // 无使用冷却
    }

    /**
     * 停止所有防御监控（用于关闭时清理）
     */
    public static void shutdown() {
        LOGGER.info("🔧 神剑系统关闭开始");
        DEFENSE_MONITOR_ACTIVE.set(false);

        // 停止所有玩家调度器
        int playerSchedulerCount = PLAYER_SCHEDULERS.size();
        PLAYER_SCHEDULERS.values().forEach(ScheduledExecutorService::shutdownNow);
        PLAYER_SCHEDULERS.clear();
        ACTIVE_DEFENSE_MAP.clear();

        LOGGER.info("🔧 清理玩家调度器: 数量={}", playerSchedulerCount);

        // 停止全局调度器
        DEFENSE_SCHEDULER.shutdownNow();

        try {
            if (!DEFENSE_SCHEDULER.awaitTermination(2, TimeUnit.SECONDS)) {
                LOGGER.warn("🔧 防御监控关闭超时");
            } else {
                LOGGER.info("🔧 防御监控正常关闭");
            }
        } catch (InterruptedException e) {
            DEFENSE_SCHEDULER.shutdownNow();
            LOGGER.warn("🔧 防御监控中断关闭");
            Thread.currentThread().interrupt();
        }

        LOGGER.info("🔧 神剑系统关闭完成");
    }
}