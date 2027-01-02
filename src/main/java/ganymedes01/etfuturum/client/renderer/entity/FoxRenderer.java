package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.OpenGLHelper;
import ganymedes01.etfuturum.client.model.ModelFox;
import ganymedes01.etfuturum.entities.EntityFox;

public class FoxRenderer extends RenderLiving {

    private static final ResourceLocation texture = new ResourceLocation("textures/entity/fox/fox.png");
    private static final ResourceLocation sleepingTexture = new ResourceLocation("textures/entity/fox/fox_sleep.png");
    private static final ResourceLocation snowTexture = new ResourceLocation("textures/entity/fox/snow_fox.png");
    private static final ResourceLocation sleepingSnowTexture = new ResourceLocation(
        "textures/entity/fox/snow_fox_sleep.png");

    public FoxRenderer() {
        super(new ModelFox(), 0.4F);
    }

    protected ResourceLocation getEntityTexture(EntityFox foxEntity) {
        if (foxEntity.getFoxType() == EntityFox.Type.RED) {
            return foxEntity.isPlayerSleeping() ? sleepingTexture : texture;
        } else {
            return foxEntity.isPlayerSleeping() ? sleepingSnowTexture : snowTexture;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity p_110775_1_) {
        return this.getEntityTexture((EntityFox) p_110775_1_);
    }

    // what the heck are these MCP names
    protected void rotateCorpse(EntityFox foxEntity, float animationProgress, float bodyYaw, float tickDelta) {
        super.rotateCorpse(foxEntity, animationProgress, bodyYaw, tickDelta);
        if (foxEntity.isPouncing() || foxEntity.isStuckInSnow()) {
            float i = -(foxEntity.prevRotationPitch
                + tickDelta * (foxEntity.rotationPitch - foxEntity.prevRotationPitch));
            GL11.glRotatef(i, 1f, 0f, 0f);
        }
    }

    @Override
    protected void rotateCorpse(EntityLivingBase entity, float animationProgress, float bodyYaw, float tickDelta) {
        rotateCorpse((EntityFox) entity, animationProgress, bodyYaw, tickDelta);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase fox, float partialTicks) {
        ItemStack stack = fox.getHeldItem();
        if (stack == null) return;
        Item item = stack.getItem();

        GL11.glPushMatrix();
        if (mainModel.isChild) {
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            GL11.glTranslatef(0F, 0.5F, 0.209375F);
        }
        ((ModelFox) mainModel).head.postRender(0.0625F); // moves and turns like the head

        if (item instanceof ItemBlock && RenderBlocks.renderItemIn3d(
            Block.getBlockFromItem(item)
                .getRenderType())) {
            GL11.glTranslatef(0.0675F, 0.2625F, -0.325F);
            GL11.glScalef(0.225F, -0.225F, 0.225F);
        } else {
            GL11.glTranslatef(0.2412F, 0.24975F, -0.50075F);
            GL11.glScalef(0.335F, 0.335F, 0.335F);
            GL11.glRotatef(90F, 1F, 0F, 0F);
            // take back the tilt ItemRenderer.renderItem gives flat items
            GL11.glRotatef(-335F, 0F, 0F, 1F);
            GL11.glRotatef(-50F, 0F, 1F, 0F);
        }

        int layers = item.requiresMultipleRenderPasses() ? item.getRenderPasses(stack.getItemDamage()) : 1;
        for (int layer = 0; layer < layers; layer++) {
            OpenGLHelper.colour(item.getColorFromItemStack(stack, layer));
            renderManager.itemRenderer.renderItem(fox, stack, layer);
        }
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glPopMatrix();
    }
}
