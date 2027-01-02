package ganymedes01.etfuturum.client.gui.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.model.ModelBook;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnchantmentNameParts;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.api.EnchantingFuelRegistry;
import ganymedes01.etfuturum.inventory.ContainerEnchantment;
import ganymedes01.etfuturum.lib.Reference;

@SideOnly(Side.CLIENT)
public class GuiEnchantment extends GuiContainer {

    private static final String BACKGROUND = "textures/gui/container/enchanting_table.png";
    private static final ResourceLocation WITH_FUEL = new ResourceLocation(Reference.MOD_ID, BACKGROUND);
    private static final ResourceLocation WITHOUT_FUEL = new ResourceLocation(BACKGROUND);
    private static final ResourceLocation BOOK = new ResourceLocation("textures/entity/enchanting_table_book.png");
    private static final ModelBook BOOK_MODEL = new ModelBook();

    private static final int ROWS = 3;
    private static final int ROW_X = 60;
    private static final int ROW_Y = 14;
    private static final int ROW_WIDTH = 108;
    private static final int ROW_HEIGHT = 19;

    private final ContainerEnchantment container;
    private final String title;
    private final List<ItemStack> fuels = new ArrayList<>();
    private final long openedAt = Minecraft.getSystemTime();

    private final Random rand = new Random();
    private ItemStack lastItem;
    private float open, lastOpen;
    /** Counted in pages, the book turns towards the wanted one. */
    private float page, lastPage;
    private int wantedPage;

    public GuiEnchantment(InventoryPlayer playerInventory, World world, String title) {
        super(new ContainerEnchantment(playerInventory, world, 0, 0, 0));
        this.container = (ContainerEnchantment) inventorySlots;
        this.title = title;
        for (ItemStack fuel : EnchantingFuelRegistry.getFuels()
            .keySet()) {
            boolean anyDamage = fuel.getItemDamage() == OreDictionary.WILDCARD_VALUE;
            ItemStack shown = new ItemStack(fuel.getItem(), 1, anyDamage ? 0 : fuel.getItemDamage());
            fuels.add(isLapis(shown) ? 0 : fuels.size(), shown);
        }
    }

    private static boolean isLapis(ItemStack stack) {
        return stack.getItem() == Items.dye && stack.getItemDamage() == 4;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();

        ItemStack item = container.getSlot(0)
            .getStack();
        if (!ItemStack.areItemStacksEqual(item, lastItem)) {
            lastItem = item;
            int pages = 1 + rand.nextInt(3);
            wantedPage = Math.round(page) + (rand.nextBoolean() ? pages : -pages);
        }
        lastPage = page;
        page += MathHelper.clamp_float((wantedPage - page) / 3, -0.2F, 0.2F);

        boolean hasOffer = false;
        for (int cost : container.enchantLevels) hasOffer |= cost > 0;
        lastOpen = open;
        open = MathHelper.clamp_float(open + (hasOffer ? 0.2F : -0.2F), 0, 1);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        int row = getRowAt(mouseX, mouseY);
        if (row >= 0 && container.enchantItem(mc.thePlayer, row)) {
            mc.playerController.sendEnchantPacket(container.windowId, row);
        }
    }

    /** Returns -1 for none. */
    private int getRowAt(int mouseX, int mouseY) {
        int x = mouseX - guiLeft - ROW_X;
        int y = mouseY - guiTop - ROW_Y;
        return x >= 0 && x < ROW_WIDTH && y >= 0 && y < ROWS * ROW_HEIGHT ? y / ROW_HEIGHT : -1;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        int row = getRowAt(mouseX, mouseY);
        int hintId = row < 0 ? -1 : container.enchantmentIds[row];
        Enchantment hint = hintId < 0 ? null : Enchantment.enchantmentsList[hintId];
        if (hint != null) drawHoveringText(getTooltip(row, hint), mouseX, mouseY, fontRendererObj);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(title == null ? I18n.format("container.enchant") : title, 12, 5, 0x404040);
        fontRendererObj.drawString(I18n.format("container.inventory"), 8, 72, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1, 1, 1, 1);
        bindBackground();
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
        drawBook(partialTicks);

        EnchantmentNameParts.instance.reseedRandomGenerator(container.enchantmentSeed);
        int hoveredRow = getRowAt(mouseX, mouseY);
        for (int row = 0; row < ROWS; row++) {
            drawRow(row, EnchantmentNameParts.instance.generateNewRandomName(), row == hoveredRow);
        }
    }

    private void bindBackground() {
        mc.getTextureManager()
            .bindTexture(container.noFuel ? WITHOUT_FUEL : WITH_FUEL);
    }

    private void drawRow(int row, String name, boolean hovered) {
        int x = guiLeft + ROW_X;
        int y = guiTop + ROW_Y + row * ROW_HEIGHT;
        int cost = container.enchantLevels[row];
        boolean usable = container.isUsable(mc.thePlayer, row);

        GL11.glColor4f(1, 1, 1, 1);
        bindBackground();
        drawTexturedModalRect(x, y, 0, !usable ? 185 : hovered ? 204 : 166, ROW_WIDTH, ROW_HEIGHT);
        if (cost == 0) return;
        drawTexturedModalRect(x + 1, y + 1, 16 * row, usable ? 223 : 239, 16, 16);

        String costText = Integer.toString(cost);
        int costWidth = fontRendererObj.getStringWidth(costText);
        int nameColor = !usable ? 0x342F25 : hovered ? 0xFFFF80 : 0x685E4A;
        List<String> lines = mc.standardGalacticFontRenderer.listFormattedStringToWidth(name, 86 - costWidth);
        for (int line = 0; line < Math.min(lines.size(), 2); line++) {
            int lineY = y + 2 + line * mc.standardGalacticFontRenderer.FONT_HEIGHT;
            mc.standardGalacticFontRenderer.drawString(lines.get(line), x + 20, lineY, nameColor);
        }
        fontRendererObj.drawStringWithShadow(costText, x + 106 - costWidth, y + 9, usable ? 0x80FF20 : 0x407F10);
    }

    /** Closed, the cover with the ornament faces the viewer. Opening, the book turns to show its pages. */
    private void drawBook(float partialTicks) {
        float opened = lastOpen + (open - lastOpen) * partialTicks;
        float shownPage = lastPage + (page - lastPage) * partialTicks;

        // Before the book is turned, or the lights would turn with it
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glPushMatrix();
        GL11.glTranslatef(guiLeft + 33, guiTop + 29, 50);
        GL11.glScalef(41, -41, 41);
        GL11.glRotatef(-20, 1, 0, 0);
        GL11.glTranslatef((opened - 1) * 3 / 16, 0, 0);
        GL11.glRotatef(-90 * opened, 0, 1, 0);

        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        mc.getTextureManager()
            .bindTexture(BOOK);
        BOOK_MODEL.render(null, 0, getPageTurn(shownPage + 0.25F), getPageTurn(shownPage + 0.75F), opened, 0, 1 / 16F);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.disableStandardItemLighting();
        GL11.glPopMatrix();
    }

    /** From 0 to 1 how far a loose page is turned over. It rests at both ends for a moment. */
    private static float getPageTurn(float page) {
        float part = page - MathHelper.floor_float(page);
        return MathHelper.clamp_float(part * 1.5F - 0.25F, 0, 1);
    }

    private List<String> getTooltip(int row, Enchantment hint) {
        List<String> lines = new ArrayList<>();
        String hintText = I18n
            .format("container.enchant.clue", hint.getTranslatedName(container.enchantmentClueLevels[row]));
        lines.add("" + EnumChatFormatting.WHITE + EnumChatFormatting.ITALIC + hintText);
        if (mc.thePlayer.capabilities.isCreativeMode) return lines;

        lines.add("");
        int cost = container.enchantLevels[row];
        if (mc.thePlayer.experienceLevel < cost) {
            lines.add(EnumChatFormatting.RED + I18n.format("container.enchant.level.required") + ": " + cost);
            return lines;
        }
        if (!container.noFuel) {
            EnumChatFormatting color = container.hasFuelFor(row) ? EnumChatFormatting.GRAY : EnumChatFormatting.RED;
            lines.add(color + getFuelText(row + 1));
        }
        lines.add(EnumChatFormatting.GRAY + formatCount("container.enchant.level", row + 1));
        return lines;
    }

    private String getFuelText(int count) {
        long turn = (Minecraft.getSystemTime() - openedAt) / 2000;
        ItemStack fuel = fuels.get((int) (turn % fuels.size()));
        return isLapis(fuel) ? formatCount("container.enchant.lapis", count) : count + " " + fuel.getDisplayName();
    }

    private static String formatCount(String key, int count) {
        return count == 1 ? I18n.format(key + ".one") : I18n.format(key + ".many", count);
    }
}
