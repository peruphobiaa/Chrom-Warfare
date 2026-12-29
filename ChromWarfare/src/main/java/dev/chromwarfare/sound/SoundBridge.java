package dev.chromwarfare.sound;

import dev.chromwarfare.weapon.WeaponDefinition;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * §5 Sonidos personalizados.
 *
 * El resource pack remapea en assets/minecraft/sounds.json:
 *   item.crossbow.shoot        -> tacz:shoot
 *   item.crossbow.loading_start-> tacz:magout
 *   item.crossbow.loading_middle-> tacz:magin
 *   item.crossbow.loading_end  -> tacz:bolt
 *   item.crossbow.quick_charge_1/2/3 -> magout/magin/bolt
 *
 * Modo "events": el servidor reproduce los eventos vanilla (Sound enum).
 *   Con el pack activo, el cliente resuelve esos ids a los ogg de tacz,
 *   y TERCEROS tambien los escuchan (playSound global por ubicacion).
 * Modo "custom": reproduccion explicita por id String "tacz:shoot" etc.
 *   (solo audible para quien recibe el paquete; se envia a todos nearby).
 */
public final class SoundBridge {

    public enum Cue { SHOOT, MAG_OUT, MAG_IN, BOLT }

    private final Plugin plugin;
    private final String mode; // events | custom | both

    public SoundBridge(Plugin plugin, String mode) {
        this.plugin = plugin;
        this.mode = mode == null ? "events" : mode.toLowerCase();
    }

    public void play(Player p, WeaponDefinition def, Cue cue) {
        Sound event = switch (cue) {
            case SHOOT   -> sound(def.getShootEvent(), Sound.ITEM_CROSSBOW_SHOOT);
            case MAG_OUT -> sound(def.getMagOutEvent(), Sound.ITEM_CROSSBOW_LOADING_START);
            case MAG_IN  -> sound(def.getMagInEvent(), Sound.ITEM_CROSSBOW_LOADING_MIDDLE);
            case BOLT    -> sound(def.getBoltEvent(), Sound.ITEM_CROSSBOW_LOADING_END);
        };
        String custom = switch (cue) {
            case SHOOT   -> def.getShootCustom();
            case MAG_OUT -> def.getMagOutCustom();
            case MAG_IN  -> def.getMagInCustom();
            case BOLT    -> def.getBoltCustom();
        };

        boolean doEvents = mode.equals("events") || mode.equals("both");
        boolean doCustom = mode.equals("custom") || mode.equals("both");

        if (doEvents) {
            // Global: lo oyen el dueno y los demas jugadores (sincronizado con la accion real).
            p.getWorld().playSound(p.getLocation(), event, SoundCategory.PLAYERS,
                    def.getSoundVolume(), def.getSoundPitch());
        }
        if (doCustom && custom != null) {
            for (Player v : p.getWorld().getNearbyPlayers(p.getLocation(), 32)) {
                v.playSound(v.getLocation(), custom, SoundCategory.PLAYERS,
                        def.getSoundVolume(), def.getSoundPitch());
            }
        }
    }

    private static Sound sound(String name, Sound fallback) {
        if (name == null || name.isBlank()) return fallback;
        // Sound.valueOf(String) esta deprecado y marcado para remocion en Paper 26.x.
        // Ruta no-deprecada: resolver por NamespacedKey en el Registry de sonidos.
        try {
            org.bukkit.NamespacedKey key = org.bukkit.NamespacedKey.fromString(name.toLowerCase(java.util.Locale.ROOT));
            if (key != null) {
                Sound s = org.bukkit.Registry.SOUNDS.get(key);
                if (s != null) return s;
            }
        } catch (Exception ignored) { /* cae al filtro por nombre */ }
        // "ITEM_CROSSBOW_SHOOT" -> "minecraft:item_crossbow_shoot"; soporta keys con namespace.
        String raw = name.contains(":") ? name : "minecraft:" + name.toLowerCase(java.util.Locale.ROOT);
        Sound matched = org.bukkit.Registry.SOUNDS.stream()
                .filter(s -> {
                    net.kyori.adventure.key.Key k = s.key(); // no-deprecado (Sound$Type#key)
                    return k.value().equalsIgnoreCase(raw);  // "namespace:path"
                })
                .findFirst().orElse(null);
        return matched != null ? matched : fallback;
    }
}
