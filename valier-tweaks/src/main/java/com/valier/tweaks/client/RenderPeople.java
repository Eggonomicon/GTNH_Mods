package com.valier.tweaks.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.planet.EntityGoblin;
import com.valier.tweaks.planet.EntityKobold;
import com.valier.tweaks.planet.EntityVerdani;

import cpw.mods.fml.client.registry.RenderingRegistry;

/**
 * 2.9.0: how Mars', Phobos' and Deimos' peoples look. Each is a biped (64x64 skins, original art from
 * tools/gen_people_skins.py) with its own parts: the Verdani's long robe and tall frame, the kobold's snout, horn nubs
 * and tail, the goblin's long ears and nose; kobolds and goblins are drawn at about two thirds of a player's size.
 */
public class RenderPeople extends RenderLiving {

    private final ResourceLocation skin;
    private final float scale;

    RenderPeople(ModelBiped model, String skin, float scale) {
        super(model, 0.5F * scale);
        this.skin = new ResourceLocation(ValierTweaks.MODID, "textures/entity/" + skin + ".png");
        this.scale = scale;
    }

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(EntityVerdani.class, new RenderPeople(new Verdani(), "verdani", 1.05F));
        RenderingRegistry.registerEntityRenderingHandler(EntityKobold.class, new RenderPeople(new Kobold(), "kobold", 0.62F));
        RenderingRegistry.registerEntityRenderingHandler(EntityGoblin.class, new RenderPeople(new Goblin(), "goblin", 0.64F));
        // 2.10.0: band I
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntitySaltdelver.class, new RenderPeople(new Saltdelver(), "saltdelver", 0.72F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityMerrow.class, new RenderPeople(new Merrow(), "merrow", 0.98F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityLodekin.class, new RenderPeople(new Lodekin(), "lodekin", 1.1F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityHearthkin.class, new RenderPeople(new Hearthkin(), "hearthkin", 0.68F));
        // 2.11.0: band II
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntitySlagborn.class, new RenderPeople(new Slagborn(), "slagborn", 0.75F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityDuskling.class, new RenderPeople(new Duskling(), "duskling", 0.58F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityEmberkin.class, new RenderPeople(new Emberkin(), "emberkin", 1.0F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityLanternfolk.class, new RenderPeople(new Lanternfolk(), "lanternfolk", 1.02F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityGloamfolk.class, new RenderPeople(new Gloamfolk(), "gloamfolk", 1.12F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityNixie.class, new RenderPeople(new Nixie(), "nixie", 0.56F));
        // 2.12.0: band III
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityRimetroll.class, new RenderPeople(new Rimetroll(), "rimetroll", 1.3F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityDrakeling.class, new RenderPeople(new Drakeling(), "drakeling", 0.82F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityMosskin.class, new RenderPeople(new Mosskin(), "mosskin", 1.15F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityPrismfolk.class, new RenderPeople(new Prismfolk(), "prismfolk", 1.1F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntitySelkie.class, new RenderPeople(new Selkie(), "selkie", 0.98F));
        // 2.13.0: Amun-Ra
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityThalwen.class, new RenderPeople(new Thalwen(), "thalwen", 1.08F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityMireling.class, new RenderPeople(new Mireling(), "mireling", 0.7F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityGlasswright.class, new RenderPeople(new Glasswright(), "glasswright", 1.1F));
        RenderingRegistry.registerEntityRenderingHandler(com.valier.tweaks.planet.EntityCoralkin.class, new RenderPeople(new Coralkin(), "coralkin", 1.0F));
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        float s = scale * (e.isChild() ? 0.6F : 1F);
        GL11.glScalef(s, s, s);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return skin;
    }

    private static ModelRenderer part(ModelBiped m, ModelRenderer parent, int u, int v, float x, float y, float z, int w, int h, int d) {
        ModelRenderer r = new ModelRenderer(m, u, v);
        r.setTextureSize(64, 64);
        r.addBox(x, y, z, w, h, d);
        parent.addChild(r);
        return r;
    }

    /** A biped on a 64x64 skin. */
    static class People extends ModelBiped {

        People() {
            super(0F, 0F, 64, 64);
        }
    }

    /** Tall, with a long robe from the waist and a fall of dark hair down the back. */
    static final class Verdani extends People {

        Verdani() {
            part(this, bipedBody, 0, 32, -4.5F, 10F, -2.5F, 9, 10, 5); // robe skirt
            part(this, bipedHead, 32, 32, -4F, 0F, 3.5F, 8, 6, 1); // hair down the back
        }
    }

    /** A snout, two horn nubs and a tail. */
    static final class Kobold extends People {

        Kobold() {
            part(this, bipedHead, 0, 32, -2F, -4F, -7F, 4, 3, 3); // snout
            part(this, bipedHead, 16, 32, -3.5F, -10F, -1F, 1, 2, 1); // horns
            part(this, bipedHead, 16, 32, 2.5F, -10F, -1F, 1, 2, 1);
            ModelRenderer tail = part(this, bipedBody, 24, 32, -1.5F, 0F, 0F, 3, 3, 9);
            tail.setRotationPoint(0F, 10F, 1.5F);
            tail.rotateAngleX = -0.55F;
        }
    }

    /** Long pointed ears and a long nose. */
    static final class Goblin extends People {

        Goblin() {
            ModelRenderer l = part(this, bipedHead, 0, 32, -8F, -7F, -0.5F, 4, 3, 1);
            l.rotateAngleZ = 0.25F;
            ModelRenderer r = part(this, bipedHead, 10, 32, 4F, -7F, -0.5F, 4, 3, 1);
            r.rotateAngleZ = -0.25F;
            part(this, bipedHead, 20, 32, -1F, -4F, -6F, 2, 2, 2); // nose
        }
    }

    /** 2.10.0: a white beard and a lamp on the helmet. */
    static final class Saltdelver extends People {

        Saltdelver() {
            part(this, bipedHead, 0, 32, -4F, -3F, -5F, 8, 5, 1); // beard
            part(this, bipedHead, 20, 32, -1F, -9F, -5F, 2, 2, 1); // lamp
        }
    }

    /** A fin-crest over the head and fins at the sides. */
    static final class Merrow extends People {

        Merrow() {
            part(this, bipedHead, 0, 32, -0.5F, -12F, -3F, 1, 4, 7);
            part(this, bipedHead, 18, 32, -5F, -6F, -1F, 1, 3, 3);
            part(this, bipedHead, 18, 32, 4F, -6F, -1F, 1, 3, 3);
        }
    }

    /** Copper antler-crests and long coat tails. */
    static final class Lodekin extends People {

        Lodekin() {
            part(this, bipedHead, 0, 32, -3.5F, -12F, -0.5F, 1, 4, 1);
            part(this, bipedHead, 0, 32, 2.5F, -12F, -0.5F, 1, 4, 1);
            part(this, bipedHead, 8, 32, -5.5F, -11F, -0.5F, 2, 1, 1);
            part(this, bipedHead, 8, 32, 3.5F, -11F, -0.5F, 2, 1, 1);
            part(this, bipedBody, 16, 32, -4.5F, 10F, -2.5F, 9, 8, 5);
        }
    }

    /** A broad straw hat. */
    static final class Hearthkin extends People {

        Hearthkin() {
            part(this, bipedHead, 0, 32, -6F, -8.5F, -6F, 12, 1, 12);
            part(this, bipedHead, 0, 48, -3F, -11F, -3F, 6, 3, 6);
        }
    }

    /** 2.11.0: a heavy brow ridge, a brass apron and broad shoulders of rock. */
    static final class Slagborn extends People {

        Slagborn() {
            part(this, bipedHead, 0, 32, -4.5F, -8.5F, -4.5F, 9, 2, 1); // brow
            part(this, bipedBody, 20, 32, -4F, 4F, -3F, 8, 8, 1); // apron
            part(this, bipedRightArm, 40, 32, -3.5F, -2.5F, -2.5F, 5, 3, 5); // rock shoulders
            part(this, bipedLeftArm, 40, 32, -1.5F, -2.5F, -2.5F, 5, 3, 5);
        }
    }

    /** Folded moth-wing cloaks down the back and two feathery antennae. */
    static final class Duskling extends People {

        Duskling() {
            ModelRenderer l = part(this, bipedBody, 0, 32, -6F, 0F, 2F, 6, 12, 1);
            l.rotateAngleZ = 0.12F;
            ModelRenderer r = part(this, bipedBody, 14, 32, 0F, 0F, 2F, 6, 12, 1);
            r.rotateAngleZ = -0.12F;
            ModelRenderer a = part(this, bipedHead, 28, 32, -3F, -12F, -2F, 1, 4, 1);
            a.rotateAngleZ = -0.3F;
            ModelRenderer b = part(this, bipedHead, 28, 32, 2F, -12F, -2F, 1, 4, 1);
            b.rotateAngleZ = 0.3F;
        }
    }

    /** A frill round the head and a long tail. */
    static final class Emberkin extends People {

        Emberkin() {
            part(this, bipedHead, 0, 32, -6F, -9F, 1F, 12, 6, 1); // frill
            ModelRenderer tail = part(this, bipedBody, 26, 32, -1F, 0F, 0F, 2, 2, 12);
            tail.setRotationPoint(0F, 11F, 1.5F);
            tail.rotateAngleX = -0.4F;
        }
    }

    /** A round belly, a glowing throat sac and wrap ends. */
    static final class Lanternfolk extends People {

        Lanternfolk() {
            part(this, bipedBody, 0, 32, -5F, 2F, -3.5F, 10, 9, 7); // round body
            part(this, bipedHead, 34, 32, -2F, 0F, -5F, 4, 3, 2); // throat sac
        }
    }

    /** A tall hood and a long robe. */
    static final class Gloamfolk extends People {

        Gloamfolk() {
            part(this, bipedHead, 0, 32, -4.5F, -10F, -4.5F, 9, 3, 9); // hood peak
            part(this, bipedBody, 0, 44, -4.5F, 10F, -2.5F, 9, 12, 5); // robe
        }
    }

    /** 2.12.0: a long frost beard, a bead necklace and broad shoulders. */
    static final class Rimetroll extends People {

        Rimetroll() {
            part(this, bipedHead, 0, 32, -3F, -2F, -4.5F, 6, 6, 1); // beard
            part(this, bipedBody, 14, 32, -4.5F, 0F, -3F, 9, 2, 1); // beads
            part(this, bipedRightArm, 40, 32, -3.5F, -2.5F, -2.5F, 5, 3, 5); // shoulders
            part(this, bipedLeftArm, 40, 32, -1.5F, -2.5F, -2.5F, 5, 3, 5);
        }
    }

    /** Two swept-back horns, a brass collar and a long tail. */
    static final class Drakeling extends People {

        Drakeling() {
            ModelRenderer a = part(this, bipedHead, 0, 32, -4F, -11F, 0F, 1, 4, 1);
            a.rotateAngleX = -0.5F;
            ModelRenderer b = part(this, bipedHead, 0, 32, 3F, -11F, 0F, 1, 4, 1);
            b.rotateAngleX = -0.5F;
            part(this, bipedBody, 6, 32, -4.5F, -0.5F, -2.5F, 9, 2, 5); // collar
            ModelRenderer tail = part(this, bipedBody, 34, 32, -1F, 0F, 0F, 2, 2, 12);
            tail.setRotationPoint(0F, 11F, 1.5F);
            tail.rotateAngleX = -0.5F;
        }
    }

    /** A crown of leaves and glowing seed-pods on the shoulders. */
    static final class Mosskin extends People {

        Mosskin() {
            part(this, bipedHead, 0, 32, -5F, -11F, -5F, 10, 3, 10); // leaf crown
            part(this, bipedRightArm, 40, 32, -3F, -4F, -1.5F, 3, 3, 3); // pods
            part(this, bipedLeftArm, 40, 32, 0F, -4F, -1.5F, 3, 3, 3);
        }
    }

    /** Crystal shards rising from the head and shoulders. */
    static final class Prismfolk extends People {

        Prismfolk() {
            part(this, bipedHead, 0, 32, -1F, -13F, -1F, 2, 5, 2);
            part(this, bipedHead, 0, 32, -3.5F, -11F, 0F, 1, 3, 1);
            part(this, bipedHead, 0, 32, 2.5F, -11F, 0F, 1, 3, 1);
            part(this, bipedRightArm, 8, 32, -3F, -4F, -1F, 2, 3, 2);
            part(this, bipedLeftArm, 8, 32, 1F, -4F, -1F, 2, 3, 2);
        }
    }

    /** A sealskin cloak down the back, its hood a seal's head. */
    static final class Selkie extends People {

        Selkie() {
            part(this, bipedBody, 0, 32, -4.5F, 0F, 2F, 9, 14, 1); // cloak
            part(this, bipedHead, 20, 32, -4.5F, -9F, 1F, 9, 4, 4); // hood
        }
    }

    /** 2.13.0: long pointed ears and a leaf-patterned bronze circlet. */
    static final class Thalwen extends People {

        Thalwen() {
            ModelRenderer l = part(this, bipedHead, 0, 32, -5F, -6F, -1F, 1, 2, 4);
            l.rotateAngleY = 0.4F;
            ModelRenderer r = part(this, bipedHead, 0, 32, 4F, -6F, -1F, 1, 2, 4);
            r.rotateAngleY = -0.4F;
            part(this, bipedHead, 10, 32, -4.5F, -8.5F, -4.5F, 9, 1, 9); // circlet
        }
    }

    /** Big gold eyes on top of the head and a pod cloak. */
    static final class Mireling extends People {

        Mireling() {
            part(this, bipedHead, 0, 32, -4F, -10F, -3F, 3, 3, 3);
            part(this, bipedHead, 0, 32, 1F, -10F, -3F, 3, 3, 3);
            part(this, bipedBody, 12, 32, -4.5F, 0F, 2F, 9, 10, 1); // pod cloak
        }
    }

    /** A gold-glass collar and headband. */
    static final class Glasswright extends People {

        Glasswright() {
            part(this, bipedBody, 0, 32, -4.5F, -0.5F, -2.5F, 9, 2, 5); // collar
            part(this, bipedHead, 28, 32, -4.5F, -6F, -4.5F, 9, 1, 9); // headband
        }
    }

    /** Coral branches from the head and shoulders. */
    static final class Coralkin extends People {

        Coralkin() {
            ModelRenderer a = part(this, bipedHead, 0, 32, -3F, -13F, -1F, 2, 6, 2);
            a.rotateAngleZ = -0.3F;
            ModelRenderer b = part(this, bipedHead, 0, 32, 1F, -13F, -1F, 2, 6, 2);
            b.rotateAngleZ = 0.3F;
            part(this, bipedRightArm, 8, 32, -3F, -5F, -1F, 2, 4, 2);
            part(this, bipedLeftArm, 8, 32, 1F, -5F, -1F, 2, 4, 2);
        }
    }

    /** Icicle hair spikes. */
    static final class Nixie extends People {

        Nixie() {
            part(this, bipedHead, 0, 32, -3F, -11F, -2F, 1, 3, 1);
            part(this, bipedHead, 0, 32, -1F, -12F, 0F, 1, 4, 1);
            part(this, bipedHead, 0, 32, 1F, -11F, -1F, 1, 3, 1);
            part(this, bipedHead, 0, 32, 2.5F, -10F, 1F, 1, 2, 1);
            part(this, bipedHead, 4, 32, -4F, -4F, 3.5F, 8, 6, 1); // hair down the back
        }
    }
}
