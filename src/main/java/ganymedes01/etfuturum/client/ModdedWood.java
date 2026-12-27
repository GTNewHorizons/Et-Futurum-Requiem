package ganymedes01.etfuturum.client;

import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.util.ResourceLocation;

import com.google.common.collect.ImmutableMap;

import ganymedes01.etfuturum.core.assets.MojangAssets;

/**
 * Makes the stripped logs and signs of the Biomes O' Plenty and Witchery woods out of Mojang's.
 * The parts that are Biomes O' Plenty's own, like the vines on sacred oak, are read from the installed mod.
 */
final class ModdedWood {

    /** Average color of each wood's stripped log. */
    private static final Map<String, Integer> WOODS = ImmutableMap.<String, Integer>builder()
        .put("biomesoplenty:bamboo", 0xACBD65)
        .put("biomesoplenty:cherry", 0x92312E)
        .put("biomesoplenty:dark", 0x4F4653)
        .put("biomesoplenty:dead", 0x8A7966)
        .put("biomesoplenty:ethereal", 0x4E9674)
        .put("biomesoplenty:fir", 0xA69D87)
        .put("biomesoplenty:hellbark", 0xB98A52)
        .put("biomesoplenty:jacaranda", 0xD0BAB1)
        .put("biomesoplenty:magic", 0x6070AD)
        .put("biomesoplenty:mahogany", 0xBD8481)
        .put("biomesoplenty:mangrove", 0xEDE8DD)
        .put("biomesoplenty:palm", 0xBA894D)
        .put("biomesoplenty:pine", 0xAA8E73)
        .put("biomesoplenty:redwood", 0xA2553C)
        .put("biomesoplenty:sacredoak", 0xC1A071)
        .put("biomesoplenty:willow", 0x96A281)
        .put("witchery:alder", 0xB4625A)
        .put("witchery:hawthorn", 0xC9C6C4)
        .put("witchery:rowan", 0xC1A960)
        .build();

    /** Same for the vanilla woods to start from. */
    private static final Map<String, Integer> VANILLA = ImmutableMap
        .of("spruce", 0x745A34, "jungle", 0xAB8555, "bamboo", 0xD0BB58);

    private static final Pattern LOG = Pattern.compile("(\\w+):textures/blocks/stripped_(\\w+)_log(_top)?\\.png");
    private static final Pattern SIGN = Pattern.compile("(\\w+):textures/(entity/signs/|items/)(\\w+?)(_sign)?\\.png");
    private static final String BOP_BLOCKS = "/assets/biomesoplenty/textures/blocks/";
    private static final int SIZE = 16;

    private ModdedWood() {}

    static boolean has(ResourceLocation resLoc) {
        String name = resLoc.toString();
        Matcher log = LOG.matcher(name);
        if (log.matches()) {
            String wood = log.group(1) + ":" + log.group(2);
            if (isFlowerStem(wood)) return ModdedWood.class.getResource(getFlowerStem(log)) != null;
            return WOODS.containsKey(wood) && !wood.endsWith(":bamboo")
                && MojangAssets.has(getPath("blocks/stripped_spruce_log"));
        }
        Matcher sign = SIGN.matcher(name);
        return sign.matches() && WOODS.containsKey(sign.group(1) + ":" + sign.group(3))
            && !sign.group(3)
                .equals("dead")
            && sign.group(2)
                .equals("items/") == (sign.group(4) != null)
            && MojangAssets.has(getPath("items/spruce_sign"));
    }

    static InputStream create(ResourceLocation resLoc) throws IOException {
        String name = resLoc.toString();
        Matcher log = LOG.matcher(name);
        if (log.matches()) {
            String wood = log.group(1) + ":" + log.group(2);
            int[] pixels = isFlowerStem(wood) ? stripFlowerStem(getFlowerStem(log))
                : log.group(3) == null ? createLog(wood) : createLogTop(wood);
            return WoolRecolor.toPng(pixels, 0, SIZE, SIZE);
        }
        Matcher sign = SIGN.matcher(name);
        if (!sign.matches()) throw new FileNotFoundException(name);
        String wood = sign.group(1) + ":" + sign.group(3);
        boolean isItem = sign.group(4) != null;
        return WoolRecolor.toPng(createSign(wood, isItem), 0, isItem ? SIZE : 64, isItem ? SIZE : 32);
    }

    private static int[] createLog(String wood) throws IOException {
        boolean hasSidewaysGrain = wood.endsWith(":mahogany") || wood.endsWith(":palm");
        int[] pixels = recolor(
            "blocks/stripped_%s_log",
            hasSidewaysGrain ? "jungle" : "spruce",
            wood,
            wood.endsWith(":dead") ? 1.9 : 1);
        return addVines(pixels, SIZE, wood);
    }

    private static int[] createLogTop(String wood) throws IOException {
        if (!wood.endsWith(":dead"))
            return addVines(recolor("blocks/stripped_%s_log_top", "spruce", wood, 1), SIZE, wood);

        int[] pixels = readBop(BOP_BLOCKS + "log_dead_heart.png");
        int[] side = createLog(wood);
        int last = SIZE - 1;
        for (int i = 0; i < SIZE; i++) {
            pixels[i] = side[i * SIZE];
            pixels[last * SIZE + i] = side[i * SIZE + last];
        }
        for (int i = 0; i < SIZE; i++) {
            pixels[i * SIZE] = side[i * SIZE];
            pixels[i * SIZE + last] = side[i * SIZE + last];
        }
        return pixels;
    }

    private static int[] createSign(String wood, boolean isItem) throws IOException {
        String path = isItem ? "items/%s_sign" : "entity/signs/%s";
        if (wood.endsWith(":bamboo")) return recolor(path, "bamboo", wood, 1);

        int[] pixels = recolor(path, "spruce", wood, 1);
        // Mojang's sticks still have bark, these are stripped
        int[] log = recolor("blocks/stripped_%s_log", "spruce", wood, 1);
        int width = isItem ? SIZE : 64;
        int stickTop = isItem ? 11 : 16;
        int offset = isItem ? 0 : 1;
        for (int i = stickTop * width; i < pixels.length; i++) {
            if (pixels[i] >>> 24 != 0)
                pixels[i] = log[(i / width + offset) % SIZE * SIZE + (i % width + offset) % SIZE];
        }
        return addVines(pixels, width, wood);
    }

    /** Gives Mojang's texture the color of the wood, and only keeps how light or dark each pixel is. */
    private static int[] recolor(String path, String vanillaWood, String wood, double contrast) throws IOException {
        String original = getPath(String.format(path, vanillaWood));
        int[] pixels = getPixels(LayeredTextures.read(MojangAssets.open(original), original));
        double from = WoolRecolor.toLab(VANILLA.get(vanillaWood))[0];
        double[] to = WoolRecolor.toLab(WOODS.get(wood));
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] >>> 24 == 0) continue;
            double brightness = 1 + (WoolRecolor.toLab(pixels[i])[0] / from - 1) * contrast;
            // Very dark pixels would look too colorful otherwise
            double saturation = Math.min(1, brightness * 2);
            pixels[i] = pixels[i] & 0xFF000000
                | WoolRecolor.toRgb(to[0] * brightness, to[1] * saturation, to[2] * saturation);
        }
        return pixels;
    }

    /** Copies the vines from the sacred oak planks. */
    private static int[] addVines(int[] pixels, int width, String wood) throws IOException {
        if (!wood.endsWith(":sacredoak")) return pixels;

        int[] planks = readBop(BOP_BLOCKS + "plank_sacredoak.png");
        for (int i = 0; i < pixels.length; i++) {
            int plank = planks[i / width % SIZE * SIZE + i % width % SIZE];
            boolean isVine = (plank >> 8 & 255) > (plank >> 16 & 255) + 20;
            if (isVine && pixels[i] >>> 24 != 0) pixels[i] = plank;
        }
        return pixels;
    }

    private static boolean isFlowerStem(String wood) {
        return wood.equals("biomesoplenty:bigflowerstem");
    }

    private static String getFlowerStem(Matcher log) {
        return BOP_BLOCKS + (log.group(3) == null ? "bigflowerstem_side.png" : "bigflowerstem_heart.png");
    }

    /** Not based on a Mojang texture, the stripped one is a lighter version of the regular stem. */
    private static int[] stripFlowerStem(String path) throws IOException {
        int[] pixels = readBop(path);
        for (int i = 0; i < pixels.length; i++) {
            int red = pixels[i] >> 16 & 255;
            int green = pixels[i] >> 8 & 255;
            int blue = pixels[i] & 255;
            int light = 21 + (Math.max(red, Math.max(green, blue)) + Math.min(red, Math.min(green, blue))) / 7;
            pixels[i] = pixels[i] & 0xFF000000 | Math.min(255, red + light) << 16
                | Math.min(255, green + light) << 8
                | Math.min(255, blue + light);
        }
        return pixels;
    }

    private static String getPath(String texture) {
        return "assets/minecraft/textures/" + texture + ".png";
    }

    private static int[] readBop(String path) throws IOException {
        return getPixels(LayeredTextures.read(ModdedWood.class.getResourceAsStream(path), path));
    }

    private static int[] getPixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }
}
