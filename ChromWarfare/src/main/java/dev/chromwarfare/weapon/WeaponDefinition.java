package dev.chromwarfare.weapon;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;

/**
 * Definicion inmutable de un arma, cargada desde weapons/&lt;id&gt;.yml.
 * Disenada para escalar: la AK-47 es solo la primera instancia.
 */
public final class WeaponDefinition {

    /** Franja [from,to] del progreso crossbow/pull que representa una accion. */
    public record AnimBand(double from, double to) {
        public boolean contains(double progress) {
            return progress >= from && progress <= to;
        }
    }

    private final String id;
    private final String displayName;
    private final NamespacedKey itemModel;      // p.ej. tacz:ak47 -> minecraft:item_model
    private final Material baseMaterial;        // CROSSBOW (activa using_item + crossbow/pull)
    private final String slotId;

    // municion
    private final String ammoName;
    private final int magazineSize;
    private final int reserveDefault;
    private final Material chargedProjectile;

    // dano
    private final double damageBase;
    private final double headshotMultiplier;
    private final double falloffStart;
    private final double falloffEnd;
    private final double falloffMin;

    // cadencia
    private final boolean automatic;
    private final double shotsPerSecond;
    private final long burstCooldownMs;

    // bandas de animacion sobre el progreso del cliente
    private final AnimBand rest;
    private final AnimBand magOut;
    private final AnimBand magIn;
    private final AnimBand bolt;
    private final AnimBand ready;
    private final AnimBand fireKick;

    // recarga
    private final long reloadTotalMs;
    private final long magOutMs;
    private final long magInMs;
    private final long boltMs;
    private final boolean cancelOnRelease;

    // sonidos (eventos vanilla remapeados por el pack)
    private final String shootEvent;
    private final String magOutEvent;
    private final String magInEvent;
    private final String boltEvent;
    // ids personalizados directos (namespace tacz u otro)
    private final String shootCustom;
    private final String magOutCustom;
    private final String magInCustom;
    private final String boltCustom;
    private final float soundVolume;
    private final float soundPitch;

    // retroceso visual
    private final boolean visualRecoil;
    private final double kickBack;
    private final double kickUpDegrees;
    private final double recoverySpeedDegreesPerTick;
    private final double[] patternDegrees;

    // retroceso mecanico
    private final boolean mechanicalRecoil;
    private final double baseSpreadDeg;
    private final double perShotSpreadDeg;
    private final double maxSpreadDeg;
    private final double spreadRecoveryDegPerTick;
    private final double movingSpreadMultiplier;
    private final int accuracyPenaltyTicks;

    // trazadoras
    private final boolean tracerEnabled;
    private final int tracerColorRgb;
    private final float tracerSize;
    private final int tracerDurationTicks;
    private final double tracerStepBlocks;
    private final double muzzleOffset;
    private final double rightOffset;
    private final double downOffset;

    public WeaponDefinition(String id, String displayName, NamespacedKey itemModel,
                            Material baseMaterial, String slotId,
                            String ammoName, int magazineSize, int reserveDefault,
                            Material chargedProjectile,
                            double damageBase, double headshotMultiplier,
                            double falloffStart, double falloffEnd, double falloffMin,
                            boolean automatic, double shotsPerSecond, long burstCooldownMs,
                            AnimBand rest, AnimBand magOut, AnimBand magIn,
                            AnimBand bolt, AnimBand ready, AnimBand fireKick,
                            long reloadTotalMs, long magOutMs, long magInMs, long boltMs,
                            boolean cancelOnRelease,
                            String shootEvent, String magOutEvent, String magInEvent,
                            String boltEvent,
                            String shootCustom, String magOutCustom, String magInCustom,
                            String boltCustom, float soundVolume, float soundPitch,
                            boolean visualRecoil, double kickBack, double kickUpDegrees,
                            double recoverySpeedDegreesPerTick, double[] patternDegrees,
                            boolean mechanicalRecoil, double baseSpreadDeg,
                            double perShotSpreadDeg, double maxSpreadDeg,
                            double spreadRecoveryDegPerTick, double movingSpreadMultiplier,
                            int accuracyPenaltyTicks,
                            boolean tracerEnabled, int tracerColorRgb, float tracerSize,
                            int tracerDurationTicks, double tracerStepBlocks,
                            double muzzleOffset, double rightOffset, double downOffset) {
        this.id = id;
        this.displayName = displayName;
        this.itemModel = itemModel;
        this.baseMaterial = baseMaterial;
        this.slotId = slotId;
        this.ammoName = ammoName;
        this.magazineSize = magazineSize;
        this.reserveDefault = reserveDefault;
        this.chargedProjectile = chargedProjectile;
        this.damageBase = damageBase;
        this.headshotMultiplier = headshotMultiplier;
        this.falloffStart = falloffStart;
        this.falloffEnd = falloffEnd;
        this.falloffMin = falloffMin;
        this.automatic = automatic;
        this.shotsPerSecond = shotsPerSecond;
        this.burstCooldownMs = burstCooldownMs;
        this.rest = rest;
        this.magOut = magOut;
        this.magIn = magIn;
        this.bolt = bolt;
        this.ready = ready;
        this.fireKick = fireKick;
        this.reloadTotalMs = reloadTotalMs;
        this.magOutMs = magOutMs;
        this.magInMs = magInMs;
        this.boltMs = boltMs;
        this.cancelOnRelease = cancelOnRelease;
        this.shootEvent = shootEvent;
        this.magOutEvent = magOutEvent;
        this.magInEvent = magInEvent;
        this.boltEvent = boltEvent;
        this.shootCustom = shootCustom;
        this.magOutCustom = magOutCustom;
        this.magInCustom = magInCustom;
        this.boltCustom = boltCustom;
        this.soundVolume = soundVolume;
        this.soundPitch = soundPitch;
        this.visualRecoil = visualRecoil;
        this.kickBack = kickBack;
        this.kickUpDegrees = kickUpDegrees;
        this.recoverySpeedDegreesPerTick = recoverySpeedDegreesPerTick;
        this.patternDegrees = patternDegrees;
        this.mechanicalRecoil = mechanicalRecoil;
        this.baseSpreadDeg = baseSpreadDeg;
        this.perShotSpreadDeg = perShotSpreadDeg;
        this.maxSpreadDeg = maxSpreadDeg;
        this.spreadRecoveryDegPerTick = spreadRecoveryDegPerTick;
        this.movingSpreadMultiplier = movingSpreadMultiplier;
        this.accuracyPenaltyTicks = accuracyPenaltyTicks;
        this.tracerEnabled = tracerEnabled;
        this.tracerColorRgb = tracerColorRgb;
        this.tracerSize = tracerSize;
        this.tracerDurationTicks = tracerDurationTicks;
        this.tracerStepBlocks = tracerStepBlocks;
        this.muzzleOffset = muzzleOffset;
        this.rightOffset = rightOffset;
        this.downOffset = downOffset;
    }

    // --- getters ---
    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public NamespacedKey getItemModel() { return itemModel; }
    public Material getBaseMaterial() { return baseMaterial; }
    public String getSlotId() { return slotId; }
    public String getAmmoName() { return ammoName; }
    public int getMagazineSize() { return magazineSize; }
    public int getReserveDefault() { return reserveDefault; }
    public Material getChargedProjectile() { return chargedProjectile; }
    public double getDamageBase() { return damageBase; }
    public double getHeadshotMultiplier() { return headshotMultiplier; }
    public double getFalloffStart() { return falloffStart; }
    public double getFalloffEnd() { return falloffEnd; }
    public double getFalloffMin() { return falloffMin; }
    public boolean isAutomatic() { return automatic; }
    public double getShotsPerSecond() { return shotsPerSecond; }
    public long getBurstCooldownMs() { return burstCooldownMs; }
    public AnimBand getRest() { return rest; }
    public AnimBand getMagOut() { return magOut; }
    public AnimBand getMagIn() { return magIn; }
    public AnimBand getBolt() { return bolt; }
    public AnimBand getReady() { return ready; }
    public AnimBand getFireKick() { return fireKick; }
    public long getReloadTotalMs() { return reloadTotalMs; }
    public long getMagOutMs() { return magOutMs; }
    public long getMagInMs() { return magInMs; }
    public long getBoltMs() { return boltMs; }
    public boolean isCancelOnRelease() { return cancelOnRelease; }
    public String getShootEvent() { return shootEvent; }
    public String getMagOutEvent() { return magOutEvent; }
    public String getMagInEvent() { return magInEvent; }
    public String getBoltEvent() { return boltEvent; }
    public String getShootCustom() { return shootCustom; }
    public String getMagOutCustom() { return magOutCustom; }
    public String getMagInCustom() { return magInCustom; }
    public String getBoltCustom() { return boltCustom; }
    public float getSoundVolume() { return soundVolume; }
    public float getSoundPitch() { return soundPitch; }
    public boolean isVisualRecoil() { return visualRecoil; }
    public double getKickBack() { return kickBack; }
    public double getKickUpDegrees() { return kickUpDegrees; }
    public double getRecoverySpeedDegreesPerTick() { return recoverySpeedDegreesPerTick; }
    public double[] getPatternDegrees() { return patternDegrees; }
    public boolean isMechanicalRecoil() { return mechanicalRecoil; }
    public double getBaseSpreadDeg() { return baseSpreadDeg; }
    public double getPerShotSpreadDeg() { return perShotSpreadDeg; }
    public double getMaxSpreadDeg() { return maxSpreadDeg; }
    public double getSpreadRecoveryDegPerTick() { return spreadRecoveryDegPerTick; }
    public double getMovingSpreadMultiplier() { return movingSpreadMultiplier; }
    public int getAccuracyPenaltyTicks() { return accuracyPenaltyTicks; }
    public boolean isTracerEnabled() { return tracerEnabled; }
    public int getTracerColorRgb() { return tracerColorRgb; }
    public float getTracerSize() { return tracerSize; }
    public int getTracerDurationTicks() { return tracerDurationTicks; }
    public double getTracerStepBlocks() { return tracerStepBlocks; }
    public double getMuzzleOffset() { return muzzleOffset; }
    public double getRightOffset() { return rightOffset; }
    public double getDownOffset() { return downOffset; }

    /** Multiplicador de dano por distancia (falloff lineal con minimo). */
    public double damageAtDistance(double distance) {
        if (distance <= falloffStart) return damageBase;
        if (distance >= falloffEnd) return damageBase * falloffMin;
        double t = (distance - falloffStart) / Math.max(1.0, falloffEnd - falloffStart);
        return damageBase * (1.0 - t * (1.0 - falloffMin));
    }
}
