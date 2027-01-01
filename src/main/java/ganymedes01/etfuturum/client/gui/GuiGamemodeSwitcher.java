package ganymedes01.etfuturum.client.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldSettings.GameType;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import ganymedes01.etfuturum.configuration.configs.ConfigMixins;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.spectator.SpectatorMode;

/** Open while F3 is held. F4 or the mouse picks a gamemode, letting go of F3 switches to it. */
public class GuiGamemodeSwitcher extends GuiScreen {

    private static final ResourceLocation TEXTURE = Utils.getResource("textures/gui/container/gamemode_switcher.png");
    private static final int SLOT_SIZE = 26;
    private static final int SLOT_GAP = 5;

    /** The gamemode before the last switch made here. */
    private static GameType previousMode;

    private final List<GameType> modes = new ArrayList<>();
    private final List<ItemStack> icons = new ArrayList<>();
    private int selected;

    private boolean mouseSeen;
    private int lastMouseX;
    private int lastMouseY;

    public GuiGamemodeSwitcher() {
        addMode(GameType.CREATIVE, new ItemStack(Blocks.grass));
        addMode(GameType.SURVIVAL, new ItemStack(Items.iron_sword));
        addMode(GameType.ADVENTURE, new ItemStack(Items.map));
        if (ConfigMixins.enableSpectatorMode) {
            addMode(SpectatorMode.SPECTATOR_GAMETYPE, new ItemStack(Items.ender_eye));
        }

        GameType current = Minecraft.getMinecraft().playerController.currentGameType;
        GameType start = previousMode;
        if (start == null || start == current) {
            start = current == GameType.CREATIVE ? GameType.SURVIVAL : GameType.CREATIVE;
        }
        selected = modes.indexOf(start);
    }

    private void addMode(GameType mode, ItemStack icon) {
        modes.add(mode);
        icons.add(icon);
    }

    /** Also called when the window is resized. */
    @Override
    public void initGui() {
        mouseSeen = false;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    /** Asks for the key itself: it can be let go before this screen gets any key events. */
    @Override
    public void updateScreen() {
        if (!Keyboard.isKeyDown(Keyboard.KEY_F3)) {
            switchMode();
            mc.displayGuiScreen(null);
        }
    }

    private void switchMode() {
        GameType current = mc.playerController.currentGameType;
        GameType mode = modes.get(selected);
        if (mode != current) {
            previousMode = current;
            mc.thePlayer.sendChatMessage("/gamemode " + mode.getID());
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_F4) selected = (selected + 1) % modes.size();
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        int centerX = width / 2;
        int centerY = height / 2;
        int left = centerX - (modes.size() * (SLOT_SIZE + SLOT_GAP) - SLOT_GAP) / 2;
        int top = centerY - 31;
        selectWithMouse(mouseX, mouseY, left, top);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(TEXTURE);
        drawTexture(centerX - 62, centerY - 58, 0, 0, 125, 75);
        for (int i = 0; i < modes.size(); i++) {
            int x = left + i * (SLOT_SIZE + SLOT_GAP);
            drawTexture(x, top, 0, 75, SLOT_SIZE, SLOT_SIZE);
            if (i == selected) drawTexture(x, top, SLOT_SIZE, 75, SLOT_SIZE, SLOT_SIZE);
        }

        drawIcons(left + 5, top + 5);

        String name = I18n.format(
            "gameMode." + modes.get(selected)
                .getName());
        String key = EnumChatFormatting.AQUA + I18n.format("debug.gamemodes.press_f4") + EnumChatFormatting.RESET;
        drawCenteredString(fontRendererObj, name, centerX, centerY - 51, 0xFFFFFF);
        drawCenteredString(
            fontRendererObj,
            I18n.format("debug.gamemodes.select_next", key),
            centerX,
            centerY + 5,
            0xFFFFFF);
    }

    /** Only while the mouse moves, so that it does not undo F4. */
    private void selectWithMouse(int mouseX, int mouseY, int left, int top) {
        boolean moved = mouseSeen && (mouseX != lastMouseX || mouseY != lastMouseY);
        mouseSeen = true;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (!moved || mouseX < left || mouseY < top || mouseY >= top + SLOT_SIZE) return;

        int slot = (mouseX - left) / (SLOT_SIZE + SLOT_GAP);
        boolean inGap = (mouseX - left) % (SLOT_SIZE + SLOT_GAP) >= SLOT_SIZE;
        if (slot < modes.size() && !inGap) selected = slot;
    }

    private void drawIcons(int x, int y) {
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.enableGUIStandardItemLighting();
        for (ItemStack icon : icons) {
            itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), icon, x, y);
            x += SLOT_SIZE + SLOT_GAP;
        }
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_BLEND);
    }

    private static void drawTexture(int x, int y, int u, int v, int width, int height) {
        func_146110_a(x, y, u, v, width, height, 128, 128);
    }
}
