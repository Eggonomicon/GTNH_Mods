package com.valier.tweaks.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.planet.BossSpec;
import com.valier.tweaks.planet.EntityBossBolt;
import com.valier.tweaks.planet.EntityBossMinion;
import com.valier.tweaks.planet.EntityValierBoss;

import cpw.mods.fml.client.registry.RenderingRegistry;

/**
 * 2.10.0: band I's bosses, drawn from six box models (golem, biped, quadruped, beetle, serpent, tree) laid out for
 * tools/gen_boss_art.py's 64x64 skins, each boss at its own scale, with a boss bar. Minions are small copies of their
 * boss; bolts are a turning sprite of a vanilla item.
 */
public class RenderBoss extends RenderLiving {

    private final ResourceLocation skin;
    private final float scale;

    RenderBoss(BossSpec s) {
        super(model(s.shape), 0.5F * s.scale);
        skin = new ResourceLocation(ValierTweaks.MODID, "textures/entity/boss/" + s.key + ".png");
        scale = s.scale;
    }

    public static void register() {
        for (BossSpec s : BossSpec.values()) {
            @SuppressWarnings("unchecked")
            Class<? extends Entity> c = (Class<? extends Entity>) EntityValierBoss.CLASSES[s.ordinal()];
            RenderingRegistry.registerEntityRenderingHandler(c, new RenderBoss(s));
        }
        RenderingRegistry.registerEntityRenderingHandler(EntityBossMinion.class, new Minion());
        RenderingRegistry.registerEntityRenderingHandler(EntityBossBolt.class, new Bolt());
    }

    static ModelBase model(BossSpec.Shape s) {
        switch (s) {
            case GOLEM: return new Golem();
            case BIPED: return new Biped();
            case QUAD: return new Quad();
            case BEETLE: return new Beetle();
            case SERPENT: return new Serpent();
            default: return new Tree();
        }
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof IBossDisplayData) BossStatus.setBossStatus((IBossDisplayData) e, true);
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) {
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return skin;
    }

    /** A boss's helper: its boss's model and skin, small. */
    static final class Minion extends RenderLiving {

        private final ModelBase[] models = new ModelBase[BossSpec.Shape.values().length];

        Minion() {
            super(new Golem(), 0.3F);
            for (BossSpec.Shape s : BossSpec.Shape.values()) models[s.ordinal()] = model(s);
        }

        @Override
        public void doRender(EntityLiving e, double x, double y, double z, float yaw, float pt) {
            mainModel = models[((EntityBossMinion) e).boss().shape.ordinal()];
            super.doRender(e, x, y, z, yaw, pt);
        }

        @Override
        protected void preRenderCallback(EntityLivingBase e, float pt) {
            float f = ((EntityBossMinion) e).boss().shape == BossSpec.Shape.SERPENT ? 0.3F : 0.4F;
            GL11.glScalef(f, f, f);
        }

        @Override
        protected ResourceLocation getEntityTexture(Entity e) {
            return new ResourceLocation(ValierTweaks.MODID, "textures/entity/boss/" + ((EntityBossMinion) e).boss().key + ".png");
        }
    }

    /** A bolt: a vanilla item's sprite facing the camera, as snowballs are drawn. */
    static final class Bolt extends Render {

        @Override
        public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
            Item item;
            switch (((EntityBossBolt) e).kind()) {
                case SALT: item = Items.quartz; break;
                case SHOCK: item = Items.glowstone_dust; break;
                case RUNE: item = Items.ender_pearl; break;
                case FIRE: item = Items.fire_charge; break;
                case ASH: item = Items.gunpowder; break; // 2.11.0: band II's
                case ACID: item = Items.slime_ball; break;
                case FROST: item = Items.snowball; break;
                case CRYSTAL: item = Items.diamond; break;
                case RESIN: item = Items.gold_nugget; break;
                case SAP: item = Items.clay_ball; break;
                case STAR: item = Items.nether_star; break;
                case DARK: item = Items.coal; break;
                case NEEDLE: item = Items.arrow; break;
                default: item = Items.flint;
            }
            IIcon icon = item.getIconFromDamage(0);
            if (icon == null) return;
            GL11.glPushMatrix();
            GL11.glTranslatef((float) x, (float) y, (float) z);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glScalef(0.6F, 0.6F, 0.6F);
            bindTexture(TextureMap.locationItemsTexture);
            Tessellator t = Tessellator.instance;
            GL11.glRotatef(180F - renderManager.playerViewY, 0, 1, 0);
            GL11.glRotatef(-renderManager.playerViewX, 1, 0, 0);
            t.startDrawingQuads();
            t.setNormal(0, 1, 0);
            t.addVertexWithUV(-0.5, -0.25, 0, icon.getMinU(), icon.getMaxV());
            t.addVertexWithUV(0.5, -0.25, 0, icon.getMaxU(), icon.getMaxV());
            t.addVertexWithUV(0.5, 0.75, 0, icon.getMaxU(), icon.getMinV());
            t.addVertexWithUV(-0.5, 0.75, 0, icon.getMinU(), icon.getMinV());
            t.draw();
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glPopMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(Entity e) {
            return TextureMap.locationItemsTexture;
        }
    }

    // ---- the models (UVs as tools/gen_boss_art.py paints them) ----------------------------------------------------

    static ModelRenderer box(ModelBase m, int u, int v, float x, float y, float z, int w, int h, int d, float px, float py, float pz) {
        ModelRenderer r = new ModelRenderer(m, u, v);
        r.setTextureSize(64, 64);
        r.addBox(x, y, z, w, h, d);
        r.setRotationPoint(px, py, pz);
        return r;
    }

    static float swing(float limb, float amount, float phase) {
        return MathHelper.cos(limb * 0.6662F + phase) * 1.2F * amount;
    }

    /** A great golem: a head with crystal spikes, a broad body with a glowing core, long arms, short legs. */
    static final class Golem extends ModelBase {

        final ModelRenderer head, body, core, armR, armL, legR, legL, spikeA, spikeB;

        Golem() {
            textureWidth = textureHeight = 64;
            head = box(this, 0, 0, -4, -8, -4, 8, 8, 8, 0, 2, -1);
            body = box(this, 0, 16, -7, 0, -4, 14, 12, 8, 0, 2, 0);
            core = box(this, 44, 20, -2, 4, -5, 4, 4, 2, 0, 2, 0);
            armR = box(this, 44, 0, -2.5F, -2, -2.5F, 5, 14, 5, -9.5F, 4, 0);
            armL = box(this, 44, 0, -2.5F, -2, -2.5F, 5, 14, 5, 9.5F, 4, 0);
            armL.mirror = true;
            legR = box(this, 0, 40, -3, 0, -3, 6, 10, 6, -3.5F, 14, 0);
            legL = box(this, 0, 40, -3, 0, -3, 6, 10, 6, 3.5F, 14, 0);
            spikeA = box(this, 32, 0, -1.5F, -6, -1.5F, 3, 6, 3, -5, 2, 0);
            spikeB = box(this, 32, 0, -1.5F, -6, -1.5F, 3, 6, 3, 5, 2, 1);
            spikeA.rotateAngleZ = -0.4F;
            spikeB.rotateAngleZ = 0.4F;
        }

        @Override
        public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float s) {
            head.rotateAngleY = yaw / 57.3F;
            head.rotateAngleX = pitch / 57.3F;
            legR.rotateAngleX = swing(limb, amount, 0) * 0.6F;
            legL.rotateAngleX = swing(limb, amount, (float) Math.PI) * 0.6F;
            armR.rotateAngleX = swing(limb, amount, (float) Math.PI) * 0.5F;
            armL.rotateAngleX = swing(limb, amount, 0) * 0.5F;
            for (ModelRenderer r : new ModelRenderer[] { head, body, core, armR, armL, legR, legL, spikeA, spikeB }) r.render(s);
        }
    }

    /** A tall robed figure (wights and wardens): biped, a robe, a crest. */
    static final class Biped extends ModelBase {

        final ModelRenderer head, body, armR, armL, legR, legL, robe, crest;

        Biped() {
            textureWidth = textureHeight = 64;
            head = box(this, 0, 0, -4, -8, -4, 8, 8, 8, 0, 0, 0);
            body = box(this, 16, 16, -4, 0, -2, 8, 12, 4, 0, 0, 0);
            armR = box(this, 40, 16, -3, -2, -2, 4, 12, 4, -5, 2, 0);
            armL = box(this, 40, 16, -1, -2, -2, 4, 12, 4, 5, 2, 0);
            armL.mirror = true;
            legR = box(this, 0, 16, -2, 0, -2, 4, 12, 4, -2, 12, 0);
            legL = box(this, 0, 16, -2, 0, -2, 4, 12, 4, 2, 12, 0);
            legL.mirror = true;
            robe = box(this, 0, 32, -5, 0, -3, 10, 10, 6, 0, 10, 0);
            crest = box(this, 32, 32, -1, -14, -1, 2, 6, 2, 0, 0, 0);
        }

        @Override
        public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float s) {
            head.rotateAngleY = crest.rotateAngleY = yaw / 57.3F;
            head.rotateAngleX = crest.rotateAngleX = pitch / 57.3F;
            legR.rotateAngleX = swing(limb, amount, 0) * 0.5F;
            legL.rotateAngleX = swing(limb, amount, (float) Math.PI) * 0.5F;
            armR.rotateAngleX = -0.3F + swing(limb, amount, (float) Math.PI) * 0.4F + MathHelper.sin(age * 0.07F) * 0.05F;
            armL.rotateAngleX = -0.3F + swing(limb, amount, 0) * 0.4F - MathHelper.sin(age * 0.07F) * 0.05F;
            for (ModelRenderer r : new ModelRenderer[] { head, body, armR, armL, legR, legL, robe, crest }) r.render(s);
        }
    }

    /** A four-legged beast (stag, hound): a long body, a head with a snout, antlers or ears, a tail. */
    static final class Quad extends ModelBase {

        final ModelRenderer body, head, snout, antR, antL, tail, earR, earL;
        final ModelRenderer[] legs = new ModelRenderer[4];

        Quad() {
            textureWidth = textureHeight = 64;
            body = box(this, 0, 0, -5, -5, -9, 10, 10, 18, 0, 9, 0);
            head = box(this, 0, 28, -3, -4, -8, 6, 6, 8, 0, 6, -9);
            snout = box(this, 16, 44, -2, -1, -12, 4, 3, 4, 0, 6, -9);
            antR = box(this, 40, 28, -0.5F, -12, -4, 1, 8, 6, -2.5F, 6, -9);
            antL = box(this, 40, 28, -0.5F, -12, -4, 1, 8, 6, 2.5F, 6, -9);
            antR.rotateAngleZ = -0.35F;
            antL.rotateAngleZ = 0.35F;
            earR = box(this, 32, 44, -1, -7, -3, 2, 3, 1, -2, 6, -9);
            earL = box(this, 32, 44, -1, -7, -3, 2, 3, 1, 2, 6, -9);
            tail = box(this, 0, 44, -1, -1, 0, 2, 2, 6, 0, 6, 9);
            tail.rotateAngleX = 0.6F;
            for (int i = 0; i < 4; i++) legs[i] = box(this, 28, 28, -1.5F, 0, -1.5F, 3, 10, 3, i % 2 == 0 ? -3.5F : 3.5F, 14, i < 2 ? -6 : 6);
        }

        @Override
        public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float s) {
            boolean stag = e instanceof EntityValierBoss && ((EntityValierBoss) e).spec == BossSpec.RIME_STAG
                || e instanceof EntityBossMinion && ((EntityBossMinion) e).boss() == BossSpec.RIME_STAG;
            for (ModelRenderer r : new ModelRenderer[] { head, snout, antR, antL, earR, earL }) {
                r.rotateAngleY = yaw / 57.3F;
                r.rotateAngleX = pitch / 57.3F;
            }
            for (int i = 0; i < 4; i++) legs[i].rotateAngleX = swing(limb, amount, (i == 0 || i == 3) ? 0 : (float) Math.PI) * 0.7F;
            tail.rotateAngleY = MathHelper.sin(age * 0.2F) * 0.3F;
            body.render(s);
            head.render(s);
            snout.render(s);
            if (stag) {
                antR.render(s);
                antL.render(s);
            } else {
                earR.render(s);
                earL.render(s);
            }
            tail.render(s);
            for (ModelRenderer r : legs) r.render(s);
        }
    }

    /** A great beetle: shell, belly, head with mandibles, six legs. */
    static final class Beetle extends ModelBase {

        final ModelRenderer shell, belly, head, manR, manL;
        final ModelRenderer[] legs = new ModelRenderer[6];

        Beetle() {
            textureWidth = textureHeight = 64;
            shell = box(this, 0, 0, -6, -6, -7, 12, 6, 14, 0, 14, 0);
            belly = box(this, 0, 32, -5, 0, -6, 10, 3, 12, 0, 14, 0);
            head = box(this, 0, 20, -4, -3, -5, 8, 5, 5, 0, 14, -7);
            manR = box(this, 34, 20, -0.5F, -0.5F, -5, 1, 1, 5, -2.5F, 15, -12);
            manL = box(this, 34, 20, -0.5F, -0.5F, -5, 1, 1, 5, 2.5F, 15, -12);
            manR.rotateAngleY = 0.4F;
            manL.rotateAngleY = -0.4F;
            for (int i = 0; i < 6; i++) {
                legs[i] = box(this, 26, 20, -1, 0, -1, 2, 8, 2, i % 2 == 0 ? -5 : 5, 15, -4 + (i / 2) * 4);
                legs[i].rotateAngleZ = i % 2 == 0 ? 0.7F : -0.7F;
            }
        }

        @Override
        public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float s) {
            for (int i = 0; i < 6; i++) legs[i].rotateAngleX = swing(limb, amount, (i % 3) * 2.1F) * 0.5F;
            float bite = MathHelper.sin(age * 0.15F) * 0.15F;
            manR.rotateAngleY = 0.4F + bite;
            manL.rotateAngleY = -0.4F - bite;
            for (ModelRenderer r : new ModelRenderer[] { shell, belly, head, manR, manL }) r.render(s);
            for (ModelRenderer r : legs) r.render(s);
        }
    }

    /** A serpent (eel, wyrm, worm): head and jaw, six swaying segments, fins, a tail. */
    static final class Serpent extends ModelBase {

        final ModelRenderer head, jaw, tail, finR, finL;
        final ModelRenderer[] seg = new ModelRenderer[6];

        Serpent() {
            textureWidth = textureHeight = 64;
            head = box(this, 0, 0, -4, -3, -10, 8, 6, 10, 0, 16, -4);
            jaw = box(this, 0, 32, -3, 3, -9, 6, 2, 8, 0, 16, -4);
            for (int i = 0; i < 6; i++) seg[i] = box(this, 0, 16, -4, -4, 0, 8, 8, 8, 0, 16, -4 + i * 8);
            tail = box(this, 32, 16, -2, -2, 0, 4, 4, 8, 0, 16, 44);
            finR = box(this, 36, 0, -1, -6, 0, 1, 6, 6, -4, 13, 4);
            finL = box(this, 36, 0, 0, -6, 0, 1, 6, 6, 4, 13, 4);
            finR.rotateAngleZ = -0.5F;
            finL.rotateAngleZ = 0.5F;
        }

        @Override
        public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float s) {
            float t = age * 0.15F + limb * 0.4F;
            head.rotateAngleX = jaw.rotateAngleX = pitch / 57.3F;
            jaw.rotateAngleX += 0.1F + MathHelper.sin(age * 0.1F) * 0.08F;
            for (int i = 0; i < 6; i++) {
                seg[i].rotationPointX = MathHelper.sin(t - i * 0.8F) * 2.5F;
                seg[i].rotationPointY = 16 + MathHelper.cos(t * 0.7F - i * 0.6F) * 0.8F;
            }
            tail.rotationPointX = MathHelper.sin(t - 6 * 0.8F) * 3F;
            finR.rotationPointX = seg[1].rotationPointX - 4;
            finL.rotationPointX = seg[1].rotationPointX + 4;
            finR.rotateAngleZ = -0.5F - MathHelper.sin(age * 0.3F) * 0.2F;
            finL.rotateAngleZ = 0.5F + MathHelper.sin(age * 0.3F) * 0.2F;
            head.render(s);
            jaw.render(s);
            for (ModelRenderer r : seg) r.render(s);
            tail.render(s);
            finR.render(s);
            finL.render(s);
        }
    }

    /** A walking tree: root legs, a trunk with glowing knots, branch arms, a crown of twigs. */
    static final class Tree extends ModelBase {

        final ModelRenderer trunk, head, armR, armL, legR, legL, knot1, knot2, twig1, twig2, twig3;

        Tree() {
            textureWidth = textureHeight = 64;
            trunk = box(this, 0, 0, -5, 0, -4, 10, 16, 8, 0, 0, 0);
            head = box(this, 0, 24, -4, -8, -4, 8, 8, 8, 0, 0, 0);
            armR = box(this, 36, 0, -2, -2, -2, 4, 16, 4, -7, 2, 0);
            armL = box(this, 36, 0, -2, -2, -2, 4, 16, 4, 7, 2, 0);
            armL.mirror = true;
            legR = box(this, 32, 24, -2.5F, 0, -2.5F, 5, 8, 5, -2.5F, 16, 0);
            legL = box(this, 32, 24, -2.5F, 0, -2.5F, 5, 8, 5, 2.5F, 16, 0);
            knot1 = box(this, 0, 40, -3, 4, -5, 2, 2, 1, 0, 0, 0);
            knot2 = box(this, 0, 40, 1, 9, -5, 2, 2, 1, 0, 0, 0);
            twig1 = box(this, 52, 0, -0.5F, -14, -0.5F, 1, 6, 1, -3, 0, 0);
            twig2 = box(this, 52, 0, -0.5F, -15, -0.5F, 1, 6, 1, 1, 0, 1);
            twig3 = box(this, 52, 0, -0.5F, -13, -0.5F, 1, 6, 1, 3, 0, -2);
            twig1.rotateAngleZ = -0.4F;
            twig3.rotateAngleZ = 0.5F;
        }

        @Override
        public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float s) {
            head.rotateAngleY = twig1.rotateAngleY = twig2.rotateAngleY = twig3.rotateAngleY = yaw / 57.3F * 0.5F;
            legR.rotateAngleX = swing(limb, amount, 0) * 0.4F;
            legL.rotateAngleX = swing(limb, amount, (float) Math.PI) * 0.4F;
            armR.rotateAngleX = swing(limb, amount, (float) Math.PI) * 0.3F + MathHelper.sin(age * 0.05F) * 0.1F;
            armL.rotateAngleX = swing(limb, amount, 0) * 0.3F - MathHelper.sin(age * 0.05F) * 0.1F;
            armR.rotateAngleZ = 0.25F;
            armL.rotateAngleZ = -0.25F;
            for (ModelRenderer r : new ModelRenderer[] { trunk, head, armR, armL, legR, legL, knot1, knot2, twig1, twig2, twig3 }) r.render(s);
        }
    }
}
