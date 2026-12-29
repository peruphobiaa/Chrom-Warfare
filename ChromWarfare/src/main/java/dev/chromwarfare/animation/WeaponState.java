package dev.chromwarfare.animation;

/**
 * Estados de la maquina de animacion del arma.
 * NO son 24 animaciones: son acciones que el plugin ancla a franjas
 * del progreso crossbow/pull [0,1] que gestiona el CLIENTE.
 */
public enum WeaponState {
    /** Arma en mano, sin uso activo (progreso = 0, modelo ak47.json / r0). */
    IDLE,
    /** Inicio de uso (cliente entra en using_item; r0->r1). */
    USE_START,
    /** Extraccion de cargador (franja mag-out, sonido magout). */
    MAG_OUT,
    /** Insercion de cargador (franja mag-in, sonido magin). */
    MAG_IN,
    /** Manipulacion del cerrojo (franja bolt, sonido bolt). */
    BOLT,
    /** Arma lista/cargada (franja ready; charge_type -> ak47_charged.json). */
    READY,
    /** Disparo en curso (fire-kick + golpe de cerrojo). */
    FIRING,
    /** Finalizacion: salida del estado de uso y vuelta a reposo. */
    FINISHING
}
