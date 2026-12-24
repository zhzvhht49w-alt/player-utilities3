package dev.playerutils.feature;

import dev.playerutils.config.ConfigManager;
import dev.playerutils.config.ModConfig;
import dev.playerutils.notify.NotificationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Sendet "/invsee Name" wie eine getippte Eingabe. Ob der Befehl ausgeführt wird,
 * entscheidet allein der Server anhand der vorhandenen Berechtigungen.
 */
public final class InvseeManager {
    private static long lastUse;
    private static boolean used;

    private InvseeManager() {
    }

    public static void reset() {
        used = false;
    }

    public static void execute(Minecraft client) {
        ModConfig config = ConfigManager.get();
        LocalPlayer self = client.player;
        if (self == null || client.level == null || client.getConnection() == null) return;
        if (!config.invseeEnabled) {
            NotificationManager.show("notify.playerutils.invsee_disabled", NotificationManager.RED);
            return;
        }

        long now = System.nanoTime() / 1_000_000L;
        if (used && now - lastUse < config.invseeCooldownMs) return;

        Player target = config.invseeLookOnly
                ? lookedAt(client, self, config.invseeRange)
                : nearest(client, self, config.invseeRange);
        if (target == null) {
            NotificationManager.show("notify.playerutils.no_player", NotificationManager.RED);
            return;
        }

        String name = target.getGameProfile().name();
        self.connection.sendCommand("invsee " + name);
        used = true;
        lastUse = now;
        NotificationManager.show("notify.playerutils.invsee_sent", NotificationManager.BLUE, name);
    }

    /** Nur echte, in der Tab-Liste geführte Spieler mit gültigem Namen. */
    private static boolean isCandidate(Minecraft client, LocalPlayer self, Player other) {
        return other != self
                && other.isAlive()
                && !other.isSpectator()
                && client.getConnection().getPlayerInfo(other.getUUID()) != null
                && ModConfig.isValidName(other.getGameProfile().name());
    }

    private static Player nearest(Minecraft client, LocalPlayer self, double range) {
        Player best = null;
        double bestDistance = range * range;
        for (Player other : client.level.players()) {
            if (!isCandidate(client, self, other)) continue;
            double distance = self.distanceToSqr(other);
            if (distance <= bestDistance) {
                best = other;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Spieler im Fadenkreuz, mit freier Sicht. */
    private static Player lookedAt(Minecraft client, LocalPlayer self, double range) {
        Vec3 start = self.getEyePosition();
        Vec3 end = start.add(self.getLookAngle().scale(range));
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player other : client.level.players()) {
            if (!isCandidate(client, self, other) || !self.hasLineOfSight(other)) continue;
            Optional<Vec3> hit = other.getBoundingBox().inflate(0.3).clip(start, end);
            if (hit.isEmpty()) continue;
            double distance = start.distanceToSqr(hit.get());
            if (distance < bestDistance) {
                best = other;
                bestDistance = distance;
            }
        }
        return best;
    }
}
