package com.yourname.cobbleshopplus.core;

import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

import java.lang.reflect.Method;

public final class PermissionUtil {
    private static Method fabricPermissionCheck;

    static {
        try {
            Class<?> permissions = Class.forName("me.lucko.fabric.api.permissions.v0.Permissions");
            fabricPermissionCheck = permissions.getMethod("check", ServerCommandSource.class, String.class, int.class);
        } catch (ReflectiveOperationException ignored) {
            fabricPermissionCheck = null;
        }
    }

    private PermissionUtil() {
    }

    public static boolean player(ServerCommandSource source, String permission) {
        return check(source, permission, 0, true);
    }

    public static boolean admin(ServerCommandSource source, String permission) {
        return check(source, permission, 2, false);
    }

    public static boolean check(ServerCommandSource source, String permission, int fallbackLevel, boolean allowPlayersWithoutPerms) {
        if (fabricPermissionCheck != null) {
            try {
                Object result = fabricPermissionCheck.invoke(null, source, permission, fallbackLevel);
                if (result instanceof Boolean value) {
                    return value;
                }
            } catch (ReflectiveOperationException ignored) {
                fabricPermissionCheck = null;
            }
        }
        if (source.hasPermissionLevel(fallbackLevel)) {
            return true;
        }
        return allowPlayersWithoutPerms && source.getEntity() instanceof ServerPlayerEntity;
    }
}
