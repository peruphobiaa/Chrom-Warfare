package dev.chromwarfare.combat;

import dev.chromwarfare.weapon.WeaponDefinition;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * §6 Trazadoras.
 * Particulas DUST a lo largo del raycast, desde la posicion aproximada
 * del canon (muzzle-offset hacia adelante, right/down offsets laterales).
 * Optimizacion multijugador: si animation-broadcast=viewers se envia al
 * mundo (todos cercanos); si =self solo al shooter. Throttle por paso de
 * bloque para limitar el numero de particulas por disparo.
 */
public final class TracerService {

    private final String broadcastMode;

    public TracerService(String broadcastMode) {
        this.broadcastMode = broadcastMode == null ? "viewers" : broadcastMode.toLowerCase();
    }

    /** Punto aproximado del canon respecto al ojo del jugador. */
    public Location muzzle(Player p, WeaponDefinition def) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Vector right = new Vector(-dir.getZ(), 0, dir.getX()).normalize();
        Vector down = dir.crossProduct(right).normalize(); // perpendicular
        return eye.clone()
                .add(dir.multiply(def.getMuzzleOffset()))
                .add(right.multiply(def.getRightOffset()))
                .add(down.multiply(-def.getDownOffset()));
    }

    /** Dibuja la trayectoria from -> to con particulas de polvo de color. */
    public void draw(Player shooter, WeaponDefinition def, Location from, Location to) {
        if (!def.isTracerEnabled()) return;
        Color color = Color.fromRGB(def.getTracerColorRgb());
        Particle.DustOptions dust = new Particle.DustOptions(color, def.getTracerSize());

        Vector delta = to.toVector().subtract(from.toVector());
        double dist = delta.length();
        if (dist < 0.5) return;
        double step = Math.max(0.25, def.getTracerStepBlocks());
        int count = (int) Math.min(160, dist / step);   // cap: rendimiento
        Vector unit = delta.normalize().multiply(step);

        for (int i = 0; i <= count; i++) {
            Location loc = from.clone().add(unit.clone().multiply(i));
            emit(shooter, loc, dust);
        }
        // destello de impacto
        emit(shooter, to, new Particle.DustOptions(color, def.getTracerSize() * 1.8f));
    }

    private void emit(Player shooter, Location loc, Particle.DustOptions data) {
        if (broadcastMode.equals("self")) {
            shooter.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, data);
        } else {
            // viewers: visible para todos los trackers (particulas world son broadcast vanilla)
            loc.getWorld().spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, data);
        }
    }
}
