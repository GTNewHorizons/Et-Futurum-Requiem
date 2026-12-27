package ganymedes01.etfuturum.client;

import com.google.common.collect.ImmutableMap;
import ganymedes01.etfuturum.configuration.configs.ConfigFunctions;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Recolors Mojang's concrete and shulker textures to match the 1.7.10 wool, whose colors differ from the ones newer blocks use.
 */
final class WoolRecolor {

	/** Average color of each 1.7.10 wool texture. */
	private static final Map<String, Integer> WOOL = ImmutableMap.<String, Integer>builder()
			.put("white", 0xDEDEDE).put("orange", 0xDB7D3F).put("magenta", 0xB451BD).put("light_blue", 0x6B8AC9)
			.put("yellow", 0xB1A627).put("lime", 0x42AE39).put("pink", 0xD08499).put("gray", 0x404040)
			.put("light_gray", 0x9BA1A1).put("cyan", 0x2F6F89).put("purple", 0x7F3EB6).put("blue", 0x2E398E)
			.put("brown", 0x4F331F).put("green", 0x35471B).put("red", 0x973431).put("black", 0x1A1616).build();

	private static final Pattern BLOCK = Pattern.compile("textures/blocks/(\\w+)_(concrete|concrete_powder|shulker_box)\\.png");
	private static final Pattern SHULKER = Pattern.compile("textures/entity/shulker/shulker_(\\w+)\\.png");

	/** Below this row, the shulker model's texture is the creature inside, which is not dyed. */
	private static final int SHELL_HEIGHT = 52;
	/** How much of the hue variation between pixels to keep, as the originals are more saturated. */
	private static final double COLOR_CONTRAST = 0.5;

	private WoolRecolor() {}

	static InputStream apply(String path, InputStream in) throws IOException {
		Matcher block = BLOCK.matcher(path);
		if (block.matches()) {
			return isEnabled(block.group(2)) ? recolor(in, WOOL.get(block.group(1)), false) : in;
		}
		Matcher shulker = SHULKER.matcher(path);
		if (shulker.matches() && ConfigFunctions.woolColoredShulkerBoxes) {
			return recolor(in, WOOL.get(shulker.group(1)), true);
		}
		return in;
	}

	private static boolean isEnabled(String type) {
		switch (type) {
			case "concrete":
				return ConfigFunctions.woolColoredConcrete;
			case "concrete_powder":
				return ConfigFunctions.woolColoredConcretePowder;
			default:
				return ConfigFunctions.woolColoredShulkerBoxes;
		}
	}

	private static InputStream recolor(InputStream in, Integer wool, boolean isShulkerModel) throws IOException {
		if (wool == null) return in;

		BufferedImage original;
		try {
			original = ImageIO.read(in);
		} finally {
			in.close();
		}
		int width = original.getWidth();
		int height = original.getHeight();
		int[] pixels = original.getRGB(0, 0, width, height, null, 0, width);
		// The model is matched by the top of its shell, which is also the block's icon, so both end up the same color
		int minX = isShulkerModel ? 16 : 0;
		int maxX = isShulkerModel ? 32 : width;
		int maxY = isShulkerModel ? 16 : height;

		shiftAverage(pixels, width, isShulkerModel ? SHELL_HEIGHT : height, minX, maxX, maxY, wool);

		BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		result.setRGB(0, 0, width, height, pixels, 0, width);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(result, "png", out);
		return new ByteArrayInputStream(out.toByteArray());
	}

	/** Moves all pixels above the given height so that the average color of the reference area becomes the wanted one. */
	private static void shiftAverage(int[] pixels, int width, int height, int minX, int maxX, int maxY, int wanted) {
		double[][] colors = new double[width * height][];
		for (int i = 0; i < colors.length; i++) {
			if (pixels[i] >>> 24 != 0) {
				colors[i] = toLab(pixels[i] >> 16 & 255, pixels[i] >> 8 & 255, pixels[i] & 255);
			}
		}

		double[] center = new double[3];
		int count = 0;
		for (int y = 0; y < maxY; y++) {
			for (int x = minX; x < maxX; x++) {
				double[] color = colors[y * width + x];
				if (color == null) continue;
				for (int c = 0; c < 3; c++) center[c] += color[c];
				count++;
			}
		}
		for (int c = 0; c < 3; c++) center[c] /= count;

		double[] target = toLab(wanted >> 16 & 255, wanted >> 8 & 255, wanted & 255);
		double[] goal = target.clone();
		// Colors that don't fit in RGB get clamped, which moves the average, so correct it a few times
		for (int round = 0; round < 4; round++) {
			for (int i = 0; i < colors.length; i++) {
				if (colors[i] == null) continue;
				pixels[i] = pixels[i] & 0xFF000000 | toRgb(goal[0] + colors[i][0] - center[0],
						goal[1] + (colors[i][1] - center[1]) * COLOR_CONTRAST,
						goal[2] + (colors[i][2] - center[2]) * COLOR_CONTRAST);
			}
			double red = 0;
			double green = 0;
			double blue = 0;
			for (int y = 0; y < maxY; y++) {
				for (int x = minX; x < maxX; x++) {
					int i = y * width + x;
					if (colors[i] == null) continue;
					red += pixels[i] >> 16 & 255;
					green += pixels[i] >> 8 & 255;
					blue += pixels[i] & 255;
				}
			}
			double[] average = toLab(red / count, green / count, blue / count);
			for (int c = 0; c < 3; c++) goal[c] += target[c] - average[c];
		}
	}

	/** CIE L*a*b*, where equal distances look equally different. */
	private static double[] toLab(double red, double green, double blue) {
		double r = toLinear(red);
		double g = toLinear(green);
		double b = toLinear(blue);
		double x = labCurve((r * 0.4124 + g * 0.3576 + b * 0.1805) / 0.95047);
		double y = labCurve(r * 0.2126 + g * 0.7152 + b * 0.0722);
		double z = labCurve((r * 0.0193 + g * 0.1192 + b * 0.9505) / 1.08883);
		return new double[]{116 * y - 16, 500 * (x - y), 200 * (y - z)};
	}

	private static int toRgb(double l, double a, double b) {
		double fy = (l + 16) / 116;
		double x = inverseLabCurve(fy + a / 500) * 0.95047;
		double y = inverseLabCurve(fy);
		double z = inverseLabCurve(fy - b / 200) * 1.08883;
		return toSrgb(x * 3.2406 - y * 1.5372 - z * 0.4986) << 16
				| toSrgb(-x * 0.9689 + y * 1.8758 + z * 0.0415) << 8
				| toSrgb(x * 0.0557 - y * 0.204 + z * 1.057);
	}

	private static double labCurve(double value) {
		return value > 0.008856 ? Math.cbrt(value) : 7.787 * value + 16 / 116D;
	}

	private static double inverseLabCurve(double value) {
		double cubed = value * value * value;
		return cubed > 0.008856 ? cubed : (value - 16 / 116D) / 7.787;
	}

	private static double toLinear(double channel) {
		double value = channel / 255;
		return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
	}

	private static int toSrgb(double value) {
		double channel = value <= 0.0031308 ? 12.92 * value : 1.055 * Math.pow(value, 1 / 2.4) - 0.055;
		return (int) Math.max(0, Math.min(255, Math.round(channel * 255)));
	}
}
