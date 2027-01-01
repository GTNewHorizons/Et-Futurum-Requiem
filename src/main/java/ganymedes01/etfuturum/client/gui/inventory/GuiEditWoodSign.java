package ganymedes01.etfuturum.client.gui.inventory;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.play.client.C12PacketUpdateSign;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ChatAllowedCharacters;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.util.font.FontRendering;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.ducks.ISign;
import ganymedes01.etfuturum.network.SignUpdateMessage;

@SideOnly(Side.CLIENT)
public class GuiEditWoodSign extends GuiScreen {

    // SignUpdateServerHandler refuses anything beyond these
    private static final int MAX_LINE_LENGTH = 90;
    private static final int MAX_VISIBLE_CHARS = 15;
    private static final double MAX_DISTANCE_SQ = 64;

    private static final int BLINK_TICKS = 6;
    private static final float BLOCK_SIZE = 93.75F;
    private static final float BLOCK_FLOOR_Y = 169.92F;

    private final TileEntitySign sign;
    private final boolean front;
    /** The sign's own array, so what is typed shows in the world at once. */
    private final String[] lines;
    private int selectedLine;
    private int ticks;

    public GuiEditWoodSign(TileEntitySign sign, boolean front) {
        this.sign = sign;
        this.front = front;
        this.lines = sign instanceof ISign twoSided ? twoSided.getSignText(front) : sign.signText;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        sign.setEditable(false); // text from the server would overwrite what is typed
        buttonList.add(new GuiButton(0, width / 2 - 100, height / 4 + 120, I18n.format("gui.done")));
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        sign.setEditable(true);
        if (mc.getNetHandler() == null) return;

        int x = sign.xCoord, y = sign.yCoord, z = sign.zCoord;
        if (sign instanceof ISign twoSided) {
            EtFuturum.networkWrapper
                .sendToServer(new SignUpdateMessage(x, y, z, twoSided.getSignText(true), twoSided.getSignText(false)));
        } else {
            mc.getNetHandler()
                .addToSendQueue(new C12PacketUpdateSign(x, y, z, sign.signText));
        }
        sign.getWorldObj()
            .func_147479_m(x, y, z); // redraws the block
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        ticks++;
        // A stand-in for a sign the client doesn't know yet was never in the world, so it doesn't become invalid
        if (sign.isInvalid() || isTooFarAway()) mc.displayGuiScreen(null);
    }

    /** Measured from the feet like on the server. On the client posY is higher. */
    private boolean isTooFarAway() {
        double aboveFeet = mc.thePlayer.posY - mc.thePlayer.boundingBox.minY;
        return mc.thePlayer.getDistanceSq(sign.xCoord + 0.5, sign.yCoord + 0.5 + aboveFeet, sign.zCoord + 0.5)
            > MAX_DISTANCE_SQ;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) mc.displayGuiScreen(null);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        String line = lines[selectedLine];
        switch (keyCode) {
            case Keyboard.KEY_ESCAPE:
                mc.displayGuiScreen(null);
                return;
            case Keyboard.KEY_UP:
                selectedLine = (selectedLine + lines.length - 1) % lines.length;
                return;
            case Keyboard.KEY_DOWN:
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_NUMPADENTER:
                selectedLine = (selectedLine + 1) % lines.length;
                return;
            case Keyboard.KEY_BACK:
                if (!line.isEmpty()) lines[selectedLine] = line.substring(0, line.length() - 1);
                return;
        }

        // Keys have to be handled above: lwjgl3ify stops here for them and sends the character again without a key
        if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && line.length() < MAX_LINE_LENGTH
            && FontRendering.countVisibleChars(line) < MAX_VISIBLE_CHARS) {
            lines[selectedLine] = line + typedChar;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(
            fontRendererObj,
            I18n.format(front ? "sign.edit" : "sign.edit.back"),
            width / 2,
            40,
            0xFFFFFF);
        drawSign(partialTicks);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** Lets the sign's own renderer draw it, turned to the viewer and with the edited side as its front. */
    private void drawSign(float partialTicks) {
        int metadata = sign.blockMetadata;
        int lineBeingEdited = sign.lineBeingEdited;
        String[] signText = sign.signText;

        GL11.glPushMatrix();
        GL11.glTranslatef(width / 2, BLOCK_FLOOR_Y, 50);
        GL11.glScalef(BLOCK_SIZE, -BLOCK_SIZE, BLOCK_SIZE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        try {
            sign.blockMetadata = 0;
            sign.lineBeingEdited = ticks / BLINK_TICKS % 2 == 0 ? selectedLine : -1;
            sign.signText = lines.clone(); // renderers change the lines while they draw
            TileEntityRendererDispatcher.instance.renderTileEntityAt(sign, -0.5, 0, -0.5, partialTicks);
        } finally {
            sign.blockMetadata = metadata;
            sign.lineBeingEdited = lineBeingEdited;
            sign.signText = signText;
            GL11.glPopMatrix();
        }
    }
}
