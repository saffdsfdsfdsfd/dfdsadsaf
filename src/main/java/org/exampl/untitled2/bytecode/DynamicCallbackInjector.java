// DynamicCallbackInjector.java
package org.exampl.untitled2.bytecode;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import org.objectweb.asm.Type;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DynamicCallbackInjector {

    private static final Map<Class<?>, Set<CallbackInfo>> CALLBACK_REGISTRY = new ConcurrentHashMap<>();
    private static final Map<Entity, Long> PROTECTED_ENTITIES = new ConcurrentHashMap<>();

    static {
        // 预注册关键回调点
        registerCriticalCallbacks();
    }

    // 回调信息类
    private static class CallbackInfo {
        final String methodName;
        final String methodDesc;
        final CallbackHandler handler;
        final int priority;

        CallbackInfo(String methodName, String methodDesc, CallbackHandler handler, int priority) {
            this.methodName = methodName;
            this.methodDesc = methodDesc;
            this.handler = handler;
            this.priority = priority;
        }
    }

    // 回调处理器接口
    public interface CallbackHandler {
        boolean handle(Object instance, Object[] args);
    }

    // 注册回调
    public static void registerCallback(Class<?> targetClass, String methodName,
                                        String methodDesc, CallbackHandler handler, int priority) {
        CALLBACK_REGISTRY.computeIfAbsent(targetClass, k -> new TreeSet<>(
                Comparator.comparingInt(c -> c.priority)
        )).add(new CallbackInfo(methodName, methodDesc, handler, priority));
    }

    // 预注册关键回调 - 修改为public
    public static void registerCriticalCallbacks() {
        // 实体伤害回调
        registerCallback(Entity.class, "hurt",
                "(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
                (instance, args) -> {
                    Entity entity = (Entity) instance;
                    DamageSource source = (DamageSource) args[0];
                    Float amount = (Float) args[1];

                    return EnhancedDefenseBytecodeHooks.onEntityHurt(entity, source, amount);
                }, 1000
        );

        // 实体移除回调
        registerCallback(Entity.class, "remove",
                "(Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
                (instance, args) -> {
                    Entity entity = (Entity) instance;
                    if (PROTECTED_ENTITIES.containsKey(entity)) {
                        // 阻止受保护实体的移除
                        return true;
                    }
                    return false;
                }, 1000
        );

        // 更多关键回调...
    }

    // 保护实体
    public static void protectEntity(Entity entity) {
        PROTECTED_ENTITIES.put(entity, System.currentTimeMillis());

        // 设置保护过期时间（10秒）
        new Timer().schedule(new TimerTask() {
            @Override
            public void run() {
                PROTECTED_ENTITIES.remove(entity);
            }
        }, 10000);
    }

    // 检查实体是否受保护
    public static boolean isEntityProtected(Entity entity) {
        return PROTECTED_ENTITIES.containsKey(entity);
    }

    // 执行回调（在字节码转换中调用）
    public static boolean executeCallbacks(Class<?> targetClass, String methodName,
                                           String methodDesc, Object instance, Object[] args) {
        Set<CallbackInfo> callbacks = CALLBACK_REGISTRY.get(targetClass);
        if (callbacks != null) {
            for (CallbackInfo callback : callbacks) {
                if (callback.methodName.equals(methodName) &&
                        callback.methodDesc.equals(methodDesc)) {
                    if (callback.handler.handle(instance, args)) {
                        return true; // 回调处理了，阻止原方法执行
                    }
                }
            }
        }
        return false;
    }

    // 动态方法拦截
    public static Object interceptMethodCall(Object instance, Method method, Object[] args) {
        Class<?> targetClass = instance.getClass();
        String methodName = method.getName();
        String methodDesc = Type.getMethodDescriptor(method);

        // 执行注册的回调
        if (executeCallbacks(targetClass, methodName, methodDesc, instance, args)) {
            // 根据返回类型返回默认值
            Class<?> returnType = method.getReturnType();
            if (returnType == boolean.class) return false;
            if (returnType == void.class) return null;
            if (returnType == int.class) return 0;
            if (returnType == float.class) return 0.0f;
            return null;
        }

        // 没有回调处理，继续原逻辑
        return null; // 特殊值，表示继续执行原方法
    }
}