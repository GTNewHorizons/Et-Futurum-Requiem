package ganymedes01.etfuturum.client.renderer.tileentity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.client.model.ModelHead;

@SideOnly(Side.CLIENT)
public class TileEntityFancySkullRenderer extends TileEntitySpecialRenderer {

    private static final ResourceLocation SKELETON = new ResourceLocation("textures/entity/skeleton/skeleton.png");
    private static final ResourceLocation WITHER_SKELETON = new ResourceLocation(
        "textures/entity/skeleton/wither_skeleton.png");
    private static final ResourceLocation ZOMBIE = new ResourceLocation("textures/entity/zombie/zombie.png");
    private static final ResourceLocation CREEPER = new ResourceLocation("textures/entity/creeper/creeper.png");

    public static TileEntityFancySkullRenderer instance;

    private final ModelHead model = new ModelHead(32);
    // For 64x64 textures. SimpleSkinBackport looks it up by this name for tall player skins
    private final ModelHead model2 = new ModelHead(64);

    @Override
    public void func_147497_a(TileEntityRendererDispatcher dispatcher) {
        super.func_147497_a(dispatcher);
        instance = this;
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        TileEntitySkull skull = (TileEntitySkull) tile;
        renderSkull(
            (float) x,
            (float) y,
            (float) z,
            skull.getBlockMetadata() & 7,
            skull.func_145906_b() * 22.5F,
            skull.func_145904_a(),
            skull.func_152108_a());
    }

    /** @param rotation in degrees, only for skulls on the floor (meta 1) */
    public void renderSkull(float x, float y, float z, int meta, float rotation, int type, GameProfile profile) {
        ResourceLocation texture = switch (type) {
            case 1 -> WITHER_SKELETON;
            case 2 -> ZOMBIE;
            case 3 -> getSkin(profile, AbstractClientPlayer.locationStevePng);
            case 4 -> CREEPER;
            default -> SKELETON;
        };
        float turn = switch (meta) {
            case 1 -> rotation;
            case 2 -> 0;
            case 3 -> 180;
            case 4 -> 270;
            default -> 90;
        };

        bindTexture(texture);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glPushMatrix();
        switch (meta) {
            case 1 -> GL11.glTranslatef(x + 0.5F, y, z + 0.5F);
            case 2 -> GL11.glTranslatef(x + 0.5F, y + 0.25F, z + 0.74F);
            case 3 -> GL11.glTranslatef(x + 0.5F, y + 0.25F, z + 0.26F);
            case 4 -> GL11.glTranslatef(x + 0.74F, y + 0.25F, z + 0.5F);
            default -> GL11.glTranslatef(x + 0.26F, y + 0.25F, z + 0.5F);
        }
        GL11.glScalef(-1, -1, 1);
        (type == 2 ? model2 : model).render(turn);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static ResourceLocation getSkin(GameProfile owner, ResourceLocation fallback) {
        if (owner == null) return fallback;
        SkinManager skins = Minecraft.getMinecraft()
            .func_152342_ad();
        MinecraftProfileTexture skin = skins.func_152788_a(owner)
            .get(Type.SKIN);
        return skin == null ? fallback : skins.func_152792_a(skin, Type.SKIN);
    }
}
