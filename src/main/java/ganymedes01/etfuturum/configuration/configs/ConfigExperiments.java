package ganymedes01.etfuturum.configuration.configs;

import java.io.File;
import java.util.List;

import com.google.common.collect.Lists;

import ganymedes01.etfuturum.configuration.ConfigBase;
import ganymedes01.etfuturum.lib.Reference;

public class ConfigExperiments extends ConfigBase {

    private static final String catExperiments = "EXPERIMENTAL FEATURES -- TREAD CAREFULLY";
    private static final List<String> enabledFeatures = Lists.newLinkedList();
    public static boolean enableSculk;
    public static boolean enableCrimsonBlocks;
    public static boolean enableWarpedBlocks;
    public static boolean enableMangroveBlocks;
    public static boolean enableMossAzalea;
    public static boolean enableDripstone;
    public static boolean enableLightningRod;

    public ConfigExperiments(File file) {
        super(file);
        setCategoryComment(
            catExperiments,
            """
                Unfinished features. Handle with care! To automatically enable all of these at once, use "-Detfuturum.testing=true" in your program arguments.
                For the safety of people playing any packs that include these features, a chat message will be issued when any of them are enabled.
                These features are not finished, may cause breakages and are subject to receive major changes at any time.
                This can also include breaking changes, and even changed IDs.

                Note that when a config option has no comment at all, not even saying what the default value is, that means the option was removed.
                In that case check the regular configs as it was likely moved there.
                """);

        configCats.add(getCategory(catExperiments));
    }

    @Override
    protected void syncConfigOptions() {
        enableCrimsonBlocks = getBoolean(
            "enableCrimsonBlocks",
            catExperiments,
            false,
            "Enables the crimson nylium, wood, and plants.\nThe nether wart block is still a separate toggle, both this and the wart toggle must be turned off to disable the nether wart block, because crimson trees need the wart blocks.");
        enableWarpedBlocks = getBoolean(
            "enableWarpedBlocks",
            catExperiments,
            false,
            "Enables the warped nylium, wood, and plants.");
        enableMangroveBlocks = getBoolean(
            "enableMangroveBlocks",
            catExperiments,
            false,
            "Enables mangrove wood and all of its wood subtypes, and the roots (+ muddy versions).");
        enableSculk = getBoolean("enableSculk", catExperiments, false, "Enables sculk-related blocks.");
        enableDripstone = getBoolean(
            "enableDripstone",
            catExperiments,
            false,
            "Partially functional. Does not naturally generate.");
        enableMossAzalea = getBoolean(
            "enableMossAzalea",
            catExperiments,
            false,
            "Enables moss and azalea. Currently azalea saplings do not grow.");
        enableLightningRod = getBoolean("enableLightningRod", catExperiments, false, "Completely nonfunctional.");
    }

    @Override
    public boolean getBoolean(String name, String category, boolean defaultValue, String comment) {
        boolean value = super.getBoolean(name, category, defaultValue, comment) || Reference.TESTING;
        if (value) {
            enabledFeatures.add(name);
        }
        return value;
    }

    public static List<String> getEnabledElements() {
        return enabledFeatures;
    }

    public static String buildLoadedExperimentsList(boolean color) {
        StringBuilder elements = new StringBuilder();
        for (int i = 0; i < getEnabledElements().size(); i++) {
            if (color) {
                elements.append("\u00a7e");
            }
            elements.append(getEnabledElements().get(i));
            if (color) {
                elements.append("\u00a7r");
            }
            if (i != getEnabledElements().size() - 1) {
                elements.append(", ");
            }
        }
        return elements.toString();
    }
}
