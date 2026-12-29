package dev.chromwarfare;

import dev.chromwarfare.animation.AnimationManager;
import dev.chromwarfare.animation.WeaponState;
import dev.chromwarfare.combat.RecoilService;
import dev.chromwarfare.combat.ShootingService;
import dev.chromwarfare.combat.TracerService;
import dev.chromwarfare.commands.ChromCommand;
import dev.chromwarfare.listeners.WeaponListener;
import dev.chromwarfare.sound.SoundBridge;
import dev.chromwarfare.weapon.WeaponDefinition;
import dev.chromwarfare.weapon.WeaponFactory;
import dev.chromwarfare.weapon.WeaponRegistry;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * CHROM WARFARE - plugin de armas para Paper 26.3.
 *
 * Arquitectura (ver documentacion de compatibilidad entregada):
 *   WeaponRegistry  -> definiciones YAML escalables (ak47.yml = referencia)
 *   WeaponFactory   -> ItemStack CROSSBOW + componente minecraft:item_model "tacz:ak47" + PDC
 *   AnimationManager-> maquina de estados anclada a franjas del progreso
 *                      crossbow/pull que evalua el CLIENTE (using_item).
 *                      NO escribe el progreso: lo observa y sincroniza.
 *   ShootingService -> hitscan, dano, falloff, headshot (independiente de animacion)
 *   RecoilService   -> retroceso visual/mecanico con recuperacion por tick
 *   TracerService   -> trazadoras DUST desde posicion aproximada del canon
 *   SoundBridge     -> eventos item.crossbow.* remapeados por el pack o ids tacz:*
 *   WeaponListener  -> cancela mecancia vanilla del crossbow, gestiona uso/suelta
 *
 * Limitaciones honestas verificadas contra paper-api 26.3:
 *   - La API publica no expone escritura del estado "use item" de la entidad;
 *     por eso el motor de animacion es real-use (el cliente manda el reloj).
 *   - El modo "packet" (ClientboundSetEntityData) queda deshabilitado hasta
 *     validacion empirica con cliente + resource pack reales (/cw animtest).
 */
public final class ChromWarfarePlugin extends JavaPlugin {

    private WeaponRegistry registry;
    private WeaponFactory factory;
    private AnimationManager animations;
    private ShootingService shooting;
    private RecoilService recoil;
    private TracerService tracers;
    private SoundBridge sounds;
    private String animationMode = "real-use";
    private boolean debug;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadEverything();

        // Resolver arma actual del jugador para el RecoilService
        recoil.setDefResolver(p -> factory.resolve(p.getInventory().getItemInMainHand(), registry));

        getServer().getPluginManager().registerEvents(new WeaponListener(this), this);
        PluginCommand cmd = getCommand("chromwarfare");
        if (cmd != null) {
            ChromCommand exec = new ChromCommand(this);
            cmd.setExecutor(exec);
            cmd.setTabCompleter(exec);
        }

        // Bucle de 1 tick: avance de maquinas de animacion + recuperacion de retroceso.
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player p : getServer().getOnlinePlayers()) {
                AnimationManager.Session s = animations.session(p);
                if (s != null) {
                    animations.tick(s);
                    // Recarga terminada por tiempo mientras siguen usando:
                    if (s.progress() >= 1.0 && s.state == WeaponState.READY) {
                        animations.finishReload(p, s.def, factory);
                    }
                }
            }
            recoil.tick();
        }, 1L, 1L);

        getLogger().info("[ChromWarfare] Activo. Armas: " + registry.all().keySet()
                + " | modo animacion: " + animationMode);
    }

    @Override
    public void onDisable() {
        if (animations != null) animations.clearAll();
        getLogger().info("[ChromWarfare] Desactivado.");
    }

    public void reloadEverything() {
        reloadConfig();
        animationMode = getConfig().getString("animation-mode", "real-use");
        debug = getConfig().getBoolean("debug", false);
        String soundMode = getConfig().getString("sound-mode", "events");
        String broadcast = getConfig().getString("animation-broadcast", "viewers");

        registry = new WeaponRegistry(this);
        registry.loadAll();
        factory = new WeaponFactory(this);
        animations = new AnimationManager(this);
        shooting = new ShootingService(this);
        recoil = new RecoilService();
        tracers = new TracerService(broadcast);
        sounds = new SoundBridge(this, soundMode);
    }

    // --- accessors ---
    public WeaponRegistry registry() { return registry; }
    public WeaponFactory factory() { return factory; }
    public AnimationManager animations() { return animations; }
    public ShootingService shooting() { return shooting; }
    public RecoilService recoil() { return recoil; }
    public TracerService tracers() { return tracers; }
    public SoundBridge sounds() { return sounds; }
    public boolean debug() { return debug; }
    public String animationMode() { return animationMode; }
}
