package dev.chromwarfare.weapon;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ChargedProjectiles;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Fabrica y reconoce los ItemStack de arma.
 *
 * §8 Compatibilidad del objeto:
 *  - El item model se asigna con el componente moderno minecraft:item_model
 *    (DataComponentTypes.ITEM_MODEL, Valued&lt;Key&gt;) -> "tacz:ak47".
 *  - La base es CROSSBOW porque es el unico item cuya propiedad
 *    minecraft:crossbow/pull existe; sin ella el pack no puede recorrer r0..r23.
 *  - No es un item vanilla "sin mas": lleva item_model + PDC identificador
 *    + nombre custom + charged-projectile visual opcional.
 */
public final class WeaponFactory {

    public static final String PDC_WEAPON = "cw_weapon";
    public static final String PDC_AMMO = "cw_ammo";
    public static final String PDC_RESERVE = "cw_reserve";

    private final Plugin plugin;

    public WeaponFactory(Plugin plugin) {
        this.plugin = plugin;
    }

    public NamespacedKey pdcAmmo()   { return new NamespacedKey(plugin, PDC_AMMO); }
    public NamespacedKey pdcReserve(){ return new NamespacedKey(plugin, PDC_RESERVE); }
    public NamespacedKey pdcWeapon() { return new NamespacedKey(plugin, PDC_WEAPON); }

    /** Crea el item de arma con el modelo tacz:ak47 aplicado via componente. */
    public ItemStack create(WeaponDefinition def) {
        ItemStack stack = new ItemStack(def.getBaseMaterial());
        Key modelKey = Key.key(def.getItemModel().getNamespace(), def.getItemModel().getKey());
        stack.setData(DataComponentTypes.ITEM_MODEL, modelKey);
        stack.setData(DataComponentTypes.CUSTOM_NAME,
                Component.text(org.bukkit.ChatColor.translateAlternateColorCodes('&', def.getDisplayName())));
        // Ocultar el tooltip de duracion/dano del crossbow vanilla para aspecto limpio.
        // Nota: en esta API el builder usa hiddenComponents(Set<DataComponentType>).
        stack.setData(DataComponentTypes.TOOLTIP_DISPLAY,
                io.papermc.paper.datacomponent.item.TooltipDisplay.tooltipDisplay()
                        .hiddenComponents(java.util.Set.<io.papermc.paper.datacomponent.DataComponentType>of(DataComponentTypes.DAMAGE))
                        .build());
        stack.setAmount(1);
        writeIds(stack, def);
        return stack;
    }

    /** Escribe identificadores propios en el PDC (independiente del material). */
    public void writeIds(ItemStack stack, WeaponDefinition def) {
        // ItemStack#getPersistentDataContainer() devuelve una vista de solo lectura;
        // la escritura se hace via editPersistentDataContainer(Consumer<PersistentDataContainer>).
        stack.editPersistentDataContainer(pdc -> {
            pdc.set(pdcWeapon(), PersistentDataType.STRING, def.getId());
            if (!pdc.has(pdcAmmo(), PersistentDataType.INTEGER)) {
                pdc.set(pdcAmmo(), PersistentDataType.INTEGER, def.getMagazineSize());
            }
            if (!pdc.has(pdcReserve(), PersistentDataType.INTEGER)) {
                pdc.set(pdcReserve(), PersistentDataType.INTEGER, def.getReserveDefault());
            }
        });
    }

    /** Marca visualmente el arma como "cargada" (dispara ak47_charged.json via charge_type). */
    public void applyChargedVisual(ItemStack stack, WeaponDefinition def, boolean charged) {
        if (charged) {
            ItemStack bullet = new ItemStack(def.getChargedProjectile());
            bullet.setData(DataComponentTypes.CUSTOM_NAME, Component.text(def.getAmmoName()));
            stack.setData(DataComponentTypes.CHARGED_PROJECTILES,
                    ChargedProjectiles.chargedProjectiles(java.util.List.of(bullet)));
        } else {
            stack.unsetData(DataComponentTypes.CHARGED_PROJECTILES);
        }
    }

    /** true si el stack es un arma gestionada por Chrom Warfare. */
    public boolean isWeapon(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) return false;
        return stack.getPersistentDataContainer().has(pdcWeapon(), PersistentDataType.STRING);
    }

    public WeaponDefinition resolve(ItemStack stack, WeaponRegistry registry) {
        if (!isWeapon(stack)) return null;
        String id = stack.getPersistentDataContainer().get(pdcWeapon(), PersistentDataType.STRING);
        return id == null ? null : registry.get(id);
    }

    public int getAmmo(ItemStack stack) {
        Integer v = stack.getPersistentDataContainer().get(pdcAmmo(), PersistentDataType.INTEGER);
        return v == null ? 0 : v;
    }

    public void setAmmo(ItemStack stack, int value) {
        final int v = Math.max(0, value);
        stack.editPersistentDataContainer(pdc -> pdc.set(pdcAmmo(), PersistentDataType.INTEGER, v));
    }

    public int getReserve(ItemStack stack) {
        Integer v = stack.getPersistentDataContainer().get(pdcReserve(), PersistentDataType.INTEGER);
        return v == null ? 0 : v;
    }

    public void setReserve(ItemStack stack, int value) {
        final int v = Math.max(0, value);
        stack.editPersistentDataContainer(pdc -> pdc.set(pdcReserve(), PersistentDataType.INTEGER, v));
    }
}
