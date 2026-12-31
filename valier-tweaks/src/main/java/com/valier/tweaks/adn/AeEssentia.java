package com.valier.tweaks.adn;

import thaumcraft.api.aspects.Aspect;
import thaumicenergistics.common.storage.AEEssentiaStack;

import appeng.api.storage.data.AEStackTypeRegistry;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;

import cpw.mods.fml.common.Loader;

/** Essentia as Thaumic Energistics stores it in an ME network; its classes are touched only while that mod is there. */
@SuppressWarnings("rawtypes")
final class AeEssentia {

    static final boolean HERE = Loader.isModLoaded("thaumicenergistics") && Loader.isModLoaded("Thaumcraft");

    private AeEssentia() {}

    /** Null without the mod. */
    static IAEStackType type() {
        return HERE ? AEStackTypeRegistry.getType("essentia") : null;
    }

    static IAEStack stack(AdnKey k) {
        return HERE ? Its.stack(k) : null;
    }

    static AdnKey key(IAEStack s) {
        return Its.key(s);
    }

    private static final class Its {

        static IAEStack stack(AdnKey k) {
            Aspect a = Aspect.getAspect(k.aspect());
            return a == null ? null : new AEEssentiaStack(a, 1);
        }

        static AdnKey key(IAEStack s) {
            Aspect a = s instanceof AEEssentiaStack ? ((AEEssentiaStack) s).getAspect() : null;
            return a == null ? null : AdnKey.aspect(a.getTag());
        }
    }
}
