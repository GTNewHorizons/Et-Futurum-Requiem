package ganymedes01.etfuturum.client.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.client.config.GuiCheckBox;

/**
 * Shown before the main menu when the old config file still exists.
 */
public class GuiConfigWarning extends GuiScreen {

    private static final int QUIT = 0;
    private static final int CONTINUE = 1;
    private static final int DISMISS = 2;

    private static final int LINE_HEIGHT = 10;
    private static final int BUTTON_WIDTH = 128;

    private final GuiScreen next;
    private final Configuration oldConfig;
    private final List<String> lines = new ArrayList<>();
    private int top;
    private GuiCheckBox dismiss;

    public GuiConfigWarning(GuiScreen next, Configuration oldConfig) {
        this.next = next;
        this.oldConfig = oldConfig;
    }

    @Override
    public void initGui() {
        lines.clear();
        for (String text : new String[] { "gui.warn.configSplit1", "gui.warn.configSplit2" }) {
            lines.add("");
            lines.addAll(fontRendererObj.listFormattedStringToWidth(I18n.format(text), width - 20));
        }

        // Title, lines, check box and buttons, with a gap before the last two
        int textHeight = (1 + lines.size()) * LINE_HEIGHT;
        top = Math.max(5, (height - textHeight - 10 - 11 - 10 - 20) / 2);
        int y = top + textHeight + 10;

        // This also runs when the window changes its size
        boolean ticked = dismiss != null && dismiss.isChecked();
        dismiss = new GuiCheckBox(DISMISS, 0, y, EnumChatFormatting.ITALIC + I18n.format("gui.warn.dismiss"), ticked);
        dismiss.xPosition = (width - dismiss.width) / 2;
        y += 11 + 10;

        buttonList.clear();
        buttonList.add(dismiss);
        buttonList
            .add(new GuiButton(QUIT, width / 2 - 4 - BUTTON_WIDTH, y, BUTTON_WIDTH, 20, I18n.format("menu.quit")));
        buttonList.add(
            new GuiButton(
                CONTINUE,
                width / 2 + 4,
                y,
                BUTTON_WIDTH,
                20,
                EnumChatFormatting.RED + I18n.format("gui.warn.continue")));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int y = top;
        drawCenteredString(
            fontRendererObj,
            EnumChatFormatting.BOLD + I18n.format("gui.warn.notice"),
            width / 2,
            y,
            0xDDD605);
        for (String line : lines) {
            y += LINE_HEIGHT;
            drawCenteredString(fontRendererObj, line, width / 2, y, 0xFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        // The game does not close its screen when it quits, so save after every click
        saveChoice();
        if (button.id == QUIT) {
            mc.shutdown();
        } else if (button.id == CONTINUE) {
            mc.displayGuiScreen(next);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) { // Esc
            mc.displayGuiScreen(next);
        }
    }

    @Override
    public void onGuiClosed() {
        saveChoice();
    }

    private void saveChoice() {
        oldConfig.getCategory("warned")
            .get("configWarningShown")
            .set(dismiss.isChecked());
        oldConfig.save();
    }
}
