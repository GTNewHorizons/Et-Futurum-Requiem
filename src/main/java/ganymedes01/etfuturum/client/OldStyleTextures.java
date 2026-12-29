package ganymedes01.etfuturum.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import javax.imageio.ImageIO;

import com.google.common.collect.ImmutableMap;

import ganymedes01.etfuturum.core.assets.MojangAssets;

/**
 * Puts the 1.7.10 background or gems into Mojang's newer textures, so they fit in with the vanilla blocks and items
 * around them.
 * Also makes the opaque leaves for Fast graphics, which newer versions no longer have.
 */
final class OldStyleTextures {

    private static final String MODERN = "assets/etfuturum/textures/modern/";

    /** Texture -> its newer background, 1.7.10 background */
    private static final Map<String, String[]> BACKGROUNDS = ImmutableMap.of(
        "textures/blocks/copper_ore.png",
        new String[] { "stone", "textures/blocks/stone.png" },
        "textures/blocks/nether_gold_ore.png",
        new String[] { "netherrack", "textures/blocks/netherrack.png" },
        "textures/blocks/crimson_nylium_side.png",
        new String[] { "netherrack", "textures/blocks/netherrack.png" },
        "textures/blocks/warped_nylium_side.png",
        new String[] { "netherrack", "textures/blocks/netherrack.png" },
        "textures/items/honey_bottle.png",
        new String[] { "glass_bottle", "textures/items/potion_bottle_drinkable.png" });

    /** Opaque leaves -> the color behind them */
    private static final Map<String, Integer> OPAQUE_LEAVES = ImmutableMap.of(
        "textures/blocks/azalea_leaves_opaque.png",
        0x2D3F1A,
        "textures/blocks/flowering_azalea_leaves_opaque.png",
        0x2D3F1A,
        "textures/blocks/cherry_leaves_opaque.png",
        0xD06AA0,
        "textures/blocks/mangrove_leaves_opaque.png",
        0x4A4949);

    private OldStyleTextures() {}

    static InputStream apply(String path, InputStream in) throws IOException {
        if (path.equals("textures/blocks/deepslate_diamond_ore.png")) return applyDiamonds(in);
        if (OPAQUE_LEAVES.containsKey(path)) return fillHoles(in, OPAQUE_LEAVES.get(path));

        String[] background = BACKGROUNDS.get(path);
        InputStream modern = background == null ? null : MojangAssets.open(MODERN + background[0] + ".png");
        if (modern == null) return in;

        BufferedImage texture = read(in);
        int width = texture.getWidth();
        int height = texture.getHeight();
        int[] pixels = getPixels(texture, width, height);
        int[] modernPixels = getPixels(ImageIO.read(modern), width, height);
        int[] oldPixels = getPixels(WoolRecolor.readVanilla(background[1]), width, height);
        for (int i = 0; i < pixels.length; i++) {
            boolean transparent = (pixels[i] | modernPixels[i]) >>> 24 == 0;
            if (transparent || pixels[i] == modernPixels[i]) pixels[i] = oldPixels[i];
        }
        return WoolRecolor.toPng(pixels, 0, width, height);
    }

    /** The gems are in the same place in both versions, only their colors changed. */
    private static InputStream applyDiamonds(InputStream in) throws IOException {
        BufferedImage texture = read(in);
        int width = texture.getWidth();
        int height = texture.getHeight();
        int[] pixels = getPixels(texture, width, height);
        int[] oldPixels = getPixels(WoolRecolor.readVanilla("textures/blocks/diamond_ore.png"), width, height);
        for (int i = 0; i < pixels.length; i++) {
            boolean isGem = (oldPixels[i] & 255) > 200;
            if (isGem) pixels[i] = oldPixels[i];
        }
        return WoolRecolor.toPng(pixels, 0, width, height);
    }

    private static InputStream fillHoles(InputStream in, int color) throws IOException {
        BufferedImage texture = read(in);
        int width = texture.getWidth();
        int height = texture.getHeight();
        int[] pixels = getPixels(texture, width, height);
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] >>> 24 == 0) pixels[i] = 0xFF000000 | color;
        }
        return WoolRecolor.toPng(pixels, 0, width, height);
    }

    private static BufferedImage read(InputStream in) throws IOException {
        try {
            return ImageIO.read(in);
        } finally {
            in.close();
        }
    }

    private static int[] getPixels(BufferedImage image, int width, int height) {
        return image.getRGB(0, 0, width, height, null, 0, width);
    }
}
