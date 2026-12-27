package ganymedes01.etfuturum.client.renderer.item;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.renderer.block.BlockLanternRenderer;
import ganymedes01.etfuturum.configuration.configs.ConfigTweaks;

/** Renders the held lantern as a 3D model. */
public class ItemLanternRenderer implements IItemRenderer {

    private static final int HELD_META = 0;

    /** Arm pitch for the third-person lantern pose, in radians. */
    public static final float LANTERN_ARM_PITCH = -((float) Math.PI / 2F) + 0.15F;

    /** Whether the first-person lantern arm is being drawn. */
    public static boolean renderingFirstPersonArm = false;

    /** Whether the main-hand item renderer is drawing in first person. */
    public static boolean firstPersonMainHand = true;

    /** First-person arm tilt at the shoulder, in radians. */
    public static final float FIRST_PERSON_ARM_TILT = -0.2F;

    /** Idle sway amplitude in radians. */
    public static final float ARM_SWAY_AMOUNT = 0.06F;
    public static final float ARM_SWAY_SPEED = 0.08F;
    public static final float ARM_WALK_SWAY_AMOUNT = 0.15F;

    private final RenderBlocks renderBlocks = new RenderBlocks();

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            return firstPersonMainHand && !Minecraft.getMinecraft().thePlayer.isInvisible();
        }
        return type == ItemRenderType.EQUIPPED;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Block block = Block.getBlockFromItem(item.getItem());
        if (block == null) {
            return;
        }

        TextureManager tm = Minecraft.getMinecraft()
            .getTextureManager();
        ResourceLocation terrain = tm.getResourceLocation(0);
        tm.bindTexture(terrain);

        boolean armPosed = ConfigTweaks.heldLanternPose;

        GL11.glPushMatrix();

        switch (type) {
            case EQUIPPED_FIRST_PERSON:
                GL11.glScalef(0.6F, 0.6F, 0.6F);
                GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
                break;
            case EQUIPPED:
            default:
                if (armPosed) {
                    // Undo the block and arm rotations around the hand so the lantern hangs upright.
                    float armDeg = (float) Math.toDegrees(LANTERN_ARM_PITCH);
                    GL11.glScalef(-1.0F, -1.0F, 1.0F);
                    GL11.glRotatef(-45.0F, 0.0F, 1.0F, 0.0F);
                    GL11.glRotatef(-20.0F, 1.0F, 0.0F, 0.0F);
                    GL11.glRotatef(-armDeg, 1.0F, 0.0F, 0.0F);

                    GL11.glScalef(2.0F, 2.0F, 2.0F);
                    GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
                    GL11.glTranslatef(-0.5F, -1.3F, 0F);
                } else {
                    GL11.glTranslatef(0.4F, 0.1F, 0.4F);
                    GL11.glScalef(0.8F, 0.8F, 0.8F);
                    GL11.glTranslatef(0.0F, -0.5F, 0.0F);
                }
                break;
        }

        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        // Draw both faces because the hand transform can reverse the winding.
        GL11.glDisable(GL11.GL_CULL_FACE);

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
        t.setBrightness(0x00f000f0);
        BlockLanternRenderer.drawLanternModel(renderBlocks, block, HELD_META);
        t.draw();

        if (cull) {
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
        if (lighting) {
            GL11.glEnable(GL11.GL_LIGHTING);
        }

        GL11.glPopMatrix();
    }

    /** Raises the first-person arm and lantern in the current arm frame. */
    public static void applyFirstPersonArmOffset() {
        GL11.glTranslatef(0.0F, 0.3F, 0.0F);
    }

    /** Draws the lantern in the current first-person arm frame. */
    public static void drawFirstPersonHangingLantern(RenderBlocks renderBlocks, Block block) {
        GL11.glPushMatrix();

        net.minecraft.client.renderer.texture.TextureManager tm = Minecraft.getMinecraft()
            .getTextureManager();
        tm.bindTexture(tm.getResourceLocation(0));

        // Invert the empty-hand rotations in reverse order to align the lantern with the view.
        GL11.glRotatef(135.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-200.0F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(-120.0F, 0.0F, 0.0F, 1.0F);
        GL11.glRotatef(-45.0F, 0.0F, 1.0F, 0.0F);

        GL11.glTranslatef(0.0F, 0.3F, -0.5F);
        GL11.glScalef(1F, 1F, 1F);
        GL11.glTranslatef(-0.19F, -0.5F, -0.19F);

        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
        t.setBrightness(0x00f000f0);
        BlockLanternRenderer.drawLanternModel(renderBlocks, block, HELD_META);
        t.draw();

        if (cull) {
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
        if (lighting) {
            GL11.glEnable(GL11.GL_LIGHTING);
        }

        GL11.glPopMatrix();
    }

}
