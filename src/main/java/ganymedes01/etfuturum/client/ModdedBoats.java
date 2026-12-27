package ganymedes01.etfuturum.client;

import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.util.ResourceLocation;

import com.google.common.collect.ImmutableMap;

import ganymedes01.etfuturum.core.assets.MojangAssets;

/**
 * Makes the Biomes O' Plenty and Witchery boats out of Mojang's, recolored to match the planks they are made of.
 */
final class ModdedBoats {

    /** Average color of each wood's planks. */
    private static final Map<String, Integer> WOODS = ImmutableMap.<String, Integer>builder()
        .put("biomesoplenty:bamboo", 0xB0BF6B)
        .put("biomesoplenty:cherry", 0x7B2925)
        .put("biomesoplenty:dark", 0x352E37)
        .put("biomesoplenty:ethereal", 0x438366)
        .put("biomesoplenty:fir", 0x8E8169)
        .put("biomesoplenty:hellbark", 0x9F7C56)
        .put("biomesoplenty:jacaranda", 0xAE968C)
        .put("biomesoplenty:magic", 0x4E62A1)
        .put("biomesoplenty:mahogany", 0x9A6662)
        .put("biomesoplenty:mangrove", 0xDED4C5)
        .put("biomesoplenty:palm", 0xA8753C)
        .put("biomesoplenty:pine", 0x93775B)
        .put("biomesoplenty:redwood", 0x85462E)
        .put("biomesoplenty:sacredoak", 0x91834F)
        .put("biomesoplenty:willow", 0x768152)
        .put("witchery:alder", 0x9B554D)
        .put("witchery:hawthorn", 0xAFAAA7)
        .put("witchery:rowan", 0xB59B4E)
        .build();

    /** Same for the vanilla boats to start from. The one with the closest brightness keeps the shading right. */
    private static final Map<String, Integer> VANILLA = ImmutableMap
        .of("birch", 0xC0AF7A, "oak", 0xA3834F, "dark_oak", 0x432B14);
    private static final int BAMBOO = 0xB7A64D;

    private static final Pattern BOAT = Pattern
        .compile("(\\w+):textures/(entity/boat/|items/)(\\w+?)((?:_chest)?_(?:boat|raft))?\\.png");

    private ModdedBoats() {}

    static boolean has(ResourceLocation resLoc) {
        Matcher boat = BOAT.matcher(resLoc.toString());
        return boat.matches() && WOODS.containsKey(getWood(boat))
            && boat.group(2)
                .equals("items/") == (boat.group(4) != null)
            && MojangAssets.has(getSource(boat));
    }

    static InputStream create(ResourceLocation resLoc) throws IOException {
        Matcher boat = BOAT.matcher(resLoc.toString());
        if (!boat.matches()) throw new FileNotFoundException(resLoc.toString());

        String source = getSource(boat);
        BufferedImage original = read(source);
        int width = original.getWidth();
        int height = original.getHeight();
        int[] pixels = original.getRGB(0, 0, width, height, null, 0, width);
        // The chest keeps its color, so only touch the colors that the boat without a chest has too
        Set<Integer> boatColors = source.contains("_chest") ? getColors(read(source.replace("_chest", ""))) : null;

        double[] from = WoolRecolor.toLab(getVanillaColor(boat));
        double[] to = WoolRecolor.toLab(WOODS.get(getWood(boat)));
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] >>> 24 == 0 || boatColors != null && !boatColors.contains(pixels[i])) continue;
            double[] color = WoolRecolor.toLab(pixels[i]);
            pixels[i] = pixels[i] & 0xFF000000 | WoolRecolor.toRgb(
                to[0] + color[0] - from[0],
                to[1] + (color[1] - from[1]) * WoolRecolor.COLOR_CONTRAST,
                to[2] + (color[2] - from[2]) * WoolRecolor.COLOR_CONTRAST);
        }
        return WoolRecolor.toPng(pixels, 0, width, height);
    }

    private static String getWood(Matcher boat) {
        return boat.group(1) + ":" + boat.group(3);
    }

    private static String getSource(Matcher boat) {
        return "assets/minecraft/textures/" + boat.group(2)
            + getVanillaWood(boat)
            + (boat.group(4) == null ? "" : boat.group(4))
            + ".png";
    }

    private static int getVanillaColor(Matcher boat) {
        String wood = getVanillaWood(boat);
        return wood.equals("bamboo") ? BAMBOO : VANILLA.get(wood);
    }

    private static String getVanillaWood(Matcher boat) {
        if (boat.group(3)
            .equals("bamboo")) return "bamboo";

        double brightness = WoolRecolor.toLab(WOODS.get(getWood(boat)))[0];
        String closest = null;
        double distance = Double.MAX_VALUE;
        for (Map.Entry<String, Integer> wood : VANILLA.entrySet()) {
            double difference = Math.abs(WoolRecolor.toLab(wood.getValue())[0] - brightness);
            if (difference < distance) {
                closest = wood.getKey();
                distance = difference;
            }
        }
        return closest;
    }

    private static Set<Integer> getColors(BufferedImage image) {
        Set<Integer> colors = new HashSet<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) colors.add(image.getRGB(x, y));
        }
        return colors;
    }

    private static BufferedImage read(String path) throws IOException {
        return LayeredTextures.read(MojangAssets.open(path), path);
    }
}
