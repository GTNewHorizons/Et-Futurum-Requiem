package ganymedes01.etfuturum.client.subtitle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.sound.SoundEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ganymedes01.etfuturum.compat.CompatDashboard;
import ganymedes01.etfuturum.compat.ModsList;
import ganymedes01.etfuturum.configuration.configs.ConfigFunctions;

public class GuiSubtitles extends Gui {

    /** How long a line stays, in milliseconds. */
    private static final int LIFETIME = 3000;

    public static GuiSubtitles INSTANCE;
    private final Minecraft mc;
    /** From the lowest line to the highest. */
    private final List<Subtitle> subtitles = new ArrayList<>();
    private final Pattern subtitleBlacklistPattern;

    public GuiSubtitles(Minecraft mc) {
        this.mc = mc;
        subtitleBlacklistPattern = Pattern.compile(ConfigFunctions.subtitleBlacklist);
    }

    private static final Pattern MOB_SOUND = Pattern.compile("mob\\.([a-zA-Z]+)\\.([a-zA-Z]+)$");
    private static final Pattern FALL_SOUND = Pattern.compile("game\\.[a-zA-Z]+\\.hurt\\.fall\\.(small|big)");

    private static final HashMap<String, String> ENTITY_SOUND_NAME_TRANSLATION_MAP = new HashMap<>();

    private String smartTranslation(String key) {
        Matcher matcher = MOB_SOUND.matcher(key);
        if (matcher.matches()) {
            String mobId = ENTITY_SOUND_NAME_TRANSLATION_MAP.computeIfAbsent(matcher.group(1), id -> {
                for (String possible : EntityList.stringToClassMapping.keySet()) {
                    if (id.equalsIgnoreCase(possible)) {
                        return possible;
                    }
                }
                return null;
            });
            if (mobId == null) return null;
            String soundType = matcher.group(2);
            String mobKey = "subtitle.mob." + soundType;
            String translated = StatCollector
                .translateToLocalFormatted(mobKey, StatCollector.translateToLocal("entity." + mobId + ".name"));
            if (translated.equals(mobKey)) return null;
            return translated;
        }
        matcher = FALL_SOUND.matcher(key);
        if (matcher.matches()) {
            return StatCollector.translateToLocal("subtitle.fall." + matcher.group(1));
        }
        return null;
    }

    private String getSubtitleText(ISound sound, String name) {
        if (subtitleBlacklistPattern.matcher(name)
            .matches()) return null;
        if (name.startsWith("step.") || name.endsWith(".step")) name = "footsteps";
        if (name.endsWith(".place")) name = "block.placed";
        if (name.contains("\\.dig\\.") || name.endsWith(".break")) name = "block.destroyed";
        String key = "subtitle." + name;
        String translated = I18n.format(key);
        if (translated.equals(key)) {
            translated = smartTranslation(name);
            if (translated != null) return translated;
        } else return translated;
        return key;
    }

    @SubscribeEvent(receiveCanceled = true)
    public void onRender(RenderGameOverlayEvent.Pre e) {
        if (e.type == RenderGameOverlayEvent.ElementType.CHAT)
            renderSubtitles(new ScaledResolution(mc, mc.displayWidth, mc.displayHeight));
    }

    @SubscribeEvent
    public void onPlaySound(SoundEvent.SoundSourceEvent e) {
        String s = getSubtitleText(e.sound, e.name.toLowerCase());
        if (s == null || e.sound.getAttenuationType() == ISound.AttenuationType.NONE) return;
        Vec3 soundVec = Vec3.createVectorHelper(e.sound.getXPosF(), e.sound.getYPosF(), e.sound.getZPosF());
        addSubtitle(s, soundVec);
    }

    public void renderSubtitles(ScaledResolution resolution) {
        removeOldSubtitles();
        if (subtitles.isEmpty()) return;
        boolean dashboard = ModsList.DASHBOARD.isLoaded();
        // False when the player hid the subtitles
        if (dashboard && !CompatDashboard.beginSubtitles()) return;
        drawSubtitles(resolution);
        if (dashboard) CompatDashboard.endSubtitles();
    }

    /** A text that is already shown keeps its line. */
    private void addSubtitle(String text, Vec3 position) {
        removeOldSubtitles();
        Subtitle subtitle = null;
        for (Subtitle shown : subtitles) {
            if (shown.text.equals(text)) subtitle = shown;
        }
        if (subtitle == null) {
            subtitle = new Subtitle(text);
            subtitles.add(subtitle);
        }
        subtitle.position = position;
        subtitle.time = Minecraft.getSystemTime();
    }

    private void removeOldSubtitles() {
        long now = Minecraft.getSystemTime();
        subtitles.removeIf(subtitle -> now - subtitle.time >= LIFETIME);
    }

    private void drawSubtitles(ScaledResolution resolution) {
        FontRenderer font = mc.fontRenderer;
        int width = 0;
        for (Subtitle subtitle : subtitles) {
            width = Math.max(width, font.getStringWidth(subtitle.text));
        }
        width += font.getStringWidth("<") + font.getStringWidth(">") + 2 * font.getStringWidth(" ");

        int right = resolution.getScaledWidth() - 2;
        int left = right - width;
        int y = resolution.getScaledHeight() - 30 - font.FONT_HEIGHT / 2;
        long now = Minecraft.getSystemTime();

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        for (Subtitle subtitle : subtitles) {
            drawRect(left - 1, y - 1, right + 1, y + font.FONT_HEIGHT, 0xCC000000);

            int brightness = 255 - (int) ((255 - 75) * (now - subtitle.time) / LIFETIME);
            int color = 0xFF000000 | brightness << 16 | brightness << 8 | brightness;
            font.drawString(subtitle.text, left + (width - font.getStringWidth(subtitle.text)) / 2, y, color);

            int side = getSide(subtitle.position);
            if (side < 0) font.drawString("<", left, y, color);
            if (side > 0) font.drawString(">", right - font.getStringWidth(">"), y, color);

            y -= font.FONT_HEIGHT + 1;
        }
        GL11.glPopAttrib();
    }

    /** -1 if a sound comes from the left, 1 from the right, 0 if it is in front or on neither side. */
    private int getSide(Vec3 sound) {
        EntityPlayer player = mc.thePlayer;
        // On the client posY is at the eyes
        Vec3 direction = Vec3
            .createVectorHelper(sound.xCoord - player.posX, sound.yCoord - player.posY, sound.zCoord - player.posZ)
            .normalize();
        // Within 60 degrees, whose cosine is 0.5
        if (direction.dotProduct(player.getLookVec()) > 0.5) return 0;

        double yaw = Math.toRadians(player.rotationYaw);
        double toTheRight = -Math.cos(yaw) * direction.xCoord - Math.sin(yaw) * direction.zCoord;
        // Not exactly 0 because of rounding, for example for the player's own steps
        return Math.abs(toTheRight) < 0.01 ? 0 : toTheRight < 0 ? -1 : 1;
    }

    private static class Subtitle {

        private final String text;
        private Vec3 position;
        private long time;

        private Subtitle(String text) {
            this.text = text;
        }
    }
}
