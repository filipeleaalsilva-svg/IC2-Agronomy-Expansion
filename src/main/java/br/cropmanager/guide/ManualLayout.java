package br.cropmanager.guide;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry and pagination calculations for the Agricultural Manual GUI.
 * Decoupled from Minecraft client classes so it can be unit-tested headless.
 */
public final class ManualLayout {
    public static final int BOOK_WIDTH = 290;
    public static final int BOOK_HEIGHT = 180;

    public static final int LEFT_PAGE_X = 14;
    public static final int RIGHT_PAGE_X = 154;
    public static final int PAGE_WIDTH = 122;

    // Home category icon grid on the right page (3 columns x 2 rows)
    public static final int CAT_GRID_X = 160;
    public static final int CAT_GRID_Y = 44;
    public static final int CAT_CELL_W = 36;
    public static final int CAT_CELL_H = 34;
    public static final int CAT_COLS = 3;

    // Category / search entry list across both pages
    public static final int LIST_Y = 50;
    public static final int LIST_ROW_H = 14;
    public static final int ROWS_PER_PAGE = 7;

    // Entry view: recipe on the left page, full-page text on the right page
    public static final int GRID_X = 18;
    public static final int GRID_Y = 76;
    public static final int OUTPUT_X = GRID_X + 88;
    public static final int ENTRY_TEXT_X = RIGHT_PAGE_X;
    public static final int ENTRY_TEXT_Y = 16;
    public static final int ENTRY_TEXT_W = PAGE_WIDTH;
    public static final int ENTRY_LINE_H = 10;
    public static final int ENTRY_TEXT_LINES = 13;

    private ManualLayout() {}

    /** Returns the number of pages needed for {@code totalItems} with {@code itemsPerPage} per page (minimum 1). */
    public static int pageCount(int totalItems, int itemsPerPage) {
        if (itemsPerPage <= 0 || totalItems <= 0) {
            return 1;
        }
        return (totalItems + itemsPerPage - 1) / itemsPerPage;
    }

    /** Clamps a 0-based page index into {@code [0, pageCount - 1]}. */
    public static int clampPage(int pageIndex, int totalItems, int itemsPerPage) {
        int max = pageCount(totalItems, itemsPerPage) - 1;
        return Math.max(0, Math.min(max, pageIndex));
    }

    /** Returns the 0-based first item index for a page. */
    public static int pageStart(int pageIndex, int itemsPerPage) {
        if (pageIndex <= 0 || itemsPerPage <= 0) {
            return 0;
        }
        return pageIndex * itemsPerPage;
    }

    /** Returns the hovered/clicked category index in the home 3x2 icon grid, or -1 if outside. */
    public static int homeCategoryAt(int x, int y, int categoryCount) {
        if (categoryCount <= 0 || x < CAT_GRID_X || y < CAT_GRID_Y) {
            return -1;
        }
        int col = (x - CAT_GRID_X) / CAT_CELL_W;
        int row = (y - CAT_GRID_Y) / CAT_CELL_H;
        if (col < 0 || col >= CAT_COLS || row < 0) {
            return -1;
        }
        int index = row * CAT_COLS + col;
        return index < categoryCount ? index : -1;
    }

    /** Returns the 0..8 crafting grid slot index at (x, y) on the left page, or -1 if outside. */
    public static int recipeSlotAt(int x, int y) {
        if (x < GRID_X || x >= GRID_X + 54 || y < GRID_Y || y >= GRID_Y + 54) {
            return -1;
        }
        return ((y - GRID_Y) / 18) * 3 + ((x - GRID_X) / 18);
    }

    /** Returns true if (x, y) is inside the recipe output slot on the left page. */
    public static boolean isRecipeOutputAt(int x, int y) {
        return x >= OUTPUT_X && x < OUTPUT_X + 26 && y >= GRID_Y + 14 && y < GRID_Y + 40;
    }

    /** Returns the entry list index at (x, y) across left/right columns, or -1 if outside. */
    public static int listEntryAt(int x, int y, int pageIndex, int entryCount) {
        int listHeight = ROWS_PER_PAGE * LIST_ROW_H;
        if (entryCount <= 0 || y < LIST_Y || y >= LIST_Y + listHeight) {
            return -1;
        }
        int column;
        if (x >= LEFT_PAGE_X && x < LEFT_PAGE_X + PAGE_WIDTH) {
            column = 0;
        } else if (x >= RIGHT_PAGE_X && x < RIGHT_PAGE_X + PAGE_WIDTH) {
            column = 1;
        } else {
            return -1;
        }
        int row = (y - LIST_Y) / LIST_ROW_H;
        int index = (Math.max(0, pageIndex) * 2 + column) * ROWS_PER_PAGE + row;
        return index < entryCount ? index : -1;
    }

    /**
     * Returns true only when {@code stack} is non-empty and its {@link Item} is present in
     * {@link Item#REGISTRY}. Passing an unregistered item into {@code GuiScreen#renderToolTip}
     * crashes {@code ItemStack#getTooltip} with an NPE when advanced tooltips (F3+H) are enabled.
     */
    public static boolean isSafeDisplayStack(ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && stack.getItem() != null
                && Item.REGISTRY.getNameForObject(stack.getItem()) != null;
    }

    /**
     * Picks a cycling display stack from {@code candidates}, skipping null, empty, or unregistered
     * items (common in OreDictionary entries inside large modpacks).
     */
    public static ItemStack pickSafeDisplayStack(ItemStack[] candidates, int variant) {
        if (candidates == null || candidates.length == 0) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> safe = new ArrayList<>(candidates.length);
        for (ItemStack candidate : candidates) {
            if (isSafeDisplayStack(candidate)) {
                safe.add(candidate);
            }
        }
        if (safe.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int index = Math.floorMod(variant, safe.size());
        return safe.get(index);
    }
}
