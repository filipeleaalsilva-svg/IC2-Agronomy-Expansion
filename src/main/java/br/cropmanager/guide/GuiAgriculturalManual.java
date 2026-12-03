package br.cropmanager.guide;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.cropmanager.CropManager;
import br.cropmanager.FarmGuiStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

@SideOnly(Side.CLIENT)
public final class GuiAgriculturalManual extends GuiScreen {
    private static final ResourceLocation PORTABLE_LINK = new ResourceLocation(CropManager.ID, "portable_database_link");

    private final List<Page> history = new ArrayList<>();
    private int historyIndex;
    private int recipeIndex;
    private int scroll;
    private int maxScroll;
    private int left;
    private int top;
    private float zoom;
    private GuiTextField search;
    private final ItemStack[] ingredients = new ItemStack[9];
    private ItemStack output = ItemStack.EMPTY;
    private List<IRecipe> recipes = Collections.emptyList();
    private List<ManualEntry> results = Collections.emptyList();

    public GuiAgriculturalManual() {
        history.add(Page.home());
    }

    @Override public void initGui() {
        zoom = Math.min(1, Math.min((width - 8f) / ManualLayout.BOOK_WIDTH, (height - 8f) / ManualLayout.BOOK_HEIGHT));
        left = Math.round((width - ManualLayout.BOOK_WIDTH * zoom) / 2);
        top = Math.round((height - ManualLayout.BOOK_HEIGHT * zoom) / 2);
        search = new GuiTextField(0, fontRenderer, 158, 136, 100, 10);
        search.setEnableBackgroundDrawing(false);
        search.setTextColor(inkColor());
        search.setMaxStringLength(64);
        search.setText(page().query == null ? "" : page().query);
        syncSearchBounds();
        Keyboard.enableRepeatEvents(true);
    }

    @Override public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override public boolean doesGuiPauseGame() {
        return false;
    }

    @Override public void updateScreen() {
        search.updateCursorCounter();
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int x = localX(mouseX);
        int y = localY(mouseY);
        search.setTextColor(inkColor());
        syncSearchBounds();

        GlStateManager.pushMatrix();
        GlStateManager.translate(left, top, 0);
        GlStateManager.scale(zoom, zoom, 1);
        texture(0, 0, 0, 0, ManualLayout.BOOK_WIDTH, ManualLayout.BOOK_HEIGHT);
        if (page().entry == null) {
            drawIndex(x, y);
        } else {
            drawEntry(page().entry, x, y);
        }
        GlStateManager.popMatrix();

        drawTooltips(x, y, mouseX, mouseY);
    }

    private void drawTooltips(int x, int y, int mouseX, int mouseY) {
        ItemStack stack = stackAt(x, y);
        if (ManualLayout.isSafeDisplayStack(stack)) {
            renderToolTip(stack, mouseX, mouseY);
            return;
        }
        if (isHome()) {
            int catIndex = ManualLayout.homeCategoryAt(x, y, ManualRegistry.getCategories().size());
            if (catIndex >= 0) {
                drawHoveringText(I18n.format(ManualRegistry.getCategories().get(catIndex).getTitleKey()), mouseX, mouseY);
            } else if (history.size() > 1 && inside(x, y, 14, 154, 20, 13)) {
                drawHoveringText(tr("back"), mouseX, mouseY);
            } else if (history.size() > 1 && inside(x, y, 38, 154, 20, 13)) {
                drawHoveringText(tr("forward"), mouseX, mouseY);
            }
            return;
        }
        if (inside(x, y, 63, 12, 18, 13)) {
            drawHoveringText(tr("back"), mouseX, mouseY);
        } else if (inside(x, y, 84, 12, 18, 13)) {
            drawHoveringText(tr("forward"), mouseX, mouseY);
        }
    }

    private void drawIndex(int x, int y) {
        Page current = page();
        if (isHome()) {
            drawHome(x, y);
            return;
        }
        drawTopNav(x, y);
        drawSearchBox(x, y, 156, 13, 114);
        String heading = current.category == null ? tr("search") : I18n.format(current.category.getTitleKey());
        centeredLabel(heading, ManualLayout.LEFT_PAGE_X, 30, ManualLayout.PAGE_WIDTH, accentColor());
        divider(16, 41);
        divider(156, 41);

        List<ManualEntry> entries = entries(current);
        if (entries.isEmpty()) {
            drawWrapped(tr("no_results"), ManualLayout.LEFT_PAGE_X, ManualLayout.LIST_Y + 4,
                    ManualLayout.PAGE_WIDTH, 0, 3, mutedColor());
            maxScroll = 0;
            return;
        }
        int pageSize = 2 * ManualLayout.ROWS_PER_PAGE;
        maxScroll = ManualLayout.pageCount(entries.size(), pageSize) - 1;
        scroll = ManualLayout.clampPage(scroll, entries.size(), pageSize);
        int start = ManualLayout.pageStart(scroll, pageSize);
        for (int i = 0; i < pageSize && start + i < entries.size(); i++) {
            ManualEntry entry = entries.get(start + i);
            int colX = i < ManualLayout.ROWS_PER_PAGE ? ManualLayout.LEFT_PAGE_X : ManualLayout.RIGHT_PAGE_X;
            int rowY = ManualLayout.LIST_Y + (i % ManualLayout.ROWS_PER_PAGE) * ManualLayout.LIST_ROW_H;
            if (inside(x, y, colX, rowY, ManualLayout.PAGE_WIDTH, ManualLayout.LIST_ROW_H)) {
                drawRect(colX, rowY, colX + ManualLayout.PAGE_WIDTH, rowY + ManualLayout.LIST_ROW_H, hoverBg());
            }
            drawMiniItem(entry.getDisplayStack(), colX + 2, rowY + 1);
            label(I18n.format(entry.getTitleKey()), colX + 17, rowY + 3, ManualLayout.PAGE_WIDTH - 19, inkColor());
        }
        if (maxScroll > 0) {
            drawPager(156, 154, 118, scroll, maxScroll, x, y);
        }
    }

    private void drawHome(int x, int y) {
        // Left page: title ribbon + introduction filling the page
        texture(-4, 14, 0, 200, 142, 28);
        centeredLabel("Crop Manager", 4, 18, 122, 0xFFF5D36A);
        centeredLabel(tr("subtitle"), 4, 29, 122, 0xFFE2C887);
        drawWrapped(tr("index_help"), ManualLayout.LEFT_PAGE_X, 50, ManualLayout.PAGE_WIDTH, 0, 10, inkColor());
        if (history.size() > 1) {
            button(14, 154, 20, "<", historyIndex > 0, x, y);
            button(38, 154, 20, ">", historyIndex + 1 < history.size(), x, y);
        }

        // Right page: "Categories" heading between dividers + 3x2 icon grid + search box
        centeredLabel(tr("contents"), ManualLayout.RIGHT_PAGE_X, 16, ManualLayout.PAGE_WIDTH, accentColor());
        divider(156, 28);
        List<ManualCategory> categories = ManualRegistry.getCategories();
        int hovered = ManualLayout.homeCategoryAt(x, y, categories.size());
        for (int i = 0; i < categories.size(); i++) {
            int col = i % ManualLayout.CAT_COLS;
            int row = i / ManualLayout.CAT_COLS;
            int cellX = ManualLayout.CAT_GRID_X + col * ManualLayout.CAT_CELL_W;
            int cellY = ManualLayout.CAT_GRID_Y + row * ManualLayout.CAT_CELL_H;
            if (i == hovered) {
                drawRect(cellX + 2, cellY + 2, cellX + ManualLayout.CAT_CELL_W - 2,
                        cellY + ManualLayout.CAT_CELL_H - 2, hoverBg());
            }
            drawItem(categories.get(i).getIcon(), cellX + 10, cellY + 9);
        }
        divider(156, 118);
        drawSearchBox(x, y, 158, 134, 114);
        maxScroll = 0;
    }

    private void drawEntry(ManualEntry entry, int x, int y) {
        // Left page: compact nav + item header + divider + crafting recipe
        drawTopNav(x, y);
        drawItem(entry.getDisplayStack(), ManualLayout.LEFT_PAGE_X, 32);
        drawWrapped(I18n.format(entry.getTitleKey()), ManualLayout.LEFT_PAGE_X + 20, 32,
                ManualLayout.PAGE_WIDTH - 20, 0, 2, accentColor());
        divider(16, 54);

        Arrays.fill(ingredients, ItemStack.EMPTY);
        output = ItemStack.EMPTY;
        if (recipes.isEmpty()) {
            drawWrapped(tr("no_recipe"), ManualLayout.LEFT_PAGE_X + 4, 78,
                    ManualLayout.PAGE_WIDTH - 8, 0, 4, mutedColor());
        } else {
            IRecipe recipe = recipes.get(recipeIndex);
            if (recipes.size() > 1) {
                centeredLabel(tr("recipe_index", recipeIndex + 1, recipes.size()),
                        ManualLayout.LEFT_PAGE_X, 63, ManualLayout.PAGE_WIDTH, mutedColor());
            }
            if (PORTABLE_LINK.equals(recipe.getRegistryName())) {
                drawWrapped(tr("portable_link"), ManualLayout.LEFT_PAGE_X + 2, 70,
                        ManualLayout.PAGE_WIDTH - 4, 0, 8, inkColor());
            } else if (!recipe.isDynamic()) {
                drawRecipe(recipe);
            } else {
                drawWrapped(tr("no_recipe"), ManualLayout.LEFT_PAGE_X + 4, 78,
                        ManualLayout.PAGE_WIDTH - 8, 0, 4, mutedColor());
            }
            if (recipes.size() > 1) {
                button(16, 154, 20, "<", recipeIndex > 0, x, y);
                button(114, 154, 20, ">", recipeIndex + 1 < recipes.size(), x, y);
            }
        }

        // Right page: full-page readable text with clean page-by-page navigation
        String description = I18n.format(entry.getDescKey()) + "\n\n" + I18n.format(entry.getInfoKey());
        List<String> lines = fontRenderer.listFormattedStringToWidth(description, ManualLayout.ENTRY_TEXT_W);
        maxScroll = ManualLayout.pageCount(lines.size(), ManualLayout.ENTRY_TEXT_LINES) - 1;
        scroll = ManualLayout.clampPage(scroll, lines.size(), ManualLayout.ENTRY_TEXT_LINES);
        int startLine = ManualLayout.pageStart(scroll, ManualLayout.ENTRY_TEXT_LINES);
        drawLines(lines, ManualLayout.ENTRY_TEXT_X, ManualLayout.ENTRY_TEXT_Y,
                startLine, ManualLayout.ENTRY_TEXT_LINES, inkColor());
        if (maxScroll > 0) {
            drawPager(156, 154, 118, scroll, maxScroll, x, y);
        }
    }

    private void drawRecipe(IRecipe recipe) {
        texture(ManualLayout.GRID_X, ManualLayout.GRID_Y, 300, 0, 114, 54);
        int variant = (int) (Minecraft.getSystemTime() / 1200 % Integer.MAX_VALUE);
        int recipeWidth = recipe instanceof IShapedRecipe ? ((IShapedRecipe) recipe).getRecipeWidth() : 3;
        if (recipeWidth >= 1 && recipeWidth <= 3) {
            List<Ingredient> input = recipe.getIngredients();
            for (int i = 0; i < input.size() && i / recipeWidth < 3; i++) {
                ItemStack stack = ManualLayout.pickSafeDisplayStack(input.get(i).getMatchingStacks(), variant);
                if (stack.isEmpty()) continue;
                int col = i % recipeWidth;
                int row = i / recipeWidth;
                ingredients[row * 3 + col] = stack;
                drawItem(stack, ManualLayout.GRID_X + 1 + col * 18, ManualLayout.GRID_Y + 1 + row * 18);
            }
        }
        ItemStack rawOutput = recipe.getRecipeOutput();
        output = ManualLayout.isSafeDisplayStack(rawOutput) ? rawOutput : ItemStack.EMPTY;
        drawItem(output, ManualLayout.OUTPUT_X + 5, ManualLayout.GRID_Y + 19);
        if (!(recipe instanceof IShapedRecipe)) {
            centeredLabel(tr("shapeless"), ManualLayout.LEFT_PAGE_X, 136, ManualLayout.PAGE_WIDTH, mutedColor());
        }
    }

    private void drawTopNav(int x, int y) {
        button(14, 12, 46, tr("home"), true, x, y);
        button(63, 12, 18, "<", historyIndex > 0, x, y);
        button(84, 12, 18, ">", historyIndex + 1 < history.size(), x, y);
    }

    private void drawSearchBox(int x, int y, int bx, int by, int bw) {
        drawRect(bx, by, bx + bw, by + 13, searchBorder());
        drawRect(bx + 1, by + 1, bx + bw - 1, by + 12, searchBg());
        search.drawTextBox();
        if (!search.isFocused() && search.getText().isEmpty()) {
            label(tr("search"), bx + 4, by + 3, bw - 8, mutedColor());
        } else if (!search.getText().isEmpty()) {
            boolean hoverClear = inside(x, y, bx + bw - 11, by + 1, 10, 11);
            label("x", bx + bw - 8, by + 2, 8, hoverClear ? accentColor() : mutedColor());
        }
    }

    private void drawPager(int x, int y, int w, int current, int max, int mouseX, int mouseY) {
        button(x, y, 20, "<", current > 0, mouseX, mouseY);
        centeredLabel(tr("recipe_index", current + 1, max + 1), x + 22, y + 3, w - 44, mutedColor());
        button(x + w - 20, y, 20, ">", current < max, mouseX, mouseY);
    }

    private void divider(int x, int y) {
        texture(x, y, 0, 236, 118, 7);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        int x = localX(mouseX);
        int y = localY(mouseY);
        if (page().entry == null) {
            int clearX = isHome() ? 261 : 259;
            int clearY = isHome() ? 135 : 14;
            if (mouseButton == 0 && !search.getText().isEmpty() && inside(x, y, clearX, clearY, 10, 11)) {
                search.setText("");
                navigate(Page.home());
                return;
            }
            search.mouseClicked(x, y, mouseButton);
            if (mouseButton != 0 || search.isFocused()) return;
        } else if (mouseButton != 0) {
            return;
        }

        if (isHome()) {
            if (history.size() > 1 && inside(x, y, 14, 154, 20, 13)) go(-1);
            else if (history.size() > 1 && inside(x, y, 38, 154, 20, 13)) go(1);
            else clickIndex(x, y);
            return;
        }

        if (inside(x, y, 14, 12, 46, 13)) navigate(Page.home());
        else if (inside(x, y, 63, 12, 18, 13)) go(-1);
        else if (inside(x, y, 84, 12, 18, 13)) go(1);
        else if (page().entry != null && recipes.size() > 1 && inside(x, y, 16, 154, 20, 13)) selectRecipe(-1);
        else if (page().entry != null && recipes.size() > 1 && inside(x, y, 114, 154, 20, 13)) selectRecipe(1);
        else if (maxScroll > 0 && inside(x, y, 156, 154, 20, 13)) scrollBy(-1);
        else if (maxScroll > 0 && inside(x, y, 254, 154, 20, 13)) scrollBy(1);
        else if (page().entry != null) {
            ItemStack ingredient = stackAt(x, y);
            ManualEntry target = ingredient.isEmpty() ? null : ManualRegistry.findEntry(ingredient);
            if (target != null && target != page().entry) navigate(Page.entry(target));
        } else {
            clickIndex(x, y);
        }
    }

    private void clickIndex(int x, int y) {
        Page current = page();
        if (isHome()) {
            List<ManualCategory> categories = ManualRegistry.getCategories();
            int catIndex = ManualLayout.homeCategoryAt(x, y, categories.size());
            if (catIndex >= 0) navigate(Page.category(categories.get(catIndex)));
            return;
        }
        List<ManualEntry> entries = entries(current);
        int index = ManualLayout.listEntryAt(x, y, scroll, entries.size());
        if (index >= 0) navigate(Page.entry(entries.get(index)));
    }

    @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (page().entry == null && keyCode != Keyboard.KEY_ESCAPE && search.textboxKeyTyped(typedChar, keyCode)) {
            String query = search.getText();
            if (page().query == null && !query.isEmpty()) {
                navigate(Page.search(query));
                search.setFocused(true);
            } else if (page().query != null && !page().query.equals(query)) {
                history.set(historyIndex, Page.search(query));
                results = ManualRegistry.search(query, I18n::format);
                history.subList(historyIndex + 1, history.size()).clear();
                scroll = 0;
            }
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrollBy(wheel < 0 ? 1 : -1);
    }

    private void scrollBy(int offset) {
        scroll = Math.max(0, Math.min(maxScroll, scroll + offset));
    }

    private List<ManualEntry> entries(Page page) {
        return page.query != null ? results : page.category.getEntries();
    }

    private void navigate(Page page) {
        rememberPosition();
        history.subList(historyIndex + 1, history.size()).clear();
        history.add(page);
        historyIndex++;
        refreshPage();
    }

    private void go(int step) {
        int target = historyIndex + step;
        if (target < 0 || target >= history.size()) return;
        rememberPosition();
        historyIndex = target;
        refreshPage();
    }

    private void refreshPage() {
        Page page = page();
        scroll = page.scroll;
        maxScroll = scroll;
        recipes = page.entry == null ? Collections.emptyList() : page.entry.getRecipes();
        recipeIndex = Math.min(page.recipeIndex, Math.max(0, recipes.size() - 1));
        results = page.query == null ? Collections.emptyList() : ManualRegistry.search(page.query, I18n::format);
        search.setText(page.query == null ? "" : page.query);
        search.setFocused(false);
        syncSearchBounds();
        Arrays.fill(ingredients, ItemStack.EMPTY);
        output = ItemStack.EMPTY;
    }

    private void syncSearchBounds() {
        if (search == null) return;
        if (isHome()) {
            search.x = 162;
            search.y = 137;
            search.width = 98;
        } else {
            search.x = 160;
            search.y = 16;
            search.width = 98;
        }
    }

    private void rememberPosition() {
        page().scroll = scroll;
        page().recipeIndex = recipeIndex;
    }

    private void selectRecipe(int step) {
        int target = recipeIndex + step;
        if (target < 0 || target >= recipes.size()) return;
        recipeIndex = target;
        Arrays.fill(ingredients, ItemStack.EMPTY);
        output = ItemStack.EMPTY;
    }

    private Page page() { return history.get(historyIndex); }
    private boolean isHome() { Page p = page(); return p.entry == null && p.category == null && p.query == null; }
    private int localX(int x) { return (int) Math.floor((x - left) / zoom); }
    private int localY(int y) { return (int) Math.floor((y - top) / zoom); }

    private ItemStack stackAt(int x, int y) {
        if (page().entry == null) return ItemStack.EMPTY;
        int slot = ManualLayout.recipeSlotAt(x, y);
        if (slot >= 0) return ingredients[slot];
        return ManualLayout.isRecipeOutputAt(x, y) ? output : ItemStack.EMPTY;
    }

    private void texture(int x, int y, int u, int v, int w, int h) {
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(FarmGuiStyle.guiTexture("guide_book.png"));
        drawModalRectWithCustomSizedTexture(x, y, u, v, w, h, 512, 512);
    }

    private void drawItem(ItemStack stack, int x, int y) {
        if (!ManualLayout.isSafeDisplayStack(stack)) return;
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        itemRender.renderItemOverlayIntoGUI(fontRenderer, stack, x, y, null);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    private void drawMiniItem(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(0.75F, 0.75F, 1.0F);
        drawItem(stack, 0, 0);
        GlStateManager.popMatrix();
    }

    private void button(int x, int y, int w, String text, boolean enabled, int mouseX, int mouseY) {
        boolean hover = enabled && inside(mouseX, mouseY, x, y, w, 13);
        drawRect(x, y, x + w, y + 13, btnBorder());
        drawRect(x + 1, y + 1, x + w - 1, y + 12, hover ? btnHoverFill() : btnFill());
        String trimmed = fontRenderer.trimStringToWidth(text, w - 4);
        fontRenderer.drawString(trimmed, x + (w - fontRenderer.getStringWidth(trimmed)) / 2,
                y + 3, enabled ? accentColor() : mutedColor());
    }

    private void label(String text, int x, int y, int w, int color) {
        fontRenderer.drawString(fontRenderer.trimStringToWidth(text, w), x, y, color);
    }

    private void centeredLabel(String text, int x, int y, int w, int color) {
        String trimmed = fontRenderer.trimStringToWidth(text, w);
        fontRenderer.drawString(trimmed, x + (w - fontRenderer.getStringWidth(trimmed)) / 2, y, color);
    }

    private void drawWrapped(String text, int x, int y, int width, int start, int count, int color) {
        drawLines(fontRenderer.listFormattedStringToWidth(text, width), x, y, start, count, color);
    }

    private void drawLines(List<String> lines, int x, int y, int start, int count, int color) {
        for (int i = start; i < Math.min(start + count, lines.size()); i++) {
            fontRenderer.drawString(lines.get(i), x, y + (i - start) * ManualLayout.ENTRY_LINE_H, color);
        }
    }

    private static boolean dark() { return FarmGuiStyle.darkTheme(); }
    private static int inkColor() { return dark() ? 0xFFE6E6E6 : 0xFF2B2218; }
    private static int accentColor() { return dark() ? 0xFF73D17F : 0xFF4A3409; }
    private static int mutedColor() { return dark() ? 0xFF9EA3AA : 0xFF7B6F5B; }
    private static int hoverBg() { return dark() ? 0x3373D17F : 0x337A6338; }
    private static int btnBorder() { return dark() ? 0xFF141416 : 0xFF9A8B6E; }
    private static int btnFill() { return dark() ? 0xFF2B2E32 : 0xFFE8DFC6; }
    private static int btnHoverFill() { return dark() ? 0xFF3A3F45 : 0xFFDDD1B0; }
    private static int searchBorder() { return dark() ? 0xFF141416 : 0xFFB8AC90; }
    private static int searchBg() { return dark() ? 0xFF242629 : 0xFFEAE1C8; }

    private static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private static String tr(String key, Object... arguments) {
        return I18n.format("cropmanager.guide.ui." + key, arguments);
    }

    private static final class Page {
        final ManualCategory category;
        final ManualEntry entry;
        final String query;
        int scroll;
        int recipeIndex;

        private Page(ManualCategory category, ManualEntry entry, String query) {
            this.category = category;
            this.entry = entry;
            this.query = query;
        }

        static Page home() { return new Page(null, null, null); }
        static Page category(ManualCategory category) { return new Page(category, null, null); }
        static Page entry(ManualEntry entry) { return new Page(null, entry, null); }
        static Page search(String query) { return new Page(null, null, query); }
    }
}
