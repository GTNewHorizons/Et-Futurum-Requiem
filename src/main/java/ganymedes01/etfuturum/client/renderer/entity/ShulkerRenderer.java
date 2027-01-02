package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.model.ModelShulker;
import ganymedes01.etfuturum.entities.EntityShulker;

public class ShulkerRenderer extends RenderLiving {

    private static final String[] COLORS = { "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
        "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black" };
    private static final String[] TIERS = { "iron", "gold", "diamond", "copper", "silver", "crystal", "obsidian" };

    /**
     * 17 textures for each kind of shulker box: undyed, then the colours. The first 17 are the vanilla ones, which the
     * shulker itself uses, then one set for each Iron Shulker Box tier.
     */
    public static final ResourceLocation[] SHULKER_ENDERGOLEM_TEXTURES = new ResourceLocation[(1 + TIERS.length)
        * (1 + COLORS.length)];

    static {
        int i = 0;
        SHULKER_ENDERGOLEM_TEXTURES[i++] = new ResourceLocation("textures/entity/shulker/shulker.png");
        for (String color : COLORS) {
            SHULKER_ENDERGOLEM_TEXTURES[i++] = new ResourceLocation(
                "textures/entity/shulker/shulker_" + color + ".png");
        }
        for (String tier : TIERS) {
            SHULKER_ENDERGOLEM_TEXTURES[i++] = new ResourceLocation(
                "ironshulkerbox:textures/model/vanilla/shulker_" + tier + ".png");
            for (String color : COLORS) {
                SHULKER_ENDERGOLEM_TEXTURES[i++] = new ResourceLocation(
                    "ironshulkerbox:textures/model/" + color + "/shulker_" + color + "_" + tier + ".png");
            }
        }
    }

    public ShulkerRenderer() {
        super(new ModelShulker(), 0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return SHULKER_ENDERGOLEM_TEXTURES[(((EntityShulker) entity).getColor() + 1) % 17]; // 16 is undyed
    }

    @Override
    protected void rotateCorpse(EntityLivingBase entity, float age, float bodyYaw, float partialTicks) {
        EntityShulker shulker = (EntityShulker) entity;
        double[] slide = shulker.getSlide(partialTicks);
        if (slide != null) {
            GL11.glTranslated(slide[0], slide[1], slide[2]);
        }

        // Turn it round the middle of its block until it stands on its face
        GL11.glTranslatef(0F, 0.5F, 0F);
        switch (shulker.getAttachmentFacing()) {
            case 1:
                GL11.glRotatef(180F, 1F, 0F, 0F);
                break;
            case 3:
                GL11.glRotatef(180F, 0F, 1F, 0F);
                break;
            case 4:
                GL11.glRotatef(90F, 0F, 1F, 0F);
                break;
            case 5:
                GL11.glRotatef(-90F, 0F, 1F, 0F);
                break;
        }
        if (shulker.getAttachmentFacing() > 1) {
            GL11.glRotatef(90F, 1F, 0F, 0F);
        }
        GL11.glScalef(0.999F, 0.999F, 0.999F); // or it would flicker against its block
        GL11.glTranslatef(0F, -0.5F - 0.0078125F, 0F); // vanilla lifts all mobs by the latter

        super.rotateCorpse(entity, age, bodyYaw, partialTicks);
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase entity) {
        return 0F; // it does not fall over
    }
}
