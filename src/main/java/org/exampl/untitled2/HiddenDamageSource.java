package org.exampl.untitled2;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public class HiddenDamageSource {
    public static DamageSource createHiddenSource(ServerLevel level) {
        DamageSource source = level.damageSources().generic();

        try {
            // 获取火焰伤害类型
            DamageSource inFireSource = level.damageSources().inFire();
            Holder<DamageType> targetType = inFireSource.typeHolder();

            // 修改 source 的 type 字段
            Field typeField = DamageSource.class.getDeclaredField("type");
            typeField.setAccessible(true);

            // 移除 final 修饰符
            Field modifiersField = Field.class.getDeclaredField("modifiers");
            modifiersField.setAccessible(true);
            modifiersField.setInt(typeField, typeField.getModifiers() & ~Modifier.FINAL);

            typeField.set(source, targetType);

            // 尝试不同的可能字段名
            DamageType damageType = targetType.value();
            String[] possibleFieldNames = {
                    "bypassesArmor",    // 常见命名
                    "bypasses_armor",   // 可能的下划线命名
                    "bypassArmor",      // 可能的简写
                    "ignoresArmor",     // 可能的替代名称
                    "scaling"           // 可能是通过其他机制控制
            };

            boolean fieldFound = false;
            for (String fieldName : possibleFieldNames) {
                try {
                    Field bypassField = DamageType.class.getDeclaredField(fieldName);
                    bypassField.setAccessible(true);

                    // 移除 final 修饰符
                    modifiersField.setInt(bypassField, bypassField.getModifiers() & ~Modifier.FINAL);

                    bypassField.set(damageType, true);
                    fieldFound = true;
                    System.out.println("成功设置字段: " + fieldName);
                    break;
                } catch (NoSuchFieldException e) {
                    // 继续尝试下一个字段名
                }
            }

            if (!fieldFound) {
                System.out.println("未找到 bypassesArmor 字段，尝试列出所有字段:");
                Field[] fields = DamageType.class.getDeclaredFields();
                for (Field field : fields) {
                    System.out.println("字段: " + field.getName() + " 类型: " + field.getType().getSimpleName());
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return source;
    }
}