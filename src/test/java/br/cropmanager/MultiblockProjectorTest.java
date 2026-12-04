package br.cropmanager;

import br.cropmanager.MultiblockBlueprintStructure.Blueprint;
import br.cropmanager.projector.MultiblockProjectorData;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.*;

public class MultiblockProjectorTest {
    @BeforeClass public static void bootstrap() { Bootstrap.register(); }

    @Test public void savedMixerSelectionResolvesCurrentBlockName() {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.setTagInfo("Blueprint", new net.minecraft.nbt.NBTTagString("weed_ex_fabricator"));
        Blueprint mixer = MultiblockProjectorData.getBlueprint(stack);
        assertEquals(Blueprint.WEED_EX_FABRICATOR, mixer);
        assertEquals("tile.cropmanager.industrial_mixer.name", mixer.translationKey());
        MultiblockProjectorData.setBlueprint(stack, mixer);
        assertEquals("industrial_mixer", stack.getTagCompound().getString("Blueprint"));
    }

    @Test public void anchorAndLayerSurviveSerialization() {
        ItemStack stack = new ItemStack(Items.STICK);
        MultiblockProjectorData.setBlueprint(stack, Blueprint.WEED_EX_FABRICATOR);
        MultiblockProjectorData.setViewLayer(stack, Integer.MAX_VALUE);
        MultiblockProjectorData.anchorAt(stack, -1, BlockPos.ORIGIN, EnumFacing.WEST);
        ItemStack copy = new ItemStack(stack.serializeNBT());
        assertEquals(BlockPos.ORIGIN, MultiblockProjectorData.getAnchorPos(copy));
        assertEquals(-1, MultiblockProjectorData.getAnchorDim(copy));
        assertEquals(EnumFacing.WEST, MultiblockProjectorData.getLockedFacing(copy));
        assertEquals(2, MultiblockProjectorData.getViewLayer(copy));
        MultiblockProjectorData.clearAnchor(copy);
        assertFalse(MultiblockProjectorData.isAnchored(copy));
        assertFalse(MultiblockProjectorData.isAnchored(ItemStack.EMPTY));
    }

    @Test public void projectedBiogasShellPassesGeneratorValidationInEveryOrientation() {
        Blueprint blueprint = Blueprint.BIOGAS_GENERATOR;
        assertEquals("3x2x5", blueprint.dimensionLabel());
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            BlockPos anchor = new BlockPos(12, 60, -14);
            BlockPos controller = MultiblockBlueprintStructure.controllerPosition(blueprint, anchor, facing);
            assertEquals(anchor, BiogasGeneratorStructure.center(controller, facing));
            net.minecraft.world.World world = org.mockito.Mockito.mock(net.minecraft.world.World.class);
            org.mockito.Mockito.when(world.getHeight()).thenReturn(256);
            java.util.List<MultiblockBlueprintStructure.Cell> cells =
                    MultiblockBlueprintStructure.cells(blueprint, anchor, facing);
            assertEquals(30, cells.size());
            for (MultiblockBlueprintStructure.Cell cell : cells) {
                org.mockito.Mockito.when(world.isBlockLoaded(cell.pos, false)).thenReturn(true);
                org.mockito.Mockito.when(world.getBlockState(cell.pos)).thenReturn(cell.expected);
            }
            assertEquals(StorageMultiblockSupport.Validation.VALID,
                    BiogasGeneratorStructure.validate(world, controller, facing));
        }
    }

    @Test public void mixerProjectsFiveCasingsAndTwoEmptyUpperLayers() {
        int casings = 0, air = 0, controllers = 0;
        for (MultiblockBlueprintStructure.Cell cell : MultiblockBlueprintStructure.cells(
                Blueprint.WEED_EX_FABRICATOR, BlockPos.ORIGIN, EnumFacing.NORTH)) {
            if (cell.isInteriorAir) air++;
            else if (cell.isController) controllers++;
            else casings++;
            assertEquals(cell.layer > 0, cell.isInteriorAir);
        }
        assertEquals(5, casings);
        assertEquals(12, air);
        assertEquals(1, controllers);
    }
}
