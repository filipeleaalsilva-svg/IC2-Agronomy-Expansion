package br.cropmanager;

import ic2.api.item.IC2Items;
import ic2.core.block.wiring.TileEntityElectricBatBox;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = "cropmanager_hybrid_fiber_tests", name = "Hybrid Fiber Cable World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class HybridFiberCableWorldChecks {
    private static final BlockPos FIRST = new BlockPos(100047, 140, 100040);
    private static final BlockPos MIDDLE = FIRST.east();
    private static final BlockPos LAST = MIDDLE.east();
    private static final BlockPos SOURCE = FIRST.west();
    private static final BlockPos DESTINATION = LAST.east();
    private static final BlockPos BATBOX = FIRST.down();
    private static final BlockPos SINK = LAST.down();
    private WorldServer world;
    private int elapsed;
    private int stage;
    private int destinationCountBeforeCut;

    @Mod.EventHandler public void started(FMLServerStartedEvent event) {
        if (!Boolean.getBoolean("cropmanager.testHybridFiberOnly")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!"cropmanager-test-world".equals(server.getFolderName()))
            throw new IllegalStateException("Hybrid fiber checks require the disposable test world");
        this.world = server.getWorld(0);
        try {
            build();
            MinecraftForge.EVENT_BUS.register(this);
        } catch (RuntimeException | AssertionError failure) {
            server.initiateShutdown();
            throw failure;
        }
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        CropManager.log.info("Hybrid fiber check passed: {}", message);
    }

    private TileEntityChest chest(BlockPos pos) {
        return (TileEntityChest) world.getTileEntity(pos);
    }

    private HybridFiberCableTile cable(BlockPos pos) {
        return (HybridFiberCableTile) world.getTileEntity(pos);
    }

    private void build() {
        world.setBlockState(SOURCE, Blocks.CHEST.getDefaultState(), 2);
        world.setBlockState(DESTINATION, Blocks.CHEST.getDefaultState(), 2);
        for (BlockPos pos : new BlockPos[] {FIRST, MIDDLE, LAST})
            world.setBlockState(pos, CropManager.HYBRID_FIBER_CABLE.getDefaultState(), 2);
        world.setBlockState(BATBOX, IC2Items.getItemAPI().getBlockState("te", "batbox"), 2);
        TileEntityElectricBatBox source = new TileEntityElectricBatBox();
        world.setTileEntity(BATBOX, source);
        source.setFacing(EnumFacing.UP);
        source.energy.addEnergy(20000);
        world.setBlockState(SINK, CropManager.COMPOSTER.getDefaultState(), 2);

        chest(SOURCE).setInventorySlotContents(0, new ItemStack(Items.IRON_INGOT, 64));
        chest(SOURCE).setInventorySlotContents(1, new ItemStack(Items.GOLD_INGOT, 8));
        for (int i = 0; i < chest(DESTINATION).getSizeInventory(); i++)
            chest(DESTINATION).setInventorySlotContents(i, new ItemStack(Blocks.COBBLESTONE, 64));
        check(cable(FIRST).configure(HybridFiberCableTile.EXTRACT, EnumFacing.WEST),
                "The first cable is an extraction port facing the source inventory");
        check(cable(LAST).configure(HybridFiberCableTile.DELIVER, EnumFacing.EAST)
                        && cable(LAST).setFilter(new ItemStack(Items.IRON_INGOT)),
                "The last cable delivers only matching items");
    }

    @SubscribeEvent public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++elapsed < 48) return;
        elapsed = 0;
        try {
            advanceCheck();
        } catch (RuntimeException | AssertionError failure) {
            CropManager.log.error("HYBRID_FIBER_RUNTIME_FAILED", failure);
            MinecraftForge.EVENT_BUS.unregister(this);
            FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
            throw failure;
        }
    }

    private void advanceCheck() {
        TileEntityChest source = chest(SOURCE);
        TileEntityChest destination = stage == 4 ? null : chest(DESTINATION);
        if (stage == 0) {
            check(source.getStackInSlot(0).getCount() == 64 && source.getStackInSlot(1).getCount() == 8,
                    "A full destination leaves both source stacks intact");
            check(((ComposterTile) world.getTileEntity(SINK)).getEnergy() > 0, "The BatBox supplies real IC2 EU through the hybrid cable");
            ((ComposterTile) world.getTileEntity(SINK)).energy.setEnergyStored(0);
            destination.setInventorySlotContents(0, ItemStack.EMPTY);
        } else if (stage == 1) {
            check(destination.getStackInSlot(0).getItem() == Items.IRON_INGOT && source.getStackInSlot(1).getCount() == 8,
                    "The filter delivers iron and leaves gold untouched");
            int delivered = destination.getStackInSlot(0).getCount();
            check(delivered > 0 && delivered + source.getStackInSlot(0).getCount() == 64
                            && ((ComposterTile) world.getTileEntity(SINK)).getEnergy() > 0,
                    "EU and items moved together with no item gain or loss");
            world.setBlockToAir(MIDDLE);
            ((ComposterTile) world.getTileEntity(SINK)).energy.setEnergyStored(0);
            destinationCountBeforeCut = delivered;
        } else if (stage == 2) {
            check(destination.getStackInSlot(0).getCount() == destinationCountBeforeCut
                            && destinationCountBeforeCut + source.getStackInSlot(0).getCount() == 64,
                    "Breaking the middle cable stops transport without leaving in-flight items");
            // Let IC2 finish any packet already scheduled before the conductor was removed.
            ((ComposterTile) world.getTileEntity(SINK)).energy.setEnergyStored(0);
        } else if (stage == 3) {
            check(((ComposterTile) world.getTileEntity(SINK)).getEnergy() == 0, "Breaking the shared route also interrupts EU");
            world.setBlockState(MIDDLE, CropManager.HYBRID_FIBER_CABLE.getDefaultState(), 2);
            destinationCountBeforeCut = destination.getStackInSlot(0).getCount();
            world.getChunkProvider().queueUnload(world.getChunk(MIDDLE));
            world.getChunkProvider().tick();
        } else if (stage == 4) {
            check(world.getChunkProvider().getLoadedChunk(MIDDLE.getX() >> 4, MIDDLE.getZ() >> 4) == null,
                    "The destination and cable chunk unload while the source remains live");
            check(source.getStackInSlot(0).getCount() + destinationCountBeforeCut == 64,
                    "No item leaves the source while the receiving chunk is unloaded");
            world.getChunk(MIDDLE);
        } else {
            int recovered = destination.getStackInSlot(0).getCount();
            check(recovered > destinationCountBeforeCut && recovered + source.getStackInSlot(0).getCount() == 64,
                    "Reloaded ports resume the persisted filtered route and conserve inventory");
            check(cable(LAST).mode() == HybridFiberCableTile.DELIVER && cable(LAST).face() == EnumFacing.EAST,
                    "The delivery mode and face survive real chunk serialization");
            MinecraftForge.EVENT_BUS.unregister(this);
            for (BlockPos pos : new BlockPos[]{MIDDLE, FIRST, LAST, BATBOX, SINK, SOURCE, DESTINATION}) world.setBlockToAir(pos);
            CropManager.log.info("HYBRID_FIBER_RUNTIME_PASSED");
            FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
        stage++;
    }

}
