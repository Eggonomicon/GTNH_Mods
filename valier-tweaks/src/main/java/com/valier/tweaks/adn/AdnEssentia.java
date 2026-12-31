package com.valier.tweaks.adn;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.tweaks.pipe.EssentiaMover;

/** What a network does with essentia. Its aspects are known by their tags, so nothing here needs Thaumcraft to load. */
public final class AdnEssentia {

    private AdnEssentia() {}

    public static boolean known(String tag) {
        return EssentiaMover.TC && Tc.known(tag);
    }

    /** "Ignis". */
    public static String name(String tag) {
        return EssentiaMover.TC && Tc.known(tag) ? Tc.name(tag) : tag;
    }

    /** Whether it is a phial, full or empty. */
    static boolean phial(ItemStack s) {
        return EssentiaMover.TC && s != null && Tc.phial(s);
    }

    /** The phial becomes full of the wanted aspect, or a full one empties into the network; null when it can't. */
    static ItemStack use(AdnNet net, ItemStack phial, String want) {
        return Tc.use(net, phial, want);
    }

    private static final class Tc {

        static boolean known(String tag) {
            return thaumcraft.api.aspects.Aspect.getAspect(tag) != null;
        }

        static String name(String tag) {
            return thaumcraft.api.aspects.Aspect.getAspect(tag)
                .getName();
        }

        static boolean phial(ItemStack s) {
            return s.getItem() == thaumcraft.common.config.ConfigItems.itemEssence;
        }

        static ItemStack use(AdnNet net, ItemStack held, String want) {
            thaumcraft.api.aspects.IEssentiaContainerItem it = (thaumcraft.api.aspects.IEssentiaContainerItem) held.getItem();
            if (held.getItemDamage() == 0) {
                if (want == null || net.take(AdnKey.aspect(want), 8, true) < 8) return null;
                ItemStack full = new ItemStack(held.getItem(), 1, 1);
                it.setAspects(full, new thaumcraft.api.aspects.AspectList().add(thaumcraft.api.aspects.Aspect.getAspect(want), 8));
                net.take(AdnKey.aspect(want), 8, false);
                return full;
            }
            thaumcraft.api.aspects.AspectList in = it.getAspects(held);
            if (in == null || in.size() != 1) return null;
            thaumcraft.api.aspects.Aspect a = in.getAspects()[0];
            int n = a == null ? 0 : in.getAmount(a);
            if (n <= 0 || net.insert(AdnKey.aspect(a.getTag()), n, true) < n) return null;
            net.insert(AdnKey.aspect(a.getTag()), n, false);
            return new ItemStack(held.getItem(), 1, 0);
        }
    }
}
