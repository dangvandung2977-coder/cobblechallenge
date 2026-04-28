package com.yourname.cobbleshopplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class ServerScheduler {
    private static final Queue<Task> TASKS = new ConcurrentLinkedQueue<>();

    private ServerScheduler() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ServerScheduler::tick);
    }

    public static void schedule(MinecraftServer server, int delayTicks, Runnable runnable) {
        TASKS.add(new Task(server, Math.max(0, delayTicks), runnable));
    }

    private static void tick(MinecraftServer server) {
        for (Task task : TASKS) {
            if (task.server != server) {
                continue;
            }
            task.ticks--;
            if (task.ticks <= 0) {
                TASKS.remove(task);
                try {
                    task.runnable.run();
                } catch (RuntimeException exception) {
                    exception.printStackTrace();
                }
            }
        }
    }

    private static final class Task {
        private final MinecraftServer server;
        private int ticks;
        private final Runnable runnable;

        private Task(MinecraftServer server, int ticks, Runnable runnable) {
            this.server = server;
            this.ticks = ticks;
            this.runnable = runnable;
        }
    }
}
