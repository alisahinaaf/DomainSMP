package me.domainsmp;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.util.Vector;

/** Oyuncu / domain sahibi / uyanış aurası. Seyreltmeden etkilenmez; her tick çağrılır. */
public final class Aura {
    private Aura() {}

    public static void render(Location b, AbilityType ty, int t, int boost) {
        Color c = ty.color;
        if (t % 2 == 0) {
            Fx.auraRing(b.clone().add(0, 2.55, 0), 0.55, 10 + 4 * boost, t * 0.25, c, 1.2f);
            for (int k = 0; k < 4; k++) {
                double a = t * 0.16 + k * Math.PI / 2;
                Location o = b.clone().add(Math.cos(a) * 1.6, 1.0 + Math.sin(t * 0.09 + k * 1.7) * 0.6, Math.sin(a) * 1.6);
                Fx.aura(o, c, 1.5f);
                Fx.auraPart(o, Particle.END_ROD, 1, 0.02, 0);
            }
        }
        if (t % 3 == 0) {
            Fx.auraRing(b.clone().add(0, 0.08, 0), 1.9, 20, -t * 0.1, c, 1.0f);
            double a = t * 0.3;
            for (int k = 0; k < 2; k++)
                Fx.aura(b.clone().add(Math.cos(a + k * Math.PI) * 1.1, (t * 0.07 + k) % 2.2, Math.sin(a + k * Math.PI) * 1.1), c, 1.1f);
        }
        if (t % 2 == 1) special(b, ty, t, boost);
    }

    private static void special(Location b, AbilityType ty, int t, int boost) {
        double yaw = Math.toRadians(b.getYaw());
        Vector back = new Vector(Math.sin(yaw), 0, -Math.cos(yaw));
        Vector side = Util.side(back);
        Location chest = b.clone().add(0, 1.3, 0);
        switch (ty) {
            case EXECUTION -> {
                for (int k = 0; k < 3; k++) {
                    double a = k * 2.09 + t * 0.05;
                    Fx.aura(b.clone().add(Math.cos(a) * 0.5, 1.9 - ((t * 0.18 + k * 0.6) % 1.7), Math.sin(a) * 0.5), Fx.RED, 1.1f);
                }
                double flap = Math.sin(t * 0.12) * 0.25;
                for (int sg = -1; sg <= 1; sg += 2)
                    for (int s = 0; s < 4; s++)
                        Fx.aura(chest.clone().add(back.clone().multiply(0.4 + s * 0.12)).add(side.clone().multiply(sg * (0.45 + s * 0.5))).add(0, s * 0.35 + flap * s, 0), Fx.DARKRED, 1.3f);
            }
            case RAGNAROK -> {
                Fx.ringTilt(chest, 1.4, 8 + 3 * boost, t * 0.2, 1.1, 0.3, q -> Fx.aura(q, Fx.GOLD, 1.3f));
                Fx.auraPart(b.clone().add(0, 2.2, 0), Particle.END_ROD, 2, 0.5, 0.01);
            }
            case RIFT -> Fx.star(chest.clone().add(back.clone().multiply(0.9)), side, Fx.Y, 1.1, 6, 2, t * 0.05, 0.4, q -> Fx.aura(q, Fx.PURPLE, 1.1f));
            case VOID -> {
                Fx.auraPart(chest, Particle.REVERSE_PORTAL, 3, 1.2, 0.05);
                for (int k = 0; k < 2; k++) {
                    double a = t * 0.2 + k * Math.PI;
                    Fx.aura(chest.clone().add(Math.cos(a) * 0.9, Math.sin(t * 0.13 + k) * 0.4, Math.sin(a) * 0.9), Fx.BLK, 1.8f);
                }
            }
            case INFERNO -> {
                Fx.auraPart(b.clone().add(0, 0.2, 0), Particle.FLAME, 3, 0.5, 0.03);
                Fx.auraPart(b.clone().add(0, 0.4, 0), Particle.SOUL_FIRE_FLAME, 1, 0.5, 0.02);
            }
            case OBLIVION -> {
                for (int k = 0; k < 2; k++) {
                    double a = t * 0.25 + k * Math.PI;
                    Location o = b.clone().add(Math.cos(a) * 0.9, (t * 0.1 + k * 1.1) % 2.4, Math.sin(a) * 0.9);
                    Fx.aura(o, Fx.PURPLE, 1.2f);
                    Fx.auraPart(o, Particle.ENCHANTED_HIT, 1, 0.05, 0.02);
                }
            }
            case PHANTOM -> {
                Fx.auraPart(chest.clone().add((Math.random() - 0.5) * 0.8, 0, (Math.random() - 0.5) * 0.8), Particle.SOUL, 2, 0.4, 0.02);
                Fx.auraPart(chest, Particle.GLOW, 2, 0.6, 0.02);
            }
            case BLOOD_MOON -> {
                Fx.arc(b.clone().add(0, 2.3, 0).add(back.clone().multiply(0.5)), side, Fx.Y, 0.9, 0.7, 2.45, 10, q -> Fx.aura(q, Fx.RED, 1.3f));
                Fx.aura(b.clone().add(0, 1.8 - ((t * 0.15) % 1.5), 0), Fx.DARKRED, 1.0f);
            }
        }
    }
}
