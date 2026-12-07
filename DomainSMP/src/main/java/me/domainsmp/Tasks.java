package me.domainsmp;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

public final class Tasks {
    private Tasks() {}

    /** total tick boyunca her tick body(i), sonra end. */
    public static void repeat(int total, IntConsumer body, Runnable end) {
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (t >= total) { cancel(); if (end != null) end.run(); return; }
                body.accept(t++);
            }
        }.runTaskTimer(DomainSMP.get(), 0L, 1L);
    }

    /** stop true dönerse ya da max dolarsa biter ve end çalışır. */
    public static void until(int max, IntPredicate stop, Runnable end) {
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (t >= max || stop.test(t++)) { cancel(); if (end != null) end.run(); }
            }
        }.runTaskTimer(DomainSMP.get(), 0L, 1L);
    }

    public static void later(int ticks, Runnable r) {
        Bukkit.getScheduler().runTaskLater(DomainSMP.get(), r, ticks);
    }
}
