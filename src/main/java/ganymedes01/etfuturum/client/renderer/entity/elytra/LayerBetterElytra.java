package ganymedes01.etfuturum.client.renderer.entity.elytra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.model.ModelElytraWings;
import ganymedes01.etfuturum.elytra.ElytraFlight;
import ganymedes01.etfuturum.elytra.IElytraPlayer;
import ganymedes01.etfuturum.items.equipment.ItemArmorElytra;

/** Draws the wings a player wears. */
public class LayerBetterElytra {

    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/elytra.png");
    private static final ResourceLocation GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");
    private static final ModelElytraWings MODEL = new ModelElytraWings();

    /**
     * GuideNH calls this too, with the matrix of the player model set up. Angelica injects before glPushMatrix and
     * after glPopAttrib, so both have to stay in this method.
     */
    public static void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float partialTicks, float ageInTicks, float scale) {
        ItemStack wings = ItemArmorElytra.getElytra(entity);
        if (wings == null || !(entity instanceof AbstractClientPlayer player)) return;

        TextureManager textures = Minecraft.getMinecraft()
            .getTextureManager();
        boolean showCape = player.func_152122_n() && !player.getHideCape();

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_CULL_FACE);
        textures.bindTexture(showCape ? player.getLocationCape() : TEXTURE);

        GL11.glPushMatrix();
        GL11.glTranslatef(0, 0, 2 * scale);
        MODEL.setAngles(
            ((IElytraPlayer) player).etfu$getElytraWings()
                .getAngles(partialTicks),
            player.isSneaking() && !ElytraFlight.isGliding(player));
        MODEL.render(scale);
        if (wings.isItemEnchanted()) {
            textures.bindTexture(GLINT);
            renderGlint(ageInTicks, scale);
        }
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    /** Same as on vanilla armor. */
    private static void renderGlint(float ageInTicks, float scale) {
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDepthMask(false);
        GL11.glColor4f(0.38F, 0.19F, 0.608F, 1);
        for (int layer = 0; layer < 2; layer++) {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glLoadIdentity();
            GL11.glScalef(1 / 3F, 1 / 3F, 1 / 3F);
            GL11.glRotatef(30 - layer * 60, 0, 0, 1);
            GL11.glTranslatef(0, ageInTicks * (0.02F + layer * 0.06F), 0);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            MODEL.render(scale);
        }
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }
}
