package br.cropmanager;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Archetype B redstone modes, target boundaries, and persistence of the Machine Manager. */
public final class MachineManagerTest {
    @BeforeClass public static void bootstrap() {
        Bootstrap.register();
        if (TileEntity.getKey(MachineManagerTile.class) == null)
            TileEntity.register("cropmanager:machine_manager", MachineManagerTile.class);
    }

    private static final class Setup {
        final World world = mock(World.class);
        final BlockPos panelPos = new BlockPos(0, 64, 0);
        final MachineManagerTile panel = new MachineManagerTile();
        final ComposterTile composter = new ComposterTile();
        final GrinGrinderTile grinder = new GrinGrinderTile();
        final GrinExtractorTile extractor = new GrinExtractorTile();
        final Map<BlockPos, TileEntity> tiles = new HashMap<>();
        final Map<BlockPos, IBlockState> blocks = new HashMap<>();
        final EntityPlayer player = mock(EntityPlayer.class);
        boolean powered;
        long time;

        Setup() throws Exception {
            Field provider = World.class.getDeclaredField("provider");
            provider.setAccessible(true);
            provider.set(world, new WorldProviderSurface());
            when(world.getHeight()).thenReturn(256);
            when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);
            when(world.getTileEntity(any(BlockPos.class))).thenAnswer(call -> tiles.get(call.getArgument(0)));
            when(world.getBlockState(any(BlockPos.class))).thenAnswer(call ->
                    blocks.getOrDefault(call.getArgument(0), Blocks.AIR.getDefaultState()));
            when(world.getRedstonePower(panelPos.north(), EnumFacing.NORTH)).thenAnswer(call -> powered ? 15 : 0);
            when(world.getTotalWorldTime()).thenAnswer(call -> time);
            place(panelPos, panel, CropManager.MACHINE_MANAGER.getDefaultState());
            place(panelPos.east(), composter, CropManager.COMPOSTER.getDefaultState());
            place(panelPos.west(), grinder, CropManager.GRIN_GRINDER.getDefaultState());
            place(panelPos.south(), extractor, CropManager.GRIN_EXTRACTOR.getDefaultState());
            Field added = ic2.api.energy.prefab.BasicSink.class.getSuperclass().getDeclaredField("addedToEnet");
            added.setAccessible(true);
            added.setBoolean(composter.energy, true);
            player.world = world;
            when(player.getDistanceSq(panelPos)).thenReturn(4.0);
        }

        void place(BlockPos pos, TileEntity tile, IBlockState state) {
            tile.setWorld(world);
            tile.setPos(pos);
            tiles.put(pos, tile);
            blocks.put(pos, state);
        }

        void signal(boolean high) {
            powered = high;
            if (high) blocks.put(panelPos.north(), Blocks.REDSTONE_BLOCK.getDefaultState());
            else blocks.remove(panelPos.north());
            time++;
            panel.update();
        }
    }

    @Test public void acceptsThreeUniqueTargetsAndRejectsOtherBlocksAndDimensions() throws Exception {
        Setup s = new Setup();
        assertFalse(s.panel.link(s.panelPos, 0));
        assertFalse(s.panel.link(s.composter.getPos(), 1));
        assertTrue(s.panel.link(s.composter.getPos(), 0));
        assertFalse(s.panel.link(s.composter.getPos(), 0));
        assertTrue(s.panel.link(s.grinder.getPos(), 0));
        assertTrue(s.panel.link(s.extractor.getPos(), 0));
        ComposterTile extra = new ComposterTile();
        s.place(s.panelPos.east(2), extra, CropManager.COMPOSTER.getDefaultState());
        assertFalse(s.panel.link(extra.getPos(), 0));
        assertEquals(s.composter.getPos(), s.panel.target(0));
        assertEquals(s.grinder.getPos(), s.panel.target(1));
        assertEquals(s.extractor.getPos(), s.panel.target(2));
        assertTrue(s.panel.unlink(1));
        assertTrue(s.panel.link(extra.getPos(), 0));
        assertEquals(extra.getPos(), s.panel.target(1));
    }

    @Test public void eachModeRespondsIndependentlyAndOnlyRisingEdgeToggles() throws Exception {
        Setup s = new Setup();
        assertTrue(s.panel.link(s.composter.getPos(), 0));
        assertTrue(s.panel.link(s.grinder.getPos(), 0));
        assertTrue(s.panel.link(s.extractor.getPos(), 0));
        assertTrue(s.panel.setMode(0, 1));
        assertTrue(s.panel.setMode(1, 2));
        assertTrue(s.panel.setMode(2, 3));
        s.signal(false);
        assertFalse(s.panel.allows(s.composter));
        assertTrue(s.panel.allows(s.grinder));
        assertTrue(s.panel.allows(s.extractor));
        s.signal(true);
        assertTrue(s.panel.allows(s.composter));
        assertFalse(s.panel.allows(s.grinder));
        assertFalse(s.panel.allows(s.extractor));
        s.signal(true);
        assertFalse(s.panel.allows(s.extractor));
        s.signal(false);
        assertFalse(s.panel.allows(s.extractor));
        s.signal(true);
        assertTrue(s.panel.allows(s.extractor));
    }

    @Test public void reloadingWhilePoweredPreservesPulseStateAndDoesNotFakeAnEdge() throws Exception {
        Setup s = new Setup();
        assertTrue(s.panel.link(s.composter.getPos(), 0));
        assertTrue(s.panel.setMode(0, 3));
        s.signal(false);
        s.signal(true);
        assertFalse(s.panel.pulseEnabled(0));
        MachineManagerTile restored = new MachineManagerTile();
        restored.readFromNBT(s.panel.writeToNBT(new NBTTagCompound()));
        s.place(s.panelPos, restored, CropManager.MACHINE_MANAGER.getDefaultState());
        restored.update();
        assertTrue(restored.inputPowered());
        assertFalse(restored.pulseEnabled(0));
        assertEquals(3, restored.mode(0));
        assertEquals(s.composter.getPos(), restored.target(0));
        s.powered = false;
        s.blocks.remove(s.panelPos.north());
        s.time++;
        restored.update();
        assertFalse(restored.pulseEnabled(0));
        s.powered = true;
        s.blocks.put(s.panelPos.north(), Blocks.REDSTONE_BLOCK.getDefaultState());
        s.time++;
        restored.update();
        assertTrue(restored.pulseEnabled(0));
    }

    @Test public void rejectsUnloadedOrDistantLinkBeforeReadingTargetAndGuardsControls() throws Exception {
        Setup s = new Setup();
        BlockPos far = s.panelPos.east(1000);
        when(s.world.isBlockLoaded(s.composter.getPos(), false)).thenReturn(false);
        assertFalse(s.panel.link(far, 0));
        assertFalse(s.panel.link(s.composter.getPos(), 0));
        verify(s.world, never()).getTileEntity(far);
        verify(s.world, never()).getTileEntity(s.composter.getPos());
        when(s.world.isBlockLoaded(s.composter.getPos(), false)).thenReturn(true);
        assertTrue(s.panel.link(s.composter.getPos(), 0));
        when(s.world.isBlockModifiable(s.player, s.panelPos)).thenReturn(true);
        when(s.player.getDistanceSq(s.panelPos)).thenReturn(100.0);
        assertFalse(s.panel.control(0, s.player));
        when(s.player.getDistanceSq(s.panelPos)).thenReturn(4.0);
        Field remote = World.class.getDeclaredField("isRemote");
        remote.setAccessible(true);
        remote.setBoolean(s.world, true);
        assertFalse(s.panel.control(0, s.player));
        assertEquals(0, s.panel.mode(0));
    }

    @Test public void unavailableTargetKeepsItsSlotAndGuiRecoversWhenChunkReturns() throws Exception {
        Setup s = new Setup();
        BlockPos target = s.composter.getPos();
        assertTrue(s.panel.link(target, 0));
        assertTrue(s.panel.setMode(0, MachineManagerTile.WITH_SIGNAL));
        when(s.world.isBlockLoaded(target, false)).thenReturn(false);
        clearInvocations(s.world);
        NBTTagCompound unavailable = s.panel.guiState();
        assertEquals("unavailable", unavailable.getTagList("MachineSlots", 10).getCompoundTagAt(0).getString("Status"));
        assertEquals(target, s.panel.target(0));
        verify(s.world, never()).getTileEntity(target);
        when(s.world.isBlockLoaded(target, false)).thenReturn(true);
        NBTTagCompound available = s.panel.guiState();
        assertEquals("paused", available.getTagList("MachineSlots", 10).getCompoundTagAt(0).getString("Status"));
        MachineManagerTile client = new MachineManagerTile();
        client.acceptGuiState(available);
        assertEquals(available, client.clientState());
    }

    @Test public void probeHonorsProtectedTargetAndPanelAndSecondPanelCannotStealMachine() throws Exception {
        Setup s = new Setup();
        ItemStack probe = new ItemStack(CropManager.PROBE);
        BlockPos target = s.composter.getPos();
        when(s.player.getHeldItem(EnumHand.MAIN_HAND)).thenReturn(probe);
        when(s.player.getDistanceSq(target)).thenReturn(4.0);
        when(s.player.isSneaking()).thenReturn(true);
        when(s.player.canPlayerEdit(target, EnumFacing.UP, probe)).thenReturn(true);
        assertEquals(EnumActionResult.FAIL, useProbe(s, target));
        assertFalse(probe.hasTagCompound());

        when(s.world.isBlockModifiable(s.player, target)).thenReturn(true);
        assertEquals(EnumActionResult.SUCCESS, useProbe(s, target));
        assertTrue(probe.hasTagCompound());
        when(s.player.isSneaking()).thenReturn(false);
        when(s.player.canPlayerEdit(s.panelPos, EnumFacing.UP, probe)).thenReturn(true);
        assertEquals(EnumActionResult.FAIL, useProbe(s, s.panelPos));
        assertNull(s.panel.target(0));

        when(s.world.isBlockModifiable(s.player, s.panelPos)).thenReturn(true);
        when(s.world.isBlockModifiable(s.player, target)).thenReturn(false);
        useProbe(s, s.panelPos);
        assertNull(s.panel.target(0));
        when(s.world.isBlockModifiable(s.player, target)).thenReturn(true);
        assertEquals(EnumActionResult.SUCCESS, useProbe(s, s.panelPos));
        assertEquals(target, s.panel.target(0));
        MachineManagerTile second = new MachineManagerTile();
        s.place(s.panelPos.west(2), second, CropManager.MACHINE_MANAGER.getDefaultState());
        assertFalse(second.link(target, 0));
        assertNull(second.target(0));
    }

    private static EnumActionResult useProbe(Setup s, BlockPos pos) {
        return CropManager.PROBE.onItemUseFirst(s.player, s.world, pos, EnumFacing.UP, 0.5F, 0.5F, 0.5F, EnumHand.MAIN_HAND);
    }

    @Test public void composterPausesWithoutConsumingInputsOrEuAndResumesSameWork() throws Exception {
        Setup s = new Setup();
        assertTrue(s.panel.link(s.composter.getPos(), 0));
        assertTrue(s.panel.setMode(0, 2));
        s.composter.energy.setEnergyStored(10000);
        s.composter.inventory.setStackInSlot(0, new ItemStack(Items.WHEAT, ManagerConfig.composterRequiredItems));
        s.composter.water.fill(new FluidStack(FluidRegistry.WATER, ManagerConfig.composterWaterPerRecipe), true);
        s.signal(false);
        s.composter.update();
        assertEquals(1, s.composter.progress);
        double eu = s.composter.getEnergy();
        s.signal(true);
        s.composter.update();
        assertEquals(1, s.composter.progress);
        assertEquals(eu, s.composter.getEnergy(), 0.0);
        assertEquals(ManagerConfig.composterRequiredItems, s.composter.inventory.getStackInSlot(0).getCount());
        assertEquals(ManagerConfig.composterWaterPerRecipe, s.composter.water.getFluidAmount());
        assertEquals("machine_manager_paused", s.composter.condition);
        s.signal(false);
        s.composter.update();
        assertEquals(2, s.composter.progress);
    }
}
