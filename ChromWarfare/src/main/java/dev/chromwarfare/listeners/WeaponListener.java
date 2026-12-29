package dev.chromwarfare.listeners;

import dev.chromwarfare.ChromWarfarePlugin;
import dev.chromwarfare.animation.AnimationManager;
import dev.chromwarfare.weapon.WeaponDefinition;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Intercepta la mecanica vanilla del crossbow y la reemplaza por Chrom Warfare.
 *
 * Flujo real-use (sin mods de cliente):
 *  - RIGHT_CLICK_AIR/BLOCK con arma CROSSBOW -> el CLIENTE entra solo en
 *    "using_item" y su reloj recorre crossbow/pull 0->1 (r0..r23).
 *    El servidor registra beginUse() para anclar acciones/sonidos.
 *  - EntityShootBowEvent -> CANCELADO siempre que sea un arma CW:
 *    ninguna flecha vanilla sale; el disparo lo gestiona ShootingService.
 *  - PlayerAnimationEvent(ARM_SWING) al soltar RMB -> finaliza/cancela
 *    la sesion de animacion (cancel-on-release).
 */
public final class WeaponListener implements Listener {

    private final ChromWarfarePlugin plugin;

    public WeaponListener(ChromWarfarePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() == null) return;
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = e.getItem();
        if (item == null || item.getType() != Material.CROSSBOW) return;
        WeaponDefinition def = plugin.factory().resolve(item, plugin.registry());
        if (def == null) return; // no es arma Chrom Warfare

        Player p = e.getPlayer();
        AnimationManager anim = plugin.animations();

        // Cancelar colocacion/uso vanilla del bloque interactuado con el arma.
        if (a == Action.RIGHT_CLICK_BLOCK) e.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);

        if (!anim.hasActiveUse(p)) {
            anim.beginUse(p, def);
        } else {
            // RMB ya en uso: si cargador vacio o recarga pedida -> iniciar secuencia
            int ammo = plugin.factory().getAmmo(item);
            if (ammo <= 0) anim.startReload(p, def, plugin.factory());
        }
    }

    /** Soltar RMB / swing: fin del estado de uso del cliente. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRelease(PlayerAnimationEvent e) {
        if (e.getAnimationType() != org.bukkit.event.player.PlayerAnimationType.ARM_SWING) return;
        Player p = e.getPlayer();
        AnimationManager.Session s = plugin.animations().session(p);
        if (s == null) return;
        WeaponDefinition def = s.def;
        if (def.isCancelOnRelease()) {
            // Si la recarga habia completado las bandas, aplicarla; si no, cancelar.
            if (s.progress() >= def.getReady().to()) {
                plugin.animations().finishReload(p, def, plugin.factory());
            } else {
                plugin.animations().cancel(p);
            }
        }
    }

    /** BLOQUEAR el disparo vanilla de flechas del crossbow-arma. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onVanillaShoot(EntityShootBowEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        ItemStack bow = e.getBow();
        if (bow == null) return;
        WeaponDefinition def = plugin.factory().resolve(bow, plugin.registry());
        if (def == null) return;
        e.setCancelled(true); // el disparo real lo hace ShootingService (hitscan)
        // Si aun hay municion, efectuar disparo propio respetando cadencia.
        plugin.shooting().tryShoot(p, def);
    }

    @EventHandler
    public void onHeldChange(PlayerItemHeldEvent e) {
        plugin.animations().cancel(e.getPlayer());
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        plugin.animations().cancel(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.animations().cancel(e.getPlayer());
        plugin.recoil().clear(e.getPlayer());
    }

    /** Proteger: evitar romper bloques golpeando con LMB teniendo arma (modo creativo seguro). */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onBreak(org.bukkit.event.block.BlockBreakEvent e) {
        if (e.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        ItemStack hand = e.getPlayer().getInventory().getItemInMainHand();
        if (plugin.factory().isWeapon(hand)) {
            // El arma no debe minar bloques.
            e.setCancelled(true);
        }
    }
}
