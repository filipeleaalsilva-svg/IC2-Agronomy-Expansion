package br.cropmanager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;

@Mod(modid = "cropmanager_hydroponic_tests", name = "Hydroponic Chamber World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class HydroponicWorldChecks {
    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) {
        boolean onlyHydroponic = Boolean.getBoolean("cropmanager.testHydroponicOnly");
        if (!onlyHydroponic && !Boolean.getBoolean("cropmanager.testWorld")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        check("cropmanager-test-world".equals(server.getFolderName()), "requires the disposable test world");
        try {
            checkColumn(server.getWorld(0));
            CropManager.log.info("HYDROPONIC_WORLD_TESTS_PASSED");
        } finally {
            if (onlyHydroponic) server.initiateShutdown();
        }
    }

    private static void checkColumn(WorldServer world) {
        BlockPos pos = new BlockPos(100061, 120, 100061);
        world.getChunk(pos);
        ManagerBlock block = CropManager.HYDROPONIC_CHAMBER;
        IBlockState base = block.getDefaultState();
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2);
        AxisAlignedBB area = new AxisAlignedBB(pos).grow(2, 3, 2);
        for (int height = 0; height < 2; height++) world.setBlockToAir(pos.up(height));
        try {
            for (int height = 1; height <= 1; height++) {
                world.setBlockState(pos.up(height), Blocks.STONE.getDefaultState());
                check(!world.mayPlace(block, pos, false, EnumFacing.UP, player), "obstructed placement at +" + height);
                world.setBlockToAir(pos.up(height));
            }
            for (int height = 0; height < 2; height++) {
                check(world.mayPlace(block, pos, false, EnumFacing.UP, player), "clear placement");
                world.setBlockState(pos, base);
                check(HydroponicChamberPartBlock.isPartAt(world, pos.up(), 1)
                        && world.isAirBlock(pos.up(2)), "integrated column");

                HydroponicChamberTile tile = (HydroponicChamberTile) world.getTileEntity(pos);
                check(tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null) != null,
                        "item capability");
                check(tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.EAST)
                        .fill(new FluidStack(FluidRegistry.WATER, 2000), true) == 2000, "water input");
                tile.inventory.setStackInSlot(HydroponicChamberTile.SLOT_SEED, new ItemStack(CropManager.WEED_SEED));
                for (int packet = 0; packet < 100; packet++) {
                    tile.energySink().injectEnergy(EnumFacing.WEST, 100, 100);
                }
                tile.update();
                check("hydroponic_no_soil".equals(tile.condition) && tile.energy.getEnergyStored() == 10000,
                        "empty soil slot stalls without spending energy");

                EquipmentContainer container = new EquipmentContainer(player.inventory, tile);
                check(container.canInteractWith(player), "container accessible from nearby");
                player.inventory.setInventorySlotContents(9, new ItemStack(Blocks.DIRT, 4));
                check(!container.transferStackInSlot(player, container.machineSlots).isEmpty()
                        && player.inventory.getStackInSlot(9).getCount() == 3, "shift-click inserts exactly one soil block");
                player.inventory.setInventorySlotContents(9, ItemStack.EMPTY);
                tile.update();
                check(tile.progress > 0 && tile.energy.getEnergyStored() < 10000, "work uses EU with soil");
                check(world.getBlockState(pos.up()).getValue(HydroponicChamberPartBlock.ACTIVE), "active lamp");

                NBTTagCompound saved = tile.writeToNBT(new NBTTagCompound());
                HydroponicChamberTile loaded = (HydroponicChamberTile) net.minecraft.tileentity.TileEntity.create(world, saved);
                check(loaded != null && loaded.activeSoilBlock() == Blocks.DIRT && loaded.activeCrop() == tile.activeCrop()
                        && loaded.progress == tile.progress && loaded.water.getFluidAmount() == 2000, "NBT round trip");

                BlockPos target = pos.up(height);
                IBlockState targetState = world.getBlockState(target);
                boolean removed = height == 0 ? world.destroyBlock(target, true)
                        : targetState.getBlock().removedByPlayer(targetState, world, target, player, true);
                check(removed && world.isAirBlock(pos) && world.isAirBlock(pos.up()) && world.isAirBlock(pos.up(2)),
                        "breaking level " + height + " removes the column");
                check(countDrops(world, area, Item.getItemFromBlock(block)) == 1
                        && countDrops(world, area, Item.getItemFromBlock(Blocks.DIRT)) == 1
                        && countDrops(world, area, CropManager.WEED_SEED) == 1, "one set of drops");
                for (EntityItem entity : world.getEntitiesWithinAABB(EntityItem.class, area)) entity.setDead();
            }
        } finally {
            world.setBlockToAir(pos);
            for (EntityItem entity : world.getEntitiesWithinAABB(EntityItem.class, area)) entity.setDead();
        }
    }

    private static int countDrops(WorldServer world, AxisAlignedBB area, Item item) {
        int count = 0;
        for (EntityItem entity : world.getEntitiesWithinAABB(EntityItem.class, area)) {
            if (!entity.isDead && entity.getItem().getItem() == item) count += entity.getItem().getCount();
        }
        return count;
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError("Hydroponic Chamber: " + message);
    }
}
