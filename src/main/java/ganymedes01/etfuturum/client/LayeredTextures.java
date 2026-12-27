package ganymedes01.etfuturum.client;

import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import net.minecraft.util.ResourceLocation;

import com.google.common.collect.ImmutableMap;

import ganymedes01.etfuturum.core.assets.MojangAssets;

/**
 * Builds textures that are mostly Mojang's from the original and an overlay, so that we only ship the part that
 * differs.
 */
final class LayeredTextures {

    private static final String OVERLAYS = "/assets/etfuturum/textures/overlays/";
    /** Overlay pixels of this color cut a hole into the original. */
    private static final int HOLE = 0xFFFF00FF;

    private static final Pattern IRON_SHULKER = Pattern.compile(
        "ironshulkerbox:textures/model/(\\w+)/shulker_(?:\\w+_)?(iron|copper|silver|gold|diamond|crystal|obsidian)\\.png");
    private static final Pattern DEEPSLATE_ORE = Pattern.compile("etfuturum:textures/blocks/(.*deepslate.*\\.png)");
    private static final Pattern SCREEN = Pattern
        .compile("etfuturum:textures/gui/container/iron(?:barrels|shulkerbox)/(\\w+)container\\.png");

    private static final String DEEPSLATE = "textures/blocks/deepslate.png";
    /** Container screen -> columns, rows */
    private static final Map<String, int[]> SCREENS = ImmutableMap.<String, int[]>builder()
        .put("copper", new int[] { 9, 5 })
        .put("iron", new int[] { 9, 6 })
        .put("silver", new int[] { 9, 8 })
        .put("gold", new int[] { 9, 9 })
        .put("diamond", new int[] { 12, 9 })
        .put("netherite", new int[] { 15, 9 })
        .build();
    private static final int SLOT = 18;

    private LayeredTextures() {}

    static boolean has(ResourceLocation resLoc) {
        String name = resLoc.toString();
        Matcher shulker = IRON_SHULKER.matcher(name);
        if (shulker.matches()) return MojangAssets.has("assets/minecraft/" + getShulker(shulker.group(1)));

        Matcher ore = DEEPSLATE_ORE.matcher(name);
        if (ore.matches()) {
            return LayeredTextures.class.getResource(OVERLAYS + "blocks/" + ore.group(1)) != null
                && MojangAssets.has("assets/minecraft/" + DEEPSLATE);
        }
        Matcher screen = SCREEN.matcher(name);
        return screen.matches() && SCREENS.containsKey(screen.group(1));
    }

    static InputStream create(ResourceLocation resLoc) throws IOException {
        String name = resLoc.toString();
        Matcher shulker = IRON_SHULKER.matcher(name);
        if (shulker.matches()) return addOverlay(getShulker(shulker.group(1)), "shulkers/" + shulker.group(2) + ".png");

        Matcher ore = DEEPSLATE_ORE.matcher(name);
        if (ore.matches()) return addOverlay(DEEPSLATE, "blocks/" + ore.group(1));

        Matcher screen = SCREEN.matcher(name);
        if (!screen.matches()) throw new FileNotFoundException(name);
        int[] size = SCREENS.get(screen.group(1));
        return createScreen(size[0], size[1]);
    }

    private static String getShulker(String color) {
        return "textures/entity/shulker/shulker" + (color.equals("vanilla") ? "" : "_" + color) + ".png";
    }

    /** The overlay can be larger than the original, and have several animation frames below each other. */
    private static InputStream addOverlay(String originalPath, String overlayPath) throws IOException {
        BufferedImage original = read(
            WoolRecolor.apply(originalPath, MojangAssets.open("assets/minecraft/" + originalPath)),
            originalPath);
        BufferedImage result = read(LayeredTextures.class.getResourceAsStream(OVERLAYS + overlayPath), overlayPath);
        int width = result.getWidth();
        int height = result.getHeight();
        int[] pixels = result.getRGB(0, 0, width, height, null, 0, width);
        for (int i = 0; i < pixels.length; i++) {
            int x = i % width * original.getWidth() / width;
            int y = i / width % width * original.getWidth() / width;
            pixels[i] = blend(original.getRGB(x, y), pixels[i]);
        }
        return WoolRecolor.toPng(pixels, 0, width, height);
    }

    private static int blend(int bottom, int top) {
        int alpha = top >>> 24;
        if (top == HOLE) return 0;
        if (alpha == 255) return top;
        if (alpha == 0 || bottom >>> 24 == 0) return bottom;

        int result = bottom & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= Math.round(((bottom >> shift & 255) * (255 - alpha) + (top >> shift & 255) * alpha) / 255F)
                << shift;
        }
        return result;
    }

    /** Stretches the vanilla chest screen to the wanted number of slots. */
    private static InputStream createScreen(int columns, int rows) throws IOException {
        BufferedImage chest = WoolRecolor.readVanilla("textures/gui/container/generic_54.png");
        int width = columns * SLOT + 22;
        int height = rows * SLOT + 94;
        int imageWidth = Math.max(256, width);
        int[] pixels = new int[imageWidth * 256];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels[y * imageWidth + x] = chest.getRGB(stretch(x, width, 176), stretch(y, height, 222));
            }
        }
        int inventoryX = (width - 9 * SLOT) / 2;
        int inventoryY = rows * SLOT + 11;
        drawSlots(pixels, imageWidth, chest, 11, 7, columns, rows);
        drawSlots(pixels, imageWidth, chest, inventoryX, inventoryY, 9, 3);
        drawSlots(pixels, imageWidth, chest, inventoryX, inventoryY + 3 * SLOT + 4, 9, 1);
        return WoolRecolor.toPng(pixels, 0, imageWidth, 256);
    }

    /** Keeps the 4 pixel border on both ends and fills the rest with the plain area next to it. */
    private static int stretch(int position, int size, int originalSize) {
        if (position < 4) return position;
        return position < size - 4 ? 8 : position - size + originalSize;
    }

    private static void drawSlots(int[] pixels, int imageWidth, BufferedImage chest, int left, int top, int columns,
        int rows) {
        for (int y = 0; y < rows * SLOT; y++) {
            for (int x = 0; x < columns * SLOT; x++) {
                pixels[(top + y) * imageWidth + left + x] = chest.getRGB(7 + x % SLOT, 17 + y % SLOT);
            }
        }
    }

    static BufferedImage read(InputStream in, String path) throws IOException {
        if (in == null) throw new FileNotFoundException(path);
        try {
            return ImageIO.read(in);
        } finally {
            in.close();
        }
    }
}
