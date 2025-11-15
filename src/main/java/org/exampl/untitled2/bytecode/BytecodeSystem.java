package org.exampl.untitled2.bytecode;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class BytecodeSystem {
    private static final Logger LOGGER = LogManager.getLogger();
    private static boolean bytecodeEnabled = false;
    private static final AtomicBoolean DEFENSE_INITIALIZED = new AtomicBoolean(false);
    private static final Map<Player, Long> PROTECTED_PLAYERS = new ConcurrentHashMap<>();

    // 增强防御系统组件
    private static final Random RANDOM = new Random();
    private static final AtomicBoolean ENHANCED_DEFENSE_ACTIVE = new AtomicBoolean(true);

    public static void initialize() {
        try {
            // 检查字节码转换器是否成功加载
            bytecodeEnabled = checkBytecodeTransformerActive();

            // 初始化增强防御系统
            initializeEnhancedDefense();

            if (bytecodeEnabled) {
                LOGGER.info("字节码增强系统已激活 - 包含高级防御机制");
            } else {
                LOGGER.warn("字节码增强系统未激活，使用备用方案");
            }
        } catch (Exception e) {
            LOGGER.error("字节码系统初始化失败", e);
            bytecodeEnabled = false;
        }
    }

    public static void onPlayerLogout(Player player) {
        // 立即停止所有相关线程和防御机制
        PROTECTED_PLAYERS.remove(player);

        // 中断防御监控线程
        if (player instanceof ServerPlayer) {
            // 查找并中断该玩家的防御线程
            Thread.getAllStackTraces().keySet().stream()
                    .filter(t -> t.getName().contains("GodSword-Defense-" + player.getName().getString()))
                    .forEach(Thread::interrupt);
        }

        LOGGER.debug("玩家登出清理: {}", player.getName().getString());
    }

    public static void setupBytecodeEnhancements() {
        if (bytecodeEnabled) {
            LOGGER.info("设置字节码增强功能 - 包含控制流平坦化和指令变形");

            // 应用代码伪装
            applyCodeCamouflage();

            // 预加载防御钩子
            preloadDefenseHooks();
        }
    }

    public static void tick() {
        if (bytecodeEnabled) {
            // 字节码系统的定期任务
            performDefenseMaintenance();
            cleanupProtectedPlayers();
        }
    }

    private static boolean checkBytecodeTransformerActive() {
        try {
            // 通过尝试访问一个我们知道会被转换的类来检查
            Class<?> transformerClass = Class.forName("org.exampl.untitled2.bytecode.BytecodeTransformerPlugin");
            return transformerClass != null;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static boolean isBytecodeEnabled() {
        return bytecodeEnabled;
    }

    // ========== 增强防御系统 ==========

    private static void initializeEnhancedDefense() {
        if (DEFENSE_INITIALIZED.getAndSet(true)) {
            return; // 已经初始化
        }

        try {
            // 启动动态回调系统
            registerCriticalCallbacks();

            // 配置防御参数
            ENHANCED_DEFENSE_ACTIVE.set(true);

            // 预加载防御类
            preloadDefenseClasses();

            LOGGER.info("增强防御系统已初始化");
        } catch (Exception e) {
            LOGGER.error("增强防御系统初始化失败", e);
        }
    }

    private static void registerCriticalCallbacks() {
        try {
            // 使用正确的访问方式
            Class<?> callbackInjectorClass = Class.forName("org.exampl.untitled2.bytecode.DynamicCallbackInjector");
            Method registerMethod = callbackInjectorClass.getDeclaredMethod("registerCriticalCallbacks");
            registerMethod.setAccessible(true); // 确保可以访问
            registerMethod.invoke(null);

            LOGGER.debug("关键回调点注册完成");
        } catch (Exception e) {
            LOGGER.warn("关键回调点注册失败: {}", e.getMessage());
        }
    }

    private static void applyCodeCamouflage() {
        // 将我们的防御代码伪装成其他功能
        try {
            // 伪装成渲染优化模块
            Class<?> renderOptClass = Class.forName("net.minecraft.client.renderer.entity.EntityRenderDispatcher");
            LOGGER.debug("代码伪装: 渲染优化模块引用成功");

            // 伪装成性能监控
            Class<?> perfMonitorClass = Class.forName("net.minecraft.util.profiling.ProfilerFiller");
            LOGGER.debug("代码伪装: 性能监控模块引用成功");

        } catch (Exception e) {
            // 伪装失败不影响主要功能
            LOGGER.debug("代码伪装模块未找到，继续执行");
        }
    }

    private static void preloadDefenseHooks() {
        // 预加载所有防御钩子，确保它们在需要时可用
        try {
            // 强制引用所有字节码钩子
            forceReferenceBytecodeHooks();

            // 预加载防御类
            Class<?> defenseClass = Class.forName("org.exampl.untitled2.bytecode.EnhancedDefenseBytecodeHooks");
            Class<?> callbackClass = Class.forName("org.exampl.untitled2.bytecode.DynamicCallbackInjector");

            LOGGER.debug("防御钩子预加载完成");
        } catch (Exception e) {
            LOGGER.warn("防御钩子预加载失败: {}", e.getMessage());
        }
    }

    private static void preloadDefenseClasses() {
        // 预加载所有防御相关类，避免运行时加载延迟
        String[] defenseClasses = {
                "org.exampl.untitled2.bytecode.EnhancedDefenseBytecodeHooks",
                "org.exampl.untitled2.bytecode.DynamicCallbackInjector",
                "org.exampl.untitled2.bytecode.ControlFlowObfuscator",
                "org.exampl.untitled2.bytecode.InstructionTransformer"
        };

        for (String className : defenseClasses) {
            try {
                Class.forName(className);
                LOGGER.debug("预加载防御类: {}", className);
            } catch (ClassNotFoundException e) {
                LOGGER.debug("防御类未找到: {}", className);
            }
        }
    }

    private static void performDefenseMaintenance() {
        // 定期维护防御系统
        long currentTime = System.currentTimeMillis();

        // 每30秒随机切换一些防御参数，增加不可预测性
        if (currentTime % 30000 < 50) {
            randomizeDefenseParameters();
        }

        // 检查防御系统状态
        if (!ENHANCED_DEFENSE_ACTIVE.get()) {
            LOGGER.warn("增强防御系统未激活，尝试重新激活");
            ENHANCED_DEFENSE_ACTIVE.set(true);
        }
    }

    private static void randomizeDefenseParameters() {
        // 随机化防御参数，增加对抗分析的难度
        boolean newState = RANDOM.nextBoolean();
        ENHANCED_DEFENSE_ACTIVE.set(newState);

        // 短暂休眠随机时间，打乱时序分析
        try {
            Thread.sleep(RANDOM.nextInt(10));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        LOGGER.debug("防御参数随机化: {}", newState);
    }

    private static void cleanupProtectedPlayers() {
        // 清理过期的受保护玩家
        long currentTime = System.currentTimeMillis();
        Iterator<Map.Entry<Player, Long>> iterator = PROTECTED_PLAYERS.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<Player, Long> entry = iterator.next();
            Player player = entry.getKey();
            long protectionTime = entry.getValue();

            // 保护过期（10秒）或玩家无效时移除
            if (currentTime - protectionTime > 10000 || !player.isAlive() || player.isRemoved()) {
                iterator.remove();
                LOGGER.debug("移除过期的玩家保护: {}", player.getName().getString());
            }
        }
    }

    // ========== 公共API ==========

    /**
     * 保护玩家免受字节码攻击
     */
    public static void protectPlayer(Player player) {
        if (player != null && player.isAlive()) {
            PROTECTED_PLAYERS.put(player, System.currentTimeMillis());
            LOGGER.debug("激活玩家保护: {}", player.getName().getString());
        }
    }

    /**
     * 检查玩家是否受保护
     */
    public static boolean isPlayerProtected(Player player) {
        return PROTECTED_PLAYERS.containsKey(player);
    }

    /**
     * 激活增强防御
     */
    public static void activateEnhancedDefense() {
        ENHANCED_DEFENSE_ACTIVE.set(true);
        LOGGER.info("增强防御已激活");
    }

    /**
     * 停用增强防御（用于调试）
     */
    public static void deactivateEnhancedDefense() {
        ENHANCED_DEFENSE_ACTIVE.set(false);
        LOGGER.info("增强防御已停用");
    }

    /**
     * 检查增强防御状态
     */
    public static boolean isEnhancedDefenseActive() {
        return ENHANCED_DEFENSE_ACTIVE.get();
    }

    /**
     * 执行紧急防御措施
     */
    public static void executeEmergencyDefense(Player player) {
        if (player == null) return;

        try {
            // 立即保护玩家
            protectPlayer(player);

            // 重置玩家状态
            org.exampl.untitled2.util.GodSwordHelper.resetDeathAndRenderState(player);

            // 强制同步到客户端
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.connection.resetPosition();
            }

            LOGGER.warn("执行紧急防御措施: {}", player.getName().getString());
        } catch (Exception e) {
            LOGGER.error("紧急防御执行失败", e);
        }
    }

    // ========== 兼容性方法 ==========

    private static void forceReferenceBytecodeHooks() {
        try {
            UltimateDefenseBytecodeHooks.initialize();
            // 防御钩子 - 使用安全的调用方式
            boolean defenseResult = DefenseBytecodeHooks.onEntityHurt(null, null, 0f);
            try {
                UltimateDefenseBytecodeHooks.onEntityHurt(null, null, 0f);
                UltimateDefenseBytecodeHooks.onEntityDie(null, null);
                UltimateDefenseBytecodeHooks.onEntityRemove(null, null);
            } catch (Exception e) {
                // 忽略
            }

            // 实体钩子 - 避免空指针
            try {
                EntityBytecodeHooks.forceDiscard(null);
            } catch (Exception e) {
                // 忽略
            }

            try {
                EntityBytecodeHooks.forceRemove(null, null);
            } catch (Exception e) {
                // 忽略
            }

            try {
                // 使用安全的实体获取
                List<Entity> entities = EntityBytecodeHooks.getEntitiesAtBytecodeLevel(null, 0);
            } catch (Exception e) {
                // 忽略
            }

            // 物品栏钩子
            try {
                Inventory inventory = InventoryBytecodeHooks.onGetInventory(null);
            } catch (Exception e) {
                // 忽略
            }

            // 物品钩子
            try {
                InteractionResult itemResult = ItemBytecodeHooks.onItemUse(null, null);
            } catch (Exception e) {
                // 忽略
            }

            // 击杀钩子
            try {
                boolean dieResult = KillBytecodeHooks.beforeDie(null);
            } catch (Exception e) {
                // 忽略
            }

            try {
                boolean killResult = KillBytecodeHooks.beforeKill(null);
            } catch (Exception e) {
                // 忽略
            }

        } catch (Exception e) {
            LOGGER.debug("字节码钩子引用过程中出现异常: {}", e.getMessage());
        }
    }

    /**
     * 获取系统状态报告（用于调试）
     */
    public static String getSystemStatus() {
        return String.format(
                "BytecodeSystem Status:\n" +
                        "  Bytecode Enabled: %s\n" +
                        "  Enhanced Defense: %s\n" +
                        "  Protected Players: %d\n" +
                        "  Defense Initialized: %s",
                bytecodeEnabled,
                ENHANCED_DEFENSE_ACTIVE.get(),
                PROTECTED_PLAYERS.size(),
                DEFENSE_INITIALIZED.get()
        );
    }
}