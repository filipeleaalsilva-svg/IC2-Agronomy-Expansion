package br.cropmanager;

import ic2.core.ref.FluidName;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class BiogasGeneratorTest {
    @Test
    public void exteriorLightCombinesSkyAboveAndBlockLightInFront() {
        World world = mock(World.class);
        BlockPos pos = new BlockPos(1, 64, 2);
        when(world.getCombinedLight(pos.up(2), 0)).thenReturn(12 << 20);
        when(world.getCombinedLight(pos.north(), 0)).thenReturn(9 << 4);
        assertEquals((12 << 20) | (9 << 4),
                StorageMultiblockSupport.exteriorLight(world, pos, EnumFacing.NORTH, 2));
    }

    private static Fluid testBiogas;

    @BeforeClass
    public static void boot() {
        Bootstrap.register();
        TestCapabilityHelper.ensureFluidCapabilities();
        if (TileEntity.getKey(BiogasGeneratorTile.class) == null) {
            TileEntity.register("cropmanager:biogas_generator", BiogasGeneratorTile.class);
        }
        if (TileEntity.getKey(StorageCasingTile.class) == null) {
            TileEntity.register("cropmanager:storage_casing", StorageCasingTile.class);
        }
        if (!ForgeRegistries.ITEMS.containsKey(CropManager.BIOGAS_GENERATOR.getRegistryName())) {
            ForgeRegistries.ITEMS.register(new ItemBlock(CropManager.BIOGAS_GENERATOR)
                    .setRegistryName(CropManager.BIOGAS_GENERATOR.getRegistryName()));
        }
        testBiogas = FluidRegistry.getFluid("cropmanager_test_generator_gas_v2");
        if (testBiogas == null) {
            testBiogas = new Fluid("cropmanager_test_generator_gas_v2",
                    new ResourceLocation("minecraft:blocks/water_still"),
                    new ResourceLocation("minecraft:blocks/water_flow"));
            FluidRegistry.registerFluid(testBiogas);
        }
    }

    private static Object installTestBiogas() throws ReflectiveOperationException {
        Field instance = FluidName.class.getDeclaredField("instance");
        instance.setAccessible(true);
        Object old = instance.get(FluidName.biogas);
        instance.set(FluidName.biogas, testBiogas);
        return old;
    }

    private static void restoreBiogas(Object old) throws ReflectiveOperationException {
        Field instance = FluidName.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(FluidName.biogas, old);
    }

    private static final class MockGeneratorStructure {
        final World world = mock(World.class);
        final EnumFacing facing;
        final BlockPos controllerPos;
        final BlockPos center;
        final BlockPos rearTopCasing;
        final BlockPos sideCasing;
        final IBlockState controllerState;
        final IBlockState casingState = CropManager.BIOGAS_GENERATOR_CASING.getDefaultState();
        final BiogasGeneratorTile controller = new BiogasGeneratorTile();
        final Map<BlockPos, StorageCasingTile> casings = new HashMap<>();
        final Map<BlockPos, IBlockState> overrides = new HashMap<>();

        MockGeneratorStructure(BlockPos controllerPos) throws ReflectiveOperationException {
            this(controllerPos, EnumFacing.NORTH);
        }

        MockGeneratorStructure(BlockPos controllerPos, EnumFacing facing) throws ReflectiveOperationException {
            this.facing = facing;
            this.controllerPos = controllerPos;
            this.center = BiogasGeneratorStructure.center(controllerPos, facing);
            this.rearTopCasing = BiogasGeneratorStructure.cell(controllerPos, facing, 1, 2, 4);
            this.sideCasing = BiogasGeneratorStructure.cell(controllerPos, facing, 1, 0, 2);
            this.controllerState = CropManager.BIOGAS_GENERATOR.getDefaultState()
                    .withProperty(AgriculturalMachineBlock.FACING, facing);

            Field randField = World.class.getDeclaredField("rand");
            randField.setAccessible(true);
            randField.set(world, new Random(0L));
            Field providerField = World.class.getDeclaredField("provider");
            providerField.setAccessible(true);
            providerField.set(world, new WorldProviderSurface());
            GameRules gameRules = new GameRules();
            MinecraftServer server = mock(MinecraftServer.class);
            when(world.getHeight()).thenReturn(256);
            when(world.getGameRules()).thenReturn(gameRules);
            when(world.getMinecraftServer()).thenReturn(server);
            when(world.isBlockLoaded(any(BlockPos.class), eq(false))).thenReturn(true);
            controller.setWorld(world);
            controller.setPos(controllerPos);
            for (BlockPos p : BiogasGeneratorStructure.casingPositions(controllerPos, facing)) {
                StorageCasingTile ct = new StorageCasingTile();
                ct.setWorld(world);
                ct.setPos(p);
                casings.put(p, ct);
            }
            when(world.getBlockState(any(BlockPos.class))).thenAnswer(call -> {
                BlockPos at = call.getArgument(0);
                if (overrides.containsKey(at)) return overrides.get(at);
                if (at.equals(controllerPos)) return controllerState;
                if (casings.containsKey(at)) return casingState;
                return Blocks.AIR.getDefaultState();
            });
            when(world.getTileEntity(any(BlockPos.class))).thenAnswer(call -> {
                BlockPos at = call.getArgument(0);
                if (overrides.containsKey(at) && overrides.get(at).getBlock() == Blocks.AIR) return null;
                if (at.equals(controllerPos)) return controller;
                return casings.get(at);
            });
            when(world.setBlockToAir(any(BlockPos.class))).thenAnswer(call -> {
                BlockPos at = call.getArgument(0);
                IBlockState current = world.getBlockState(at);
                current.getBlock().breakBlock(world, at, current);
                overrides.put(at, Blocks.AIR.getDefaultState());
                return true;
            });
        }
    }

    @Test
    public void validatesThreeByFiveFootprintInAllFourFacingsAndChecksPorts() throws Exception {
        for (EnumFacing facing : EnumFacing.HORIZONTALS) {
            MockGeneratorStructure s = new MockGeneratorStructure(new BlockPos(20, 64, 20), facing);
            assertEquals(44, s.casings.size());
            s.controller.validateShell();
            assertTrue("Expected formed for facing " + facing, s.controller.isFormed());
            assertEquals(s.center, s.controller.center());
            assertEquals(20 + 44, s.controller.baseY());
            assertTrue(s.controller.emitsEnergyTo(null, facing));
            assertFalse(s.controller.emitsEnergyTo(null, facing.getOpposite()));
            assertEquals(2, s.controller.getSourceTier());
            assertTrue(s.controllerState.isSideSolid(s.world, s.controllerPos, facing));
            assertFalse(s.controllerState.isSideSolid(s.world, s.controllerPos, facing.getOpposite()));

            // Top center casing has UP exterior, DOWN interior
            BlockPos topCenter = BiogasGeneratorStructure.cell(s.controllerPos, facing, 0, 2, 2);
            assertTrue(s.controller.isExterior(topCenter, EnumFacing.UP));
            assertFalse(s.controller.isExterior(topCenter, EnumFacing.DOWN));
            assertFalse(s.controller.isExterior(topCenter, facing));
            assertFalse(s.controller.isPort(topCenter, EnumFacing.UP));
            EnumFacing right = facing.rotateYCCW();
            BlockPos side = BiogasGeneratorStructure.cell(s.controllerPos, facing, 1, 1, 2);
            BlockPos otherSide = BiogasGeneratorStructure.cell(s.controllerPos, facing, -1, 1, 2);
            BlockPos rear = BiogasGeneratorStructure.cell(s.controllerPos, facing, 0, 1, 4);
            assertTrue(s.controller.isPort(side, right));
            assertTrue(s.controller.isPort(otherSide, right.getOpposite()));
            assertTrue(s.controller.isPort(rear, facing.getOpposite()));
            assertFalse(s.controller.isPort(side, right.getOpposite()));
            assertFalse(s.controller.isPort(s.controllerPos, facing));
            assertTrue(FluidPipeBlock.canConnectFluid(s.world, side.offset(right), right.getOpposite()));
            assertTrue(FluidPipeBlock.canConnectFluid(s.world, rear.offset(facing.getOpposite()), facing));
            assertFalse(FluidPipeBlock.canConnectFluid(s.world, topCenter.up(), EnumFacing.DOWN));

            // Controller state FORMED actual state & hidden faces when formed
            IBlockState actual = CropManager.BIOGAS_GENERATOR.getActualState(s.controllerState, s.world, s.controllerPos);
            assertTrue(actual.getValue(AgriculturalMachineBlock.FORMED));
            assertFalse(CropManager.BIOGAS_GENERATOR.isOpaqueCube(actual));
            assertFalse(CropManager.BIOGAS_GENERATOR.shouldSideBeRendered(actual, s.world, s.controllerPos, facing));
        }

        // Height boundary check (the third level would exceed the world height)
        MockGeneratorStructure tooHigh = new MockGeneratorStructure(new BlockPos(0, 255, 0), EnumFacing.NORTH);
        assertEquals(StorageMultiblockSupport.Validation.INVALID,
                BiogasGeneratorStructure.validate(tooHigh.world, tooHigh.controllerPos, EnumFacing.NORTH));
    }

    @Test
    public void formedGeneratorBurnsOneUnitTracksActiveAndStopsOnBreakOrFullBuffer() throws Exception {
        Object old = installTestBiogas();
        try {
            MockGeneratorStructure s = new MockGeneratorStructure(new BlockPos(0, 64, 0), EnumFacing.NORTH);
            BiogasGeneratorTile tile = s.controller;
            assertEquals(0, tile.gas.fill(new FluidStack(FluidRegistry.WATER, 2), true));
            tile.gas.fill(new FluidStack(testBiogas, 40), true);
            assertTrue(tile.emitsEnergyTo(null, EnumFacing.NORTH));
            assertFalse(tile.emitsEnergyTo(null, EnumFacing.SOUTH));
            assertFalse(tile.isActive());

            tile.update();
            assertTrue(tile.isFormed());
            assertTrue(tile.isActive());
            assertEquals(39, tile.gas.getFluidAmount());
            assertEquals(128, tile.getOfferedEnergy(), 0);

            for (int i = 0; i < 40; i++) tile.update();
            assertEquals(24, tile.gas.getFluidAmount());
            assertFalse("Buffer full should pause active spinning", tile.isActive());
            BiogasGeneratorTile display = new BiogasGeneratorTile();
            display.acceptGuiState(tile.guiState());
            assertEquals(2048, display.displayedEnergy());
            assertEquals(BiogasGeneratorTile.BUFFER, display.displayedEnergy());

            tile.casingBroken(s.rearTopCasing);
            s.overrides.put(s.rearTopCasing, Blocks.AIR.getDefaultState());
            tile.update();
            assertFalse(tile.isFormed());
            assertFalse(tile.isActive());
            assertEquals(0, tile.getOfferedEnergy(), 0);
            assertEquals(24, tile.gas.getFluidAmount());

            // Corrupt NaN EU in NBT safely recovers to 0
            NBTTagCompound saved = tile.writeToNBT(new NBTTagCompound());
            saved.setDouble("StoredEU", Double.NaN);
            BiogasGeneratorTile nanTile = new BiogasGeneratorTile();
            nanTile.readFromNBT(saved);
            assertEquals(0.0, nanTile.writeToNBT(new NBTTagCompound()).getDouble("StoredEU"), 0.0);

            BiogasGeneratorTile restored = new BiogasGeneratorTile();
            restored.readFromNBT(tile.writeToNBT(new NBTTagCompound()));
            restored.setWorld(s.world);
            restored.setPos(s.controllerPos);
            assertEquals(24, restored.gas.getFluidAmount());
            assertEquals(0, restored.getOfferedEnergy(), 0);
            s.overrides.remove(s.rearTopCasing);
            restored.update();
            assertEquals(128, restored.getOfferedEnergy(), 0);
            assertEquals(24, restored.gas.getFluidAmount());
            restored.drawEnergy(127);
            restored.update();
            assertEquals(24, restored.gas.getFluidAmount());
            restored.drawEnergy(1);
            restored.update();
            assertEquals(23, restored.gas.getFluidAmount());
            assertTrue(restored.isActive());

            // guiState / acceptGuiState round-trip preserves Active and EU
            NBTTagCompound guiTag = restored.guiState();
            assertTrue(guiTag.getBoolean("Formed"));
            assertTrue(guiTag.getBoolean("Active"));
            BiogasGeneratorTile clientCopy = new BiogasGeneratorTile();
            clientCopy.acceptGuiState(guiTag);
            assertTrue(clientCopy.isFormed());
            assertTrue(clientCopy.isActive());
            assertEquals(23, clientCopy.gas.getFluidAmount());
        } finally {
            restoreBiogas(old);
        }
    }

    @Test
    public void breakCasingOrControllerUnlinksAllCasingsAndUnloadedDefers() throws Exception {
        MockGeneratorStructure s = new MockGeneratorStructure(new BlockPos(0, 64, 0), EnumFacing.NORTH);
        BiogasGeneratorTile tile = s.controller;

        tile.validateShell();
        assertTrue(tile.isFormed());
        assertEquals(44, s.casings.size());
        for (StorageCasingTile ct : s.casings.values()) {
            assertSame(tile, ct.controller());
        }

        // Unloaded shell block must defer without unforming
        when(s.world.isBlockLoaded(eq(s.rearTopCasing), eq(false))).thenReturn(false);
        tile.validateShell();
        assertTrue("Unloaded shell block must defer", tile.isFormed());
        when(s.world.isBlockLoaded(eq(s.rearTopCasing), eq(false))).thenReturn(true);

        // Breaking one casing immediately unlinks all surviving casings
        s.casings.get(s.rearTopCasing).notifyControllerBroken();
        assertFalse(tile.isFormed());
        for (StorageCasingTile ct : s.casings.values()) {
            assertNull(ct.controller());
        }

        // Re-form, then break controller block -> unlinks all casings
        tile.validateShell();
        assertTrue(tile.isFormed());
        CropManager.BIOGAS_GENERATOR.breakBlock(s.world, s.controllerPos, s.controllerState);
        assertFalse(tile.isFormed());
        for (StorageCasingTile ct : s.casings.values()) {
            assertNull(ct.controller());
        }

        // Replaced controller block must not throw on emitsEnergyTo
        s.overrides.put(s.controllerPos, Blocks.AIR.getDefaultState());
        assertFalse(tile.emitsEnergyTo(null, EnumFacing.NORTH));
    }

    @Test
    public void rejectsMissingCasingAndDuplicateControllerAndDefersUnloaded() throws Exception {
        MockGeneratorStructure s = new MockGeneratorStructure(new BlockPos(0, 64, 0), EnumFacing.NORTH);
        EntityPlayer player = mock(EntityPlayer.class);

        CropManager.BIOGAS_GENERATOR.onBlockPlacedBy(s.world, s.controllerPos, s.controllerState, player, ItemStack.EMPTY);
        assertTrue(s.controller.isFormed());
        assertEquals(44, s.casings.size());
        for (StorageCasingTile ct : s.casings.values()) {
            assertSame(s.controller, ct.controller());
        }

        // Missing casing unforms and unlinks all casings
        s.overrides.put(s.sideCasing, Blocks.STONE.getDefaultState());
        s.controller.validateShell();
        assertFalse(s.controller.isFormed());
        for (StorageCasingTile ct : s.casings.values()) {
            assertNull(ct.controller());
        }

        // Duplicate controller in shell rejects formation
        s.overrides.remove(s.sideCasing);
        s.overrides.put(s.controllerPos.up(), s.controllerState);
        s.controller.validateShell();
        assertFalse(s.controller.isFormed());

        // Restore casing, form, then defer on unloaded shell block
        s.overrides.remove(s.controllerPos.up());
        s.controller.validateShell();
        assertTrue(s.controller.isFormed());
        when(s.world.isBlockLoaded(eq(s.rearTopCasing), eq(false))).thenReturn(false);
        s.controller.validateShell();
        assertTrue("Unloaded shell block must defer while formed", s.controller.isFormed());

        // Unformed generator must also defer without forming when a shell block is unloaded
        MockGeneratorStructure unloaded = new MockGeneratorStructure(new BlockPos(32, 64, 32), EnumFacing.EAST);
        when(unloaded.world.isBlockLoaded(eq(unloaded.rearTopCasing), eq(false))).thenReturn(false);
        unloaded.controller.validateShell();
        assertFalse("Unloaded shell block must defer without forming", unloaded.controller.isFormed());
    }

    @Test
    public void cleanBreakAndReplaceRoundTripPreservesGasAndStoredEuWithoutStaleCoords() throws Exception {
        Object old = installTestBiogas();
        try {
            MockGeneratorStructure s = new MockGeneratorStructure(new BlockPos(0, 64, 0), EnumFacing.NORTH);
            EntityPlayer player = mock(EntityPlayer.class);
            CropManager.BIOGAS_GENERATOR.onBlockPlacedBy(s.world, s.controllerPos, s.controllerState, player, ItemStack.EMPTY);
            assertTrue(s.controller.isFormed());
            assertEquals(8000, s.controller.gas.fill(new FluidStack(testBiogas, 8000), true));
            for (int i = 0; i < 15; i++) {
                s.controller.update();
            }
            assertEquals(7985, s.controller.gas.getFluidAmount());
            assertEquals(1920.0, s.controller.writeToNBT(new NBTTagCompound()).getDouble("StoredEU"), 1e-6);

            assertTrue(CropManager.BIOGAS_GENERATOR.removedByPlayer(s.controllerState, s.world, s.controllerPos, player, true));
            assertSame(s.controller, s.world.getTileEntity(s.controllerPos));

            CropManager.BIOGAS_GENERATOR.harvestBlock(
                    s.world, player, s.controllerPos, s.controllerState, s.controller, new ItemStack(Items.IRON_PICKAXE));
            ArgumentCaptor<Entity> captor = ArgumentCaptor.forClass(Entity.class);
            verify(s.world).spawnEntity(captor.capture());
            assertTrue(captor.getValue() instanceof EntityItem);
            ItemStack drop = ((EntityItem) captor.getValue()).getItem();
            assertEquals(Item.getItemFromBlock(CropManager.BIOGAS_GENERATOR), drop.getItem());
            NBTTagCompound tag = drop.getSubCompound("BlockEntityTag");
            assertNotNull(tag);
            assertFalse(tag.hasKey("x"));
            assertFalse(tag.hasKey("y"));
            assertFalse(tag.hasKey("z"));
            assertFalse(tag.hasKey("Formed"));
            assertFalse(tag.hasKey("CenterX"));
            assertFalse(tag.hasKey("CenterY"));
            assertFalse(tag.hasKey("CenterZ"));

            assertEquals(Blocks.AIR, s.world.getBlockState(s.controllerPos).getBlock());
            assertFalse(s.controller.isFormed());
            for (StorageCasingTile ct : s.casings.values()) {
                assertNull(ct.controller());
            }

            // Re-place at a different position (16, 70, 16)
            BlockPos newPos = new BlockPos(16, 70, 16);
            MockGeneratorStructure s2 = new MockGeneratorStructure(newPos, EnumFacing.NORTH);
            assertTrue(ItemBlock.setTileEntityNBT(s2.world, player, s2.controllerPos, drop));
            CropManager.BIOGAS_GENERATOR.onBlockPlacedBy(s2.world, s2.controllerPos, s2.controllerState, player, drop);

            assertTrue(s2.controller.isFormed());
            assertEquals(newPos, s2.controller.getPos());
            assertEquals(7985, s2.controller.gas.getFluidAmount());
            assertEquals(1920.0, s2.controller.writeToNBT(new NBTTagCompound()).getDouble("StoredEU"), 1e-6);
            assertEquals(128.0, s2.controller.getOfferedEnergy(), 1e-6);
            for (StorageCasingTile ct : s2.casings.values()) {
                assertSame(s2.controller, ct.controller());
            }

            // shouldRefresh contract
            IBlockState rotated = s2.controllerState.withProperty(AgriculturalMachineBlock.FACING, EnumFacing.SOUTH);
            assertFalse(s2.controller.shouldRefresh(s2.world, s2.controllerPos, s2.controllerState, rotated));
            assertTrue(s2.controller.shouldRefresh(s2.world, s2.controllerPos, s2.controllerState, Blocks.AIR.getDefaultState()));

            // AgriculturalMachineBlock sibling safety
            for (AgriculturalMachineBlock sibling : new AgriculturalMachineBlock[] {
                    CropManager.BIOGAS_SPRAYER, CropManager.BIOGAS_HEAT_BURNER
            }) {
                NonNullList<ItemStack> siblingDrops = NonNullList.create();
                World siblingWorld = mock(World.class);
                TileEntity siblingTile = sibling.createTileEntity(siblingWorld, sibling.getDefaultState());
                when(siblingWorld.getTileEntity(BlockPos.ORIGIN)).thenReturn(siblingTile);
                assertFalse(sibling.hasComparatorInputOverride(sibling.getDefaultState()));
                assertEquals(0, sibling.getComparatorInputOverride(sibling.getDefaultState(), siblingWorld, BlockPos.ORIGIN));
                sibling.getDrops(siblingDrops, siblingWorld, BlockPos.ORIGIN, sibling.getDefaultState(), 0);
                for (ItemStack dropped : siblingDrops) {
                    assertNull(dropped.getSubCompound("BlockEntityTag"));
                }
                IBlockState siblingActual = sibling.getActualState(sibling.getDefaultState(), siblingWorld, BlockPos.ORIGIN);
                assertFalse(siblingActual.getValue(AgriculturalMachineBlock.FORMED));
                assertTrue(sibling.isOpaqueCube(siblingActual));
            }
        } finally {
            restoreBiogas(old);
        }
    }

    @Test
    public void breakingCasingUnformsAndResetsComparatorsWhilePreservingControllerContents() throws Exception {
        Object old = installTestBiogas();
        try {
            MockGeneratorStructure s = new MockGeneratorStructure(new BlockPos(0, 64, 0), EnumFacing.NORTH);
            s.controller.validateShell();
            assertTrue(s.controller.isFormed());
            assertEquals(8008, s.controller.gas.fill(new FluidStack(testBiogas, 8008), true));
            for (int i = 0; i < 8; i++) {
                s.controller.update();
            }
            assertEquals(8000, s.controller.gas.getFluidAmount());
            assertEquals(1024.0, s.controller.writeToNBT(new NBTTagCompound()).getDouble("StoredEU"), 1e-6);

            assertEquals(8, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            assertEquals(8, CropManager.BIOGAS_GENERATOR_CASING.getComparatorInputOverride(s.casingState, s.world, s.sideCasing));

            clearInvocations(s.world);
            CropManager.BIOGAS_GENERATOR_CASING.breakBlock(s.world, s.rearTopCasing, s.casingState);

            assertFalse(s.controller.isFormed());
            for (StorageCasingTile ct : s.casings.values()) {
                assertNull(ct.controller());
            }
            assertEquals(8000, s.controller.gas.getFluidAmount());
            assertEquals(1024.0, s.controller.writeToNBT(new NBTTagCompound()).getDouble("StoredEU"), 1e-6);
            assertEquals(0, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            assertEquals(0, CropManager.BIOGAS_GENERATOR_CASING.getComparatorInputOverride(s.casingState, s.world, s.sideCasing));
            verify(s.world, atLeastOnce()).updateComparatorOutputLevel(s.controllerPos, CropManager.BIOGAS_GENERATOR);
            verify(s.world, atLeastOnce()).updateComparatorOutputLevel(s.sideCasing, CropManager.BIOGAS_GENERATOR_CASING);
        } finally {
            restoreBiogas(old);
        }
    }

    @Test
    public void comparatorSignalTracksFormedAndGasLevelOnControllerAndCasingsWithoutRedundantUpdates() throws Exception {
        Object old = installTestBiogas();
        try {
            MockGeneratorStructure s = new MockGeneratorStructure(new BlockPos(0, 64, 0), EnumFacing.NORTH);
            s.overrides.put(s.rearTopCasing, Blocks.AIR.getDefaultState());
            s.controller.validateShell();
            assertFalse(s.controller.isFormed());

            assertEquals(8000, s.controller.gas.fill(new FluidStack(testBiogas, 8000), true));
            assertEquals(0, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            assertEquals(0, CropManager.BIOGAS_GENERATOR_CASING.getComparatorInputOverride(s.casingState, s.world, s.sideCasing));

            // Empty formed -> 0
            s.controller.gas.drainInternal(8000, true);
            s.overrides.remove(s.rearTopCasing);
            s.controller.validateShell();
            assertTrue(s.controller.isFormed());
            assertEquals(0, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            assertEquals(0, CropManager.BIOGAS_GENERATOR_CASING.getComparatorInputOverride(s.casingState, s.world, s.sideCasing));

            // 1 mB -> 1, triggers controller + casing notifications
            clearInvocations(s.world);
            s.controller.gas.fill(new FluidStack(testBiogas, 1), true);
            assertEquals(1, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            assertEquals(1, CropManager.BIOGAS_GENERATOR_CASING.getComparatorInputOverride(s.casingState, s.world, s.sideCasing));
            verify(s.world, atLeastOnce()).updateComparatorOutputLevel(s.controllerPos, CropManager.BIOGAS_GENERATOR);
            verify(s.world, atLeastOnce()).updateComparatorOutputLevel(s.sideCasing, CropManager.BIOGAS_GENERATOR_CASING);

            // 8000 mB -> 8
            s.controller.gas.fill(new FluidStack(testBiogas, 7999), true);
            assertEquals(8, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            assertEquals(8, CropManager.BIOGAS_GENERATOR_CASING.getComparatorInputOverride(s.casingState, s.world, s.sideCasing));

            // 16000 mB -> 15
            s.controller.gas.fill(new FluidStack(testBiogas, 8000), true);
            assertEquals(15, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            assertEquals(15, CropManager.BIOGAS_GENERATOR_CASING.getComparatorInputOverride(s.casingState, s.world, s.sideCasing));

            // 16000 -> 15999 drops signal 15 -> 14 and notifies controller + casings
            s.controller.drawEnergy(2048);
            clearInvocations(s.world);
            s.controller.update();
            assertEquals(15999, s.controller.gas.getFluidAmount());
            assertEquals(14, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            assertEquals(14, CropManager.BIOGAS_GENERATOR_CASING.getComparatorInputOverride(s.casingState, s.world, s.sideCasing));
            verify(s.world, atLeastOnce()).updateComparatorOutputLevel(s.controllerPos, CropManager.BIOGAS_GENERATOR);
            verify(s.world, atLeastOnce()).updateComparatorOutputLevel(s.sideCasing, CropManager.BIOGAS_GENERATOR_CASING);

            // 15999 -> 15998 keeps signal at 14 with zero redundant comparator updates
            clearInvocations(s.world);
            s.controller.update();
            assertEquals(15998, s.controller.gas.getFluidAmount());
            assertEquals(14, CropManager.BIOGAS_GENERATOR.getComparatorInputOverride(s.controllerState, s.world, s.controllerPos));
            verify(s.world, never()).updateComparatorOutputLevel(any(BlockPos.class), any());
        } finally {
            restoreBiogas(old);
        }
    }
}
