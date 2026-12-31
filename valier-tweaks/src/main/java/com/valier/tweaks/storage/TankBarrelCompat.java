package com.valier.tweaks.storage;

/** 2.14.0: other mods told about fluid and essentia barrels (each call only with that mod loaded). */
public final class TankBarrelCompat {

    private TankBarrelCompat() {}

    /** Thaumic Energistics: essentia barrels are aspect storages its buses and interfaces may fill and drain. */
    public static void thaumicEnergistics() {
        try {
            boolean ok = thaumicenergistics.api.ThEApi.instance()
                .transportPermissions()
                .addAspectStorageTileToBothPermissions(TileEssentiaBarrel.class);
            boolean ctrl = thaumicenergistics.api.ThEApi.instance() // 2.15.0
                .transportPermissions()
                .addAspectStorageTileToBothPermissions(TileEssentiaController.class);
            boolean loom = thaumicenergistics.api.ThEApi.instance() // 2.25.0
                .transportPermissions()
                .addAspectStorageTileToBothPermissions(com.valier.tweaks.adn.TileLoom.class);
            com.valier.tweaks.ValierTweaks.LOG.info("Thaumic Energistics: essentia barrels ({}) and controllers ({}) and Looms ({}) registered", ok, ctrl, loom);
        } catch (Throwable e) {
            com.valier.tweaks.ValierTweaks.LOG.warn("Thaumic Energistics: essentia barrels not registered", e);
        }
    }
}
