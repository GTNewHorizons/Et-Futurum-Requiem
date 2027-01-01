package ganymedes01.etfuturum.client;

import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.RemovalNotification;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.core.utils.Logger;
import ganymedes01.etfuturum.lib.EnumColor;
import ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern;

/** Paints the layers of each banner design into one texture, and keeps the textures that are in use. */
@SideOnly(Side.CLIENT)
public class BannerTextures {

    /** Base color and patterns -> OpenGL texture */
    private final Cache<Object, Integer> textures = CacheBuilder.newBuilder()
        .expireAfterAccess(1, TimeUnit.MINUTES)
        .removalListener((RemovalNotification<Object, Integer> unused) -> TextureUtil.deleteTexture(unused.getValue()))
        .build();
    private final Cache<String, Picture> pictures = CacheBuilder.newBuilder()
        .expireAfterAccess(1, TimeUnit.MINUTES)
        .build();

    public BannerTextures() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        ((IReloadableResourceManager) Minecraft.getMinecraft()
            .getResourceManager()).registerReloadListener(resources -> {
                textures.invalidateAll();
                pictures.invalidateAll();
            });
    }

    /** Without this, nothing expires while no banner is in view. */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        textures.cleanUp();
        pictures.cleanUp();
    }

    public void bind(int baseColor, NBTTagList patterns) {
        Integer texture = textures.getIfPresent(Arrays.asList(baseColor, patterns));
        if (texture == null) {
            texture = paint(baseColor, patterns);
            textures.put(Arrays.asList(baseColor, patterns.copy()), texture);
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    private int paint(int baseColor, NBTTagList patterns) {
        Picture cloth = getPicture("banner_base");
        if (cloth == null) cloth = new Picture(1, 1, new int[] { 0xFFFFFFFF });

        List<Layer> layers = new ArrayList<>();
        addLayer(layers, EnumBannerPattern.BASE, baseColor);
        for (int i = 0; i < patterns.tagCount(); i++) {
            NBTTagCompound tag = patterns.getCompoundTagAt(i);
            addLayer(layers, EnumBannerPattern.getPatternByID(tag.getString("Pattern")), tag.getInteger("Color"));
        }

        int width = cloth.width;
        int height = cloth.height;
        for (Layer layer : layers) {
            width = Math.max(width, layer.mask.width);
            height = Math.max(height, layer.mask.height);
        }
        int[] clothPixels = cloth.getPixels(width, height);
        int[] result = clothPixels.clone();
        for (Layer layer : layers) {
            int[] mask = layer.mask.getPixels(width, height);
            for (int i = 0; i < result.length; i++) result[i] = dye(result[i], clothPixels[i], layer.color, mask[i]);
        }

        int texture = TextureUtil.glGenTextures();
        TextureUtil.allocateTexture(texture, width, height);
        TextureUtil.uploadTexture(texture, result, width, height);
        return texture;
    }

    private void addLayer(List<Layer> layers, EnumBannerPattern pattern, int color) {
        Picture mask = pattern == null ? null : getPicture("banner/" + pattern.getPatternName());
        if (mask != null) layers.add(
            new Layer(
                mask,
                EnumColor.fromDamage(color)
                    .getMapColour().colorValue));
    }

    /** Moves a pixel towards the dyed cloth, as far as red x alpha of the mask says. */
    private static int dye(int pixel, int cloth, int color, int mask) {
        float strength = (mask >> 16 & 255) * (mask >>> 24) / (255F * 255F);
        if (strength == 0) return pixel;
        int result = pixel & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = pixel >> shift & 255;
            float to = (cloth >> shift & 255) * (color >> shift & 255) / 255F;
            result |= Math.round(from + (to - from) * strength) << shift;
        }
        return result;
    }

    /** Null if it is missing. */
    private Picture getPicture(String name) {
        try {
            return pictures.get(name, () -> read(new ResourceLocation("textures/entity/" + name + ".png")));
        } catch (ExecutionException e) {
            Logger.warn("No picture for banners: " + e.getCause());
            return null;
        }
    }

    private static Picture read(ResourceLocation location) throws IOException {
        BufferedImage image;
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(location)
            .getInputStream()) {
            image = ImageIO.read(in);
        }
        if (image == null) throw new IOException(location + " is not a picture");

        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        if (image.getColorModel()
            .getColorSpace()
            .getType() == ColorSpace.TYPE_GRAY) {
            // getRGB brightens grey pictures, so take their values as they are in the file
            int[] grey = image.getRaster()
                .getSamples(0, 0, width, height, 0, (int[]) null);
            int extraBits = image.getColorModel()
                .getComponentSize(0) - 8;
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = pixels[i] & 0xFF000000 | (grey[i] >> extraBits) * 0x010101;
            }
        }
        return new Picture(width, height, pixels);
    }

    private static class Layer {

        final Picture mask;
        final int color;

        Layer(Picture mask, int color) {
            this.mask = mask;
            this.color = color;
        }
    }

    private static class Picture {

        final int width;
        final int height;
        final int[] pixels;

        Picture(int width, int height, int[] pixels) {
            this.width = width;
            this.height = height;
            this.pixels = pixels;
        }

        /** The pixels scaled up to this size. */
        int[] getPixels(int newWidth, int newHeight) {
            if (newWidth == width && newHeight == height) return pixels;
            int[] result = new int[newWidth * newHeight];
            for (int i = 0; i < result.length; i++) {
                int x = i % newWidth * width / newWidth;
                int y = i / newWidth * height / newHeight;
                result[i] = pixels[y * width + x];
            }
            return result;
        }
    }
}
