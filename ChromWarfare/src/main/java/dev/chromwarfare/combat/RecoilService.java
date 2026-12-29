package dev.chromwarfare.combat;

import dev.chromwarfare.weapon.WeaponDefinition;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;

/**
 * §6 Retroceso visual + mecanico.
 *
 * - Visual: kick-up por disparo con patron lateral ciclico y recuperacion
 *   progresiva por tick. El servidor NO puede mover la camara del cliente
 *   vanilla sin paquetes dirigidos (ver documentacion de arquitectura);
 *   este estado se usa para (a) compensar la direccion real del disparo
 *   (efecto mecanico visible) y (b) exposicion via /cw animtest.
 * - Mecanico: dispersion acumulativa -> cada bala desvia el raycast;
 *   recuperacion por tick; multiplicador si el jugador se mueve.
 */
public final class RecoilService {

    public static final class State {
        public double accumulatedUpDeg;      // elevacion pendiente de recuperar
        public double currentSpreadDeg;      // dispersion actual
        public int shotIndex;                // posicion en el patron
        public long lastShotMs;
    }

    private final Map<java.util.UUID, State> states = new HashMap<>();

    private State state(Player p) {
        return states.computeIfAbsent(p.getUniqueId(), k -> new State());
    }

    /** Aplica un disparo: incrementa kick visual y dispersion mecanica. */
    public void onShot(Player p, WeaponDefinition def) {
        State s = state(p);
        long now = System.currentTimeMillis();
        if (now - s.lastShotMs > 1500) { s.shotIndex = 0; s.currentSpreadDeg = def.getBaseSpreadDeg(); }
        s.lastShotMs = now;

        if (def.isVisualRecoil()) {
            s.accumulatedUpDeg += def.getKickUpDegrees();
            s.shotIndex++;
        }
        if (def.isMechanicalRecoil()) {
            double mult = isMoving(p) ? def.getMovingSpreadMultiplier() : 1.0;
            s.currentSpreadDeg = Math.min(def.getMaxSpreadDeg(),
                    s.currentSpreadDeg + def.getPerShotSpreadDeg() * mult);
        }
    }

    /** Llamado cada tick por el scheduler: recuperacion progresiva. */
    public void tick() {
        // Iterar sobre una copia para poder eliminar entradas de forma segura.
        for (Map.Entry<java.util.UUID, State> e : new HashMap<>(states).entrySet()) {
            Player p = org.bukkit.Bukkit.getPlayer(e.getKey()); // UUID -> jugador online
            if (p == null || !p.isOnline()) { states.remove(e.getKey()); continue; }
            State s = e.getValue();
            WeaponDefinition def = pluginDef(p);
            double rec = def != null ? def.getRecoverySpeedDegreesPerTick() : 4.5;
            double sprRec = def != null ? def.getSpreadRecoveryDegPerTick() : 0.18;
            double base = def != null ? def.getBaseSpreadDeg() : 0.6;
            s.accumulatedUpDeg = Math.max(0, s.accumulatedUpDeg - rec);
            s.currentSpreadDeg = Math.max(base, s.currentSpreadDeg - sprRec);
        }
    }

    /** Direccion final del disparo tras aplicar retroceso mecanico + patron visual. */
    public Vector applyTo(Player p, WeaponDefinition def, Vector aim) {
        State s = state(p);
        Vector v = aim.clone().normalize();

        if (def.isMechanicalRecoil() && s.currentSpreadDeg > 0) {
            double rad = Math.toRadians(s.currentSpreadDeg);
            double yaw = (Math.random() * 2 - 1) * rad;
            double pitch = (Math.random() * 2 - 1) * rad;
            v.rotateAroundY(yaw);
            v.rotateAroundX(pitch);
        }
        // Compensacion determinista del patron visual (el "kick" sube la mira).
        if (def.isVisualRecoil() && def.getPatternDegrees().length > 0) {
            double pat = def.getPatternDegrees()[s.shotIndex % def.getPatternDegrees().length];
            v.rotateAroundY(Math.toRadians(pat));
            v.rotateAroundX(-Math.toRadians(Math.min(s.accumulatedUpDeg, 6.0)));
        }
        return v.normalize();
    }

    public double currentSpread(Player p) { return state(p).currentSpreadDeg; }
    public double pendingKick(Player p) { return state(p).accumulatedUpDeg; }

    public void clear(Player p) { states.remove(p.getEntityId()); }

    private static boolean isMoving(Player p) {
        Vector vel = p.getVelocity();
        return vel.getX() * vel.getX() + vel.getZ() * vel.getZ() > 0.01
                || !p.isOnGround();
    }

    // Resuelto por el plugin principal al registrar el listener.
    private java.util.function.Function<Player, WeaponDefinition> defResolver = p -> null;
    public void setDefResolver(java.util.function.Function<Player, WeaponDefinition> r) { this.defResolver = r; }
    private WeaponDefinition pluginDef(Player p) { return defResolver.apply(p); }
}
