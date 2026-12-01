package br.cropmanager;

import br.cropmanager.guide.ManualLayout;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GuideBookLayoutTest {

    @Test
    public void rightPageTextPaginationCoversBoundsAndFullPage() {
        assertTrue("Entry text should live on the right page",
                ManualLayout.ENTRY_TEXT_X >= ManualLayout.RIGHT_PAGE_X);
        assertTrue("Entry text should fit at least 12 lines per page",
                ManualLayout.ENTRY_TEXT_LINES >= 12);
        assertTrue("Entry text must stay inside book height above footer",
                ManualLayout.ENTRY_TEXT_Y + ManualLayout.ENTRY_TEXT_LINES * ManualLayout.ENTRY_LINE_H <= 152);

        assertEquals(1, ManualLayout.pageCount(0, ManualLayout.ENTRY_TEXT_LINES));
        assertEquals(1, ManualLayout.pageCount(13, ManualLayout.ENTRY_TEXT_LINES));
        assertEquals(2, ManualLayout.pageCount(14, ManualLayout.ENTRY_TEXT_LINES));
        assertEquals(2, ManualLayout.pageCount(26, ManualLayout.ENTRY_TEXT_LINES));
        assertEquals(3, ManualLayout.pageCount(27, ManualLayout.ENTRY_TEXT_LINES));

        assertEquals(0, ManualLayout.clampPage(-5, 20, ManualLayout.ENTRY_TEXT_LINES));
        assertEquals(1, ManualLayout.clampPage(99, 20, ManualLayout.ENTRY_TEXT_LINES));
        assertEquals(13, ManualLayout.pageStart(1, ManualLayout.ENTRY_TEXT_LINES));
    }

    @Test
    public void homeCategoryGridMapsAllSixCategoriesAndRejectsOutside() {
        assertEquals(0, ManualLayout.homeCategoryAt(ManualLayout.CAT_GRID_X + 5, ManualLayout.CAT_GRID_Y + 5, 6));
        assertEquals(2, ManualLayout.homeCategoryAt(ManualLayout.CAT_GRID_X + 2 * ManualLayout.CAT_CELL_W + 5,
                ManualLayout.CAT_GRID_Y + 5, 6));
        assertEquals(3, ManualLayout.homeCategoryAt(ManualLayout.CAT_GRID_X + 5,
                ManualLayout.CAT_GRID_Y + ManualLayout.CAT_CELL_H + 5, 6));
        assertEquals(5, ManualLayout.homeCategoryAt(ManualLayout.CAT_GRID_X + 2 * ManualLayout.CAT_CELL_W + 5,
                ManualLayout.CAT_GRID_Y + ManualLayout.CAT_CELL_H + 5, 6));

        assertEquals(-1, ManualLayout.homeCategoryAt(ManualLayout.CAT_GRID_X - 1, ManualLayout.CAT_GRID_Y + 5, 6));
        assertEquals(-1, ManualLayout.homeCategoryAt(ManualLayout.CAT_GRID_X + 5,
                ManualLayout.CAT_GRID_Y + 2 * ManualLayout.CAT_CELL_H + 5, 6));
        assertEquals(-1, ManualLayout.homeCategoryAt(ManualLayout.CAT_GRID_X + 5, ManualLayout.CAT_GRID_Y + 5, 0));
    }

    @Test
    public void leftPageRecipeGridAndOutputHitTestAccurately() {
        assertTrue("Recipe grid should stay on the left page",
                ManualLayout.GRID_X >= ManualLayout.LEFT_PAGE_X
                        && ManualLayout.OUTPUT_X + 26 <= ManualLayout.LEFT_PAGE_X + ManualLayout.PAGE_WIDTH + 10);

        assertEquals(0, ManualLayout.recipeSlotAt(ManualLayout.GRID_X + 1, ManualLayout.GRID_Y + 1));
        assertEquals(4, ManualLayout.recipeSlotAt(ManualLayout.GRID_X + 20, ManualLayout.GRID_Y + 20));
        assertEquals(8, ManualLayout.recipeSlotAt(ManualLayout.GRID_X + 53, ManualLayout.GRID_Y + 53));
        assertEquals(-1, ManualLayout.recipeSlotAt(ManualLayout.GRID_X - 1, ManualLayout.GRID_Y + 1));
        assertEquals(-1, ManualLayout.recipeSlotAt(ManualLayout.GRID_X + 54, ManualLayout.GRID_Y + 1));

        assertTrue(ManualLayout.isRecipeOutputAt(ManualLayout.OUTPUT_X + 10, ManualLayout.GRID_Y + 20));
        assertFalse(ManualLayout.isRecipeOutputAt(ManualLayout.OUTPUT_X - 1, ManualLayout.GRID_Y + 20));
    }

    @Test
    public void listEntriesMapAcrossBothPages() {
        assertEquals(0, ManualLayout.listEntryAt(ManualLayout.LEFT_PAGE_X + 4, ManualLayout.LIST_Y + 2, 0, 20));
        assertEquals(6, ManualLayout.listEntryAt(ManualLayout.LEFT_PAGE_X + 4,
                ManualLayout.LIST_Y + 6 * ManualLayout.LIST_ROW_H + 2, 0, 20));
        assertEquals(7, ManualLayout.listEntryAt(ManualLayout.RIGHT_PAGE_X + 4, ManualLayout.LIST_Y + 2, 0, 20));
        assertEquals(14, ManualLayout.listEntryAt(ManualLayout.LEFT_PAGE_X + 4, ManualLayout.LIST_Y + 2, 1, 20));
        assertEquals(-1, ManualLayout.listEntryAt(ManualLayout.RIGHT_PAGE_X + 4, ManualLayout.LIST_Y + 2, 1, 20));
        assertEquals(-1, ManualLayout.listEntryAt(144, ManualLayout.LIST_Y + 2, 0, 20));
    }
}
