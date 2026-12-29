package dev.chromwarfare.animation;

import dev.chromwarfare.ChromWarfarePlugin;
import dev.chromwarfare.sound.SoundBridge;
import dev.chromwarfare.weapon.WeaponDefinition;
import dev.chromwarfare.weapon.WeaponFactory;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Administrador de animaciones, INDEPENDIENTE del sistema de disparo.
 *
 * ============================================================
 * COMO SE CONTROLA minecraft:using_item Y minecraft:crossbow/pull
 * ============================================================
 * El servidor NO puede escribir el valor de crossbow/pull. Esa propiedad
 * la evalua el CLIENTE como 1 - (useRemaining / useDuration) mientras la
 * entidad esta "using" un crossbow. Por tanto:
 *
 *   using_item        -> lo activa el propio cliente al mantener RMB con
 *                        el CROSSBOW-arma en mano (vanilla). El servidor
 *                        SOLO observa PlayerInteractEvent/AnimationEvent.
 *   progreso 0->1     -> reloj del cliente (determinista, ~25 ticks).
 *   modelo r_n        -> lo elige el resource pack por umbrales n/24.
 *
 * Este manager ancla cada accion a una franja [from,to] del progreso y
 * dispara efectos (sonido/municion/estado) al CRUZAR umbrales, usando el
 * tiempo transcurrido desde el inicio del uso como estimacion local del
 * progreso (progress = elapsedMs / reloadTotalMs acotado a las bandas).
 *
 * Modo "packet" (reiniciar el contador de uso desde el servidor via
 * ClientboundSetEntityData) queda DELIBERADAMENTE sin implementar aqui:
 * requiere NMS no estable en 26.3 y validacion empirica con cliente real.
 * Ver ChromWarfarePlugin#animationMode y /cw animtest.
 */
public final class AnimationManager {

    /** Sesion de animacion viva de un jugador+arma. */
    public static final class Session {
        public final Player player;
        public WeaponDefinition def;     // puede reasignarse en beginUse (arma actual en mano)
        public WeaponState state = WeaponState.IDLE;
        public long useStartMs;          // cuando el cliente entro en uso
        public long lastProgressMs;      // ultimo progreso "consumido"
        public boolean magOutPlayed, magInPlayed, boltPlayed;
        public int shotsThisBurst;

        Session(Player p, WeaponDefinition d) { this.player = p; this.def = d; }

        /** Progreso estimado [0,1] sobre la duracion total de recarga. */
        public double progress() {
            if (def.getReloadTotalMs() <= 0) return 0;
            long elapsed = System.currentTimeMillis() - useStartMs;
            return Math.min(1.0, (double) elapsed / def.getReloadTotalMs());
        }
    }

    private final ChromWarfarePlugin plugin;
    private final Map<Integer, Session> sessions = new HashMap<>(); // key = player id

    public AnimationManager(ChromWarfarePlugin plugin) {
        this.plugin = plugin;
    }

    public Session session(Player p) { return sessions.get(p.getEntityId()); }

    public boolean hasActiveUse(Player p) {
        Session s = sessions.get(p.getEntityId());
        return s != null && s.state != WeaponState.IDLE && s.state != WeaponState.FINISHING;
    }

    /** El jugador comenzo a "usar" el arma (RMB held). El cliente ya esta en using_item. */
    public void beginUse(Player p, WeaponDefinition def) {
        Session s = sessions.computeIfAbsent(p.getEntityId(), k -> new Session(p, def));
        s.def = def;
        s.state = WeaponState.USE_START;
        s.useStartMs = System.currentTimeMillis();
        s.lastProgressMs = 0;
        s.magOutPlayed = s.magInPlayed = s.boltPlayed = false;
        if (plugin.debug()) p.sendActionBar("§7[ChromWarfare] §euse → r0..r23 (progreso del cliente)");
    }

    /** Avanza la maquina segun el progreso actual del cliente. Llamado cada tick. */
    public void tick(Session s) {
        double pr = s.progress();
        SoundBridge sounds = plugin.sounds();

        // Cruce de umbrales -> acciones sincronizadas con la banda visual.
        if (!s.magOutPlayed && pr >= s.def.getMagOut().from()) {
            s.magOutPlayed = true;
            s.state = WeaponState.MAG_OUT;
            sounds.play(s.player, s.def, SoundBridge.Cue.MAG_OUT);
        }
        if (!s.magInPlayed && pr >= s.def.getMagIn().from()) {
            s.magInPlayed = true;
            s.state = WeaponState.MAG_IN;
            sounds.play(s.player, s.def, SoundBridge.Cue.MAG_IN);
        }
        if (!s.boltPlayed && pr >= s.def.getBolt().from()) {
            s.boltPlayed = true;
            s.state = WeaponState.BOLT;
            sounds.play(s.player, s.def, SoundBridge.Cue.BOLT);
        }
        if (pr >= s.def.getReady().to()) {
            s.state = WeaponState.READY;
        }
    }

    /** Recarga completa iniciada por comando/tecla: fuerza la secuencia de uso. */
    public void startReload(Player p, WeaponDefinition def, WeaponFactory factory) {
        beginUse(p, def);
        // La finalizacion se resuelve en finishReload cuando el progreso cubre todas las bandas.
    }

    public void finishReload(Player p, WeaponDefinition def, WeaponFactory factory) {
        Session s = sessions.remove(p.getEntityId());
        if (s == null) return;
        s.state = WeaponState.FINISHING;
        // Aplicar resultado logico de la recarga.
        var inv = p.getInventory();
        var hand = inv.getItemInMainHand();
        if (factory.isWeapon(hand)) {
            int need = def.getMagazineSize() - factory.getAmmo(hand);
            int take = Math.min(need, factory.getReserve(hand));
            factory.setAmmo(hand, factory.getAmmo(hand) + take);
            factory.setReserve(hand, factory.getReserve(hand) - take);
            factory.applyChargedVisual(hand, def, factory.getAmmo(hand) > 0);
            p.updateInventory();
        }
        if (plugin.debug()) p.sendActionBar("§a[ChromWarfare] recarga completa");
    }

    /** Disparo registrado: marca fire-kick dentro de la sesion activa. */
    public void registerShot(Player p) {
        Session s = sessions.get(p.getEntityId());
        if (s != null) {
            s.state = WeaponState.FIRING;
            s.shotsThisBurst++;
        }
    }

    /** Cancela/interrumpe (soltar RMB, cambiar slot, morir...). */
    public void cancel(Player p) {
        sessions.remove(p.getEntityId());
    }

    public void clearAll() { sessions.clear(); }
}
