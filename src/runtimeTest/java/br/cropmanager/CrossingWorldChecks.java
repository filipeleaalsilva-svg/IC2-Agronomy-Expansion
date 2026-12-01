package br.cropmanager;

import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.api.item.IC2Items;
import ic2.core.crop.TileEntityCrop;
import ic2.core.ref.ItemName;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;

/** Invoke with stages 0..3 in consecutive boots of the same disposable save. */
@Mod(modid = "cropmanager_crossing_checks", name = "Crossing Tool World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class CrossingWorldChecks {
    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    private static TileEntityCrop place(WorldServer world, BlockPos pos) {
        world.setBlockToAir(pos);
        world.setBlockState(pos.down(), Blocks.FARMLAND.getDefaultState());
        world.setBlockState(pos, IC2Items.getItemAPI().getBlockState("te", "crop"));
        TileEntityCrop crop = new TileEntityCrop();
        world.setTileEntity(pos, crop);
        return crop;
    }

    @Mod.EventHandler public void started(FMLServerStartedEvent event) {
        int stage = Integer.getInteger("cropmanager.crossingStage", -1);
        if (stage < 0) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        check("cropmanager-test-world".equals(server.getFolderName()), "Requires disposable save");
        WorldServer world = server.getWorld(0);
        BlockPos target = new BlockPos(45, 82, 45);
        CropCard wheat = Crops.instance.getCropCard("ic2", "wheat");
        try {
            if (stage == 0) {
                TileEntityCrop crop = place(world, target);
                crop.setCrossingBase(true);
                for (EnumFacing side : EnumFacing.HORIZONTALS) {
                    TileEntityCrop parent = place(world, target.offset(side));
                    parent.setCrop(wheat);
                    parent.setCurrentSize(wheat.getMaxSize());
                    parent.markDirty();
                }
                ItemStack tool = new ItemStack(CropManager.CROSSING_TOOL);
                check("linked".equals(CrossingTool.useOnCrop(tool, crop)), "Initial link");
                crop.markDirty();
                CrossingTool.supplies(tool).insertItem(4, new ItemStack(ItemName.crop_stick.getInstance(), 3), false);
                world.setBlockState(target.up(3), Blocks.CHEST.getDefaultState());
                ((TileEntityChest) world.getTileEntity(target.up(3))).setInventorySlotContents(0, tool);
            } else {
                TileEntityChest chest = (TileEntityChest) world.getTileEntity(target.up(3));
                ItemStack tool = chest.getStackInSlot(0);
                TileEntityCrop crop = (TileEntityCrop) world.getTileEntity(target);
                for (int tick = 0; tick < 10000 && crop.getCrop() == null; tick++) {
                    crop.setStorageWeedEX(100);
                    crop.performTick();
                }
                check(crop.getCrop() != null && crop.getCrop() != Crops.weed, "IC2 produced a cross");
                crop.setCurrentSize(crop.getCrop().getMaxSize());
                check("rearmed".equals(CrossingTool.useOnCrop(tool, crop)), "Harvest after reload " + stage);
                check(crop.getCrop() == null && crop.isCrossingBase(), "Empty double sticks after pick");
                check(CrossingTool.supplies(tool).getStackInSlot(4).getCount() == 3 - stage, "One stick per cycle");
                chest.markDirty();
                if (stage == 3) {
                    TileEntityCrop replacement = place(world, target);
                    replacement.setCrop(wheat);
                    replacement.setCurrentSize(wheat.getMaxSize());
                    check("wrong_target".equals(CrossingTool.useOnCrop(tool, replacement)), "Replacement inherited link");
                }
            }
            CropManager.log.info("CROSSING_STAGE_PASSED {}", stage);
        } finally {
            server.initiateShutdown();
        }
    }
}
