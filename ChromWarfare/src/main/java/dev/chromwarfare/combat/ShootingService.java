package dev.chromwarfare.combat;

import dev.chromwarfare.ChromWarfarePlugin;
import dev.chromwarfare.animation.AnimationManager;
import dev.chromwarfare.sound.SoundBridge;
import dev.chromwarfare.weapon.WeaponDefinition;
import dev.chromwarfare.weapon.WeaponFactory;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * §6 Sistema de disparo profesional, desacoplado de la animacion.
 * Raycast hitscan con: retroceso aplicado a la direccion, falloff de dano,
 * headshot aproximado (impacto por encima del 70% de la altura), trazadora
 * desde el canon y sonido sincronizado (item.crossbow.shoot -> tacz:shoot).
 */
public final class ShootingService {

    private final ChromWarfarePlugin plugin;
    private final double maxRange = 120.0;

    public ShootingService(ChromWarfarePlugin plugin) {
        this.plugin = plugin;
    }

    /** Devuelve true si el disparo se ejecuto (cadencia/municion OK). */
    public boolean tryShoot(Player p, WeaponDefinition def) {
        var inv = p.getInventory();
        var hand = inv.getItemInMainHand();
        WeaponFactory factory = plugin.factory();

        if (!factory.isWeapon(hand)) return false;
        long interval = (long) (1000.0 / Math.max(0.5, def.getShotsPerSecond()));
        AnimationManager.Session s = plugin.animations().session(p);
        long now = System.currentTimeMillis();
        if (s != null && now - s.lastProgressMs < interval) return false; // cadencia

        int ammo = factory.getAmmo(hand);
        if (ammo <= 0) {
            // clic en vacio -> sugerir recarga (banda rest/r0)
            p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_HAT,
                    org.bukkit.SoundCategory.PLAYERS, 0.4f, 0.5f);
            if (plugin.animations().hasActiveUse(p)) plugin.animations().startReload(p, def, factory);
            return false;
        }

        if (s == null) plugin.animations().beginUse(p, def);
        s = plugin.animations().session(p);
        s.lastProgressMs = now;
        s.shotsThisBurst++;

        // 1) Direccion con retroceso visual+mecanico
        Vector base = p.getEyeLocation().getDirection();
        Vector dir = plugin.recoil().applyTo(p, def, base);

        // 2) Hitscan simple contra entidades vivas cercanas al rayo
        Location origin = p.getEyeLocation();
        LivingEntity hit = raycastEntity(p, origin, dir, maxRange);

        // 3) Punto final (bloque o distancia maxima) para la trazadora
        Location end = origin.clone().add(dir.clone().multiply(hit != null
                ? origin.toVector().distance(hit.getEyeLocation().toVector()) : maxRange));
        if (hit != null) end = hit.getLocation().clone().add(new Vector(0, hit.getHeight() * 0.5, 0));

        // 4) Consumir municion + marcar fire-kick en la animacion
        factory.setAmmo(hand, ammo - 1);
        if (factory.getAmmo(hand) == 0) {
            factory.applyChargedVisual(hand, def, false);
        }
        p.updateInventory();
        plugin.animations().registerShot(p);

        // 5) Sonido de disparo (evento remapeado a tacz:shoot)
        plugin.sounds().play(p, def, SoundBridge.Cue.SHOOT);

        // 6) Retroceso registrado
        plugin.recoil().onShot(p, def);

        // 7) Trazadora desde el canon
        plugin.tracers().draw(p, def, plugin.tracers().muzzle(p, def), end);

        // fogonazo
        origin.getWorld().spawnParticle(Particle.EXPLOSION, plugin.tracers().muzzle(p, def), 1, 0, 0, 0, 0);

        // 8) Dano con falloff + headshot
        if (hit != null) {
            double dist = origin.distance(hit.getLocation());
            double dmg = def.damageAtDistance(dist);
            boolean head = end.getY() > hit.getLocation().getY() + hit.getHeight() * 0.7;
            if (head) dmg *= def.getHeadshotMultiplier();
            hit.damage(dmg,
                    org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.ARROW)
                            .withCausingEntity(p)
                            .withDirectEntity(p)
                            .withDamageLocation(origin)
                            .build());
            hit.setVelocity(dir.clone().multiply(0.25));
            if (def.getAccuracyPenaltyTicks() > 0) {
                hit.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        org.bukkit.potion.PotionEffectType.SLOWNESS,
                        def.getAccuracyPenaltyTicks(), 0, true, false, false));
            }
        } else {
            // impacto ambiental
            origin.getWorld().spawnParticle(Particle.CRIT, end, 4, 0.1, 0.1, 0.1, 0.2);
        }
        return true;
    }

    private LivingEntity raycastEntity(Player shooter, Location origin, Vector dir, double range) {
        LivingEntity best = null;
        double bestDist = range;
        for (var e : origin.getWorld().getNearbyEntities(origin, range, range, range,
                ent -> ent instanceof LivingEntity && ent.isValid()
                        && !(ent instanceof Player pl && (pl == shooter || pl.getGameMode() == org.bukkit.GameMode.CREATIVE)))) {
            LivingEntity le = (LivingEntity) e;
            Vector toEnt = le.getEyeLocation().toVector().subtract(origin.toVector());
            double proj = toEnt.dot(dir);
            if (proj <= 0 || proj > bestDist) continue;
            // distancia perpendicular al rayo (radio aproximado del cuerpo)
            Vector closest = origin.toVector().add(dir.clone().multiply(proj));
            double perp = closest.distance(le.getLocation().toVector().add(new Vector(0, le.getHeight() / 2, 0)));
            double radius = Math.max(0.45, le.getWidth() * 0.75);
            if (perp <= radius) { best = le; bestDist = proj; }
        }
        return best;
    }
}
