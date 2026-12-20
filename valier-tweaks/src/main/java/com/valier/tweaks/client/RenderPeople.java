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
}
