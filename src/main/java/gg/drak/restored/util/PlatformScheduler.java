package gg.drak.restored.util;

import gg.drak.restored.Restored;
import host.plas.bou.libs.usched.UniversalScheduler;
import host.plas.bou.libs.usched.scheduling.schedulers.TaskScheduler;
import host.plas.bou.libs.usched.scheduling.tasks.MyScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Scheduling that works on Bukkit, Paper and Folia.
 *
 * <p>Folia rejects every call to the legacy {@link org.bukkit.scheduler.BukkitScheduler}, so all
 * of the plugin's tasks go through BukkitOfUtils' {@link UniversalScheduler}, which picks the
 * global-region, region, entity or async scheduler as appropriate. On Paper and Spigot the
 * global and region variants all resolve to the main thread.
 *
 * <p>Pick the variant by what the task touches: a player or entity → {@link #runForEntity}, a
 * block → {@link #runAtLocation}, nothing in the world → {@link #runGlobal}, I/O →
 * {@link #runAsync}.
 */
public final class PlatformScheduler {

    private static final boolean FOLIA = UniversalScheduler.isFolia;

    private static TaskScheduler scheduler;
    private static Plugin schedulerOwner;

    private PlatformScheduler() {
    }

    public static boolean isFolia() {
        return FOLIA;
    }

    /** The scheduler bound to the current plugin instance, rebuilt after a reload. */
    public static synchronized TaskScheduler scheduler() {
        Restored plugin = Restored.getInstance();
        if (scheduler == null || schedulerOwner != plugin) {
            scheduler = UniversalScheduler.getScheduler(plugin);
            schedulerOwner = plugin;
        }
        return scheduler;
    }

    /** Runs {@code task} on the next tick of the global region (the main thread off Folia). */
    public static MyScheduledTask runGlobal(Runnable task) {
        return scheduler().runTask(task);
    }

    public static MyScheduledTask runGlobalTimer(Runnable task, long delay, long period) {
        return scheduler().runTaskTimer(task, delay, period);
    }

    public static MyScheduledTask runAsync(Runnable task) {
        return scheduler().runTaskAsynchronously(task);
    }

    public static MyScheduledTask runAsyncTimer(Runnable task, long delay, long period) {
        return scheduler().runTaskTimerAsynchronously(task, delay, period);
    }

    /**
     * Runs {@code task} on the next tick of the thread that owns {@code entity}. If the entity
     * is removed first (a player logging out), {@code task} still runs once as the retired
     * callback, so cleanup guarded by {@code isOnline()} checks is never skipped.
     */
    public static void runForEntity(Entity entity, Runnable task) {
        if (entity == null) {
            return;
        }
        scheduler().runTask(entity, task, task);
    }

    /** Repeats {@code task} on the thread that owns {@code entity}; it stops when the entity is removed. */
    public static MyScheduledTask runForEntityTimer(Entity entity, Runnable task, long delay, long period) {
        return scheduler().runTaskTimer(entity, task, delay, period);
    }

    /**
     * Repeats {@code task} on the thread that owns {@code entity}. When the entity is removed the
     * timer stops and {@code retired} runs once instead.
     */
    public static MyScheduledTask runForEntityTimer(Entity entity, Runnable task, Runnable retired,
                                                    long delay, long period) {
        return scheduler().runTaskTimer(entity, task, retired, delay, period);
    }

    /**
     * Runs {@code action} for every online player on the thread that owns that player: inline on
     * Paper (callers are already on the main thread), via each player's entity scheduler on Folia.
     */
    public static void forEachOnlinePlayer(Consumer<Player> action) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (FOLIA) {
                scheduler().execute(player, () -> {
                    if (player.isOnline()) {
                        action.accept(player);
                    }
                });
            } else {
                action.accept(player);
            }
        }
    }

    /**
     * Runs {@code task} on the thread that owns {@code location}: the region thread on Folia, the
     * main thread elsewhere. Runs inline when the caller already owns the location.
     */
    public static void runAtLocation(Location location, Runnable task) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        TaskScheduler s = scheduler();
        if (s.isRegionThread(location)) {
            task.run();
        } else {
            s.execute(location, task);
        }
    }

    /**
     * Asynchronously loads the chunk containing {@code location} without blocking the calling
     * thread. The future completes on an unspecified thread; callers must hop back to a
     * location-owning thread (see {@link #runAtLocation}) before touching blocks.
     */
    public static CompletableFuture<Void> loadChunk(Location location) {
        if (location == null || location.getWorld() == null) {
            return CompletableFuture.completedFuture(null);
        }
        World world = location.getWorld();
        int chunkX = location.getBlockX() >> 4;
        int chunkZ = location.getBlockZ() >> 4;
        if (world.isChunkLoaded(chunkX, chunkZ)) {
            return CompletableFuture.completedFuture(null);
        }
        try {
            return world.getChunkAtAsync(chunkX, chunkZ).thenApply(chunk -> null);
        } catch (Throwable t) {
            // Very old servers without getChunkAtAsync: give up rather than force a sync load.
            return CompletableFuture.completedFuture(null);
        }
    }
}
