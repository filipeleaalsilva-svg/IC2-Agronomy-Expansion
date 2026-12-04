package br.cropmanager;

import ic2.api.info.Info;
import ic2.api.item.IC2Items;
import ic2.api.item.IItemAPI;
import ic2.core.ref.FluidName;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.ArgumentMatchers;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * Headless Archetype C tests for the expanded Industrial Mixer recipes:
 * Hops -> Biogas, Oil Berry -> Crude Oil, solid slot automation, and 9->17 slot NBT migration.
 */
public final class IndustrialMixerRecipeTest {
    private static Object previousIc2Available;
    private static Object previousIc2Items;
    private static Fluid previousBiogasFluid;
    private static Capability<IItemHandler> previousItemCap;
    private static Capability<IFluidHandler> previousFluidCap;
    private static Item hopsItem;
    private static Item oilBerryItem;

    @SuppressWarnings("unchecked")
    @BeforeClass
    public static void setup() throws ReflectiveOperationException {
        Bootstrap.register();

        Field ic2Avail = Info.class.getDeclaredField("ic2Available");
        ic2Avail.setAccessible(true);
        previousIc2Available = ic2Avail.get(null);
        ic2Avail.set(null, Boolean.FALSE);

        if (!FluidRegistry.isFluidRegistered(CropManager.DILUTED_REDSTONE.getName())) {
            FluidRegistry.registerFluid(CropManager.DILUTED_REDSTONE);
        }
        if (!FluidRegistry.isFluidRegistered(CropManager.GRIN_EXTRACT.getName())) {
            FluidRegistry.registerFluid(CropManager.GRIN_EXTRACT);
        }
        if (!FluidRegistry.isFluidRegistered("crude_oil")) {
            FluidRegistry.registerFluid(new Fluid("crude_oil",
                    new ResourceLocation("cropmanager", "blocks/fluid_still"),
                    new ResourceLocation("cropmanager", "blocks/fluid_flow")));
        }

        Field biogasField = FluidName.class.getDeclaredField("instance");
        biogasField.setAccessible(true);
        previousBiogasFluid = (Fluid) biogasField.get(FluidName.biogas);
        if (!FluidName.biogas.hasInstance()) {
            Fluid biogas = FluidRegistry.getFluid("ic2biogas");
            if (biogas == null) {
                biogas = new Fluid("ic2biogas",
                        new ResourceLocation("ic2", "blocks/fluid/biogas_still"),
                        new ResourceLocation("ic2", "blocks/fluid/biogas_flow"));
                FluidRegistry.registerFluid(biogas);
            }
            FluidName.biogas.setInstance(biogas);
        }

        hopsItem = registerTestItem("mixer_test_hops");
        oilBerryItem = registerTestItem("mixer_test_oil_berry");

        Field apiField = IC2Items.class.getDeclaredField("instance");
        apiField.setAccessible(true);
        previousIc2Items = apiField.get(null);
        IItemAPI testApi = mock(IItemAPI.class);
        when(testApi.getItemStack("crop_res", "hops")).thenAnswer(inv -> new ItemStack(hopsItem));
        when(testApi.getItemStack("crop_res", "oil_berry")).thenAnswer(inv -> new ItemStack(oilBerryItem));
        apiField.set(null, testApi);

        Field itemField = CapabilityItemHandler.class.getDeclaredField("ITEM_HANDLER_CAPABILITY");
        itemField.setAccessible(true);
        previousItemCap = (Capability<IItemHandler>) itemField.get(null);
        Capability<IItemHandler> itemCap = mock(Capability.class);
        when(itemCap.cast(ArgumentMatchers.any())).thenAnswer(inv -> inv.getArgument(0));
        itemField.set(null, itemCap);

        TestCapabilityHelper.ensureFluidCapabilities();
        Field fluidField = CapabilityFluidHandler.class.getDeclaredField("FLUID_HANDLER_CAPABILITY");
        fluidField.setAccessible(true);
        previousFluidCap = (Capability<IFluidHandler>) fluidField.get(null);
        Capability<IFluidHandler> fluidCap = mock(Capability.class);
        when(fluidCap.cast(ArgumentMatchers.any())).thenAnswer(inv -> inv.getArgument(0));
        fluidField.set(null, fluidCap);

        IndustrialMixerRecipe.clearCacheForTests();
    }

    private static Item registerTestItem(String name) {
        ResourceLocation key = new ResourceLocation("cropmanager_test", name);
        Item existing = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(key);
        if (existing != null) return existing;
        Item item = new Item().setRegistryName(key);
        net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.register(item);
        return item;
    }

    @AfterClass
    public static void tearDown() throws ReflectiveOperationException {
        Field ic2Avail = Info.class.getDeclaredField("ic2Available");
        ic2Avail.setAccessible(true);
        ic2Avail.set(null, previousIc2Available);

        Field apiField = IC2Items.class.getDeclaredField("instance");
        apiField.setAccessible(true);
        apiField.set(null, previousIc2Items);

        Field biogasField = FluidName.class.getDeclaredField("instance");
        biogasField.setAccessible(true);
        biogasField.set(FluidName.biogas, previousBiogasFluid);

        Field itemField = CapabilityItemHandler.class.getDeclaredField("ITEM_HANDLER_CAPABILITY");
        itemField.setAccessible(true);
        itemField.set(null, previousItemCap);

        Field fluidField = CapabilityFluidHandler.class.getDeclaredField("FLUID_HANDLER_CAPABILITY");
        fluidField.setAccessible(true);
        fluidField.set(null, previousFluidCap);
    }

    private static WeedExFabricatorTile createFormedMixer() {
        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        Map<BlockPos, TileEntity> tiles = new HashMap<>();
        World world = mock(World.class);
        when(world.getHeight()).thenReturn(256);
        when(world.isBlockLoaded(any(BlockPos.class), anyBoolean())).thenReturn(true);
        when(world.getBlockState(any(BlockPos.class))).thenAnswer(inv -> {
            IBlockState s = blocks.get(inv.getArgument(0));
            return s != null ? s : Blocks.AIR.getDefaultState();
        });
        when(world.getTileEntity(any(BlockPos.class))).thenAnswer(inv -> tiles.get(inv.getArgument(0)));
        when(world.setBlockState(any(BlockPos.class), any(IBlockState.class), anyInt())).thenAnswer(inv -> {
            blocks.put(inv.getArgument(0), inv.getArgument(1));
            return true;
        });

        BlockPos pos = new BlockPos(10, 64, 10);
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 0 && z == 0) continue;
                BlockPos casingPos = IndustrialMixerStructure.cell(pos, EnumFacing.NORTH, x, z, 0);
                blocks.put(casingPos, CropManager.INDUSTRIAL_MIXER_CASING.getDefaultState());
                StorageCasingTile casing = new StorageCasingTile();
                casing.setWorld(world);
                casing.setPos(casingPos);
                tiles.put(casingPos, casing);
            }
        }
        blocks.put(pos, CropManager.WEED_EX_FABRICATOR.getDefaultState().withProperty(ManagerBlock.FACING, EnumFacing.NORTH));
        WeedExFabricatorTile mixer = new WeedExFabricatorTile();
        mixer.setWorld(world);
        mixer.setPos(pos);
        tiles.put(pos, mixer);
        mixer.validateStructureNow();
        assertTrue(mixer.isFormed());
        return mixer;
    }

    @Test
    public void hopsAndWaterProduceBiogas() {
        WeedExFabricatorTile mixer = createFormedMixer();
        IFluidHandler fluids = mixer.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
        IItemHandler items = mixer.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
        assertNotNull(fluids);
        assertNotNull(items);

        assertEquals(1000, fluids.fill(new FluidStack(FluidRegistry.WATER, 1000), true));
        assertTrue(items.insertItem(WeedExFabricatorTile.ITEM_IN_START, new ItemStack(hopsItem, 4), false).isEmpty());

        assertFalse(items.insertItem(WeedExFabricatorTile.ITEM_IN_START, new ItemStack(Items.STICK), false).isEmpty());
        assertTrue(items.extractItem(WeedExFabricatorTile.ITEM_IN_START, 1, false).isEmpty());

        mixer.energy.setEnergyStored(100 * 5.0);
        for (int i = 0; i < 100; i++) {
            mixer.update();
        }

        assertEquals(0, mixer.diluted.getFluidAmount());
        assertTrue(mixer.inventory.getStackInSlot(WeedExFabricatorTile.ITEM_IN_START).isEmpty());
        assertNotNull(mixer.weed.getFluid());
        assertEquals(FluidName.biogas.getInstance(), mixer.weed.getFluid().getFluid());
        assertEquals(1000, mixer.weed.getFluidAmount());

        NBTTagCompound gui = mixer.guiState();
        WeedExFabricatorTile client = new WeedExFabricatorTile();
        client.acceptGuiState(gui);
        assertNotNull(client.weed.getFluid());
        assertEquals(FluidName.biogas.getInstance(), client.weed.getFluid().getFluid());
        assertEquals(1000, client.weed.getFluidAmount());
    }

    @Test
    public void registeredIeRecipeRequiresCorrectFluidTagAndConsumesSplitIngredients() {
        FluidStack input = new FluidStack(FluidRegistry.WATER, 250);
        input.tag = new NBTTagCompound();
        input.tag.setString("Potion", "minecraft:awkward");
        FluidStack output = input.copy();
        output.tag.setString("Potion", "minecraft:healing");
        blusunrize.immersiveengineering.api.crafting.MixerRecipe recipe =
                blusunrize.immersiveengineering.api.crafting.MixerRecipe.addRecipe(output, input,
                        new Object[]{new ItemStack(Items.SUGAR, 2)}, 2400);
        try {
            ImmersiveMixerCompat.load();
            WeedExFabricatorTile mixer = createFormedMixer();
            mixer.inventory.setStackInSlot(9, new ItemStack(Items.SUGAR));
            mixer.inventory.setStackInSlot(10, new ItemStack(Items.SUGAR));
            mixer.energy.setEnergyStored(600);
            mixer.diluted.fill(new FluidStack(FluidRegistry.WATER, 250), true);
            mixer.update();
            assertEquals(0, mixer.progress);
            mixer.diluted.setFluid(input.copy());
            for (int tick = 0; tick < 110; tick++) mixer.update();
            assertEquals(120, mixer.guiState().getInteger("Duration"));
            NBTTagCompound saved = mixer.writeToNBT(new NBTTagCompound());
            mixer.readFromNBT(saved);
            assertEquals(110, mixer.progress);
            for (int tick = 110; tick < 120; tick++) mixer.update();
            assertTrue(output.isFluidStackIdentical(mixer.weed.getFluid()));
            assertTrue(mixer.inventory.getStackInSlot(9).isEmpty());
            assertTrue(mixer.inventory.getStackInSlot(10).isEmpty());
            assertEquals(0, mixer.diluted.getFluidAmount());
        } finally {
            blusunrize.immersiveengineering.api.crafting.MixerRecipe.recipeList.remove(recipe);
            IndustrialMixerRecipe.clearCacheForTests();
        }
    }

    @Test
    public void oilBerryProducesCrudeOil() {
        WeedExFabricatorTile mixer = createFormedMixer();
        IItemHandler items = mixer.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.NORTH);
        assertNotNull(items);
        assertTrue(items.insertItem(WeedExFabricatorTile.ITEM_IN_START + 1, new ItemStack(oilBerryItem, 4), false).isEmpty());

        mixer.energy.setEnergyStored(100 * 5.0);
        for (int i = 0; i < 100; i++) {
            mixer.update();
        }

        assertTrue(mixer.inventory.getStackInSlot(WeedExFabricatorTile.ITEM_IN_START + 1).isEmpty());
        assertNotNull(mixer.weed.getFluid());
        assertEquals(IndustrialMixerRecipe.resolveCrudeOilFluid(), mixer.weed.getFluid().getFluid());
        assertEquals(500, mixer.weed.getFluidAmount());
    }

    @Test
    public void migratesNineSlotInventoryWithoutLosingItems() {
        NBTTagCompound tag = new NBTTagCompound();
        ItemStackHandler legacy9 = new ItemStackHandler(9);
        legacy9.setStackInSlot(3, new ItemStack(Items.BUCKET));
        tag.setTag("Inventory", legacy9.serializeNBT());
        tag.setInteger("Duration", 100);

        WeedExFabricatorTile tile = new WeedExFabricatorTile();
        tile.readFromNBT(tag);
        assertEquals(17, tile.inventory.getSlots());
        assertEquals(Items.BUCKET, tile.inventory.getStackInSlot(WeedExFabricatorTile.CONTAINER_OUT).getItem());
    }
}
