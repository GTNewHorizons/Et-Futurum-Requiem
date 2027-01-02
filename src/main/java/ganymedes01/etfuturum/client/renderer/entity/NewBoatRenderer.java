package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.model.ModelNewBoat;
import ganymedes01.etfuturum.entities.EntityNewBoat;

public class NewBoatRenderer extends Render {

    private final ModelNewBoat boatModel = new ModelNewBoat(false);
    private final ModelNewBoat raftModel = new ModelNewBoat(true);

    public NewBoatRenderer() {
        shadowSize = 0.8F;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityNewBoat boat = (EntityNewBoat) entity;
        ModelNewBoat model = boat.isRaft() ? raftModel : boatModel;

        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 0.375D, z);
        GL11.glRotatef(180F - yaw, 0F, 1F, 0F);
        float ticks = boat.getHitTicks() - partialTicks;
        if (ticks > 0F) {
            float damage = Math.max(0F, boat.getDamage() - partialTicks);
            GL11.glRotatef(MathHelper.sin(ticks) * ticks * damage / 10F * boat.getRockDirection(), 1F, 0F, 0F);
        }

        GL11.glPushMatrix();
        renderExtraBoatContents(boat, partialTicks);
        GL11.glPopMatrix();

        bindEntityTexture(boat);
        GL11.glScalef(-1F, -1F, 1F);
        GL11.glRotatef(90F, 0F, 1F, 0F);
        model.render(boat, partialTicks);
        if (!boat.isRaft() && !boat.isUnderWater()) {
            GL11.glColorMask(false, false, false, false);
            model.renderWaterPlate();
            GL11.glColorMask(true, true, true, true);
        }
        GL11.glPopMatrix();
    }

    /**
     * Draws what is in the boat, in blocks: x to the right, y up and z to the stern, from 0.375 above its lowest edge.
     */
    protected void renderExtraBoatContents(EntityNewBoat boat, float partialTicks) {}

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityNewBoat) entity).getResourceLocation();
    }
}
