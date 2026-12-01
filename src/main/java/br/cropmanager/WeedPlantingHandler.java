package br.cropmanager;

import ic2.api.crops.Crops;
import ic2.core.crop.TileEntityCrop;
import javax.annotation.Nullable;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Allows planting the native IC2 Weed item ({@code ic2:crop_res#weed}) directly onto empty single
 * IC2 crop sticks so players can run dedicated Weed plots with an offset Biogas Weeder to mass-produce
 * IC2 Fertilizer.
 */
@Mod.EventBusSubscriber(modid = CropManager.ID)
public final class WeedPlantingHandler {
    private WeedPlantingHandler() {}

    public static boolean canPlantWeed(ItemStack stack, @Nullable TileEntityCrop crop) {
        if (Crops.weed == null || stack == null || stack.isEmpty() || crop == null) return false;
        if (!WeederTile.isWeedItem(stack)) return false;
        if (crop.getCrop() != null || crop.isCrossingBase() || crop.getStorageWeedEX() > 0) return false;
        return Crops.weed.canGrow(crop);
    }

    public static boolean plantWeed(
            World world,
            BlockPos pos,
            EnumFacing face,
            @Nullable EntityPlayer player,
            ItemStack stack,
            @Nullable TileEntityCrop crop) {
        if (world == null || pos == null || !canPlantWeed(stack, crop)) return false;
        EnumFacing side = face != null ? face : EnumFacing.UP;
        if (player != null && (!player.canPlayerEdit(pos, side, stack) || !world.isBlockModifiable(player, pos))) {
            return false;
        }
        if (world.isRemote) return true;

        crop.reset();
        crop.setCrop(Crops.weed);
        crop.setCurrentSize(1);
        crop.setStatGrowth(1);
        crop.setStatGain(1);
        crop.setStatResistance(1);
        crop.setScanLevel(1);
        crop.dirty = true;
        crop.updateState();
        world.markChunkDirty(pos, crop);
        if (player == null || !player.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        return true;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!WeederTile.isWeedItem(stack)) return;
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        if (world == null || pos == null || !world.isBlockLoaded(pos, false)) return;
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntityCrop)) return;

        EnumFacing face = event.getFace() != null ? event.getFace() : EnumFacing.UP;
        if (plantWeed(world, pos, face, event.getEntityPlayer(), stack, (TileEntityCrop) tile)) {
            if (!world.isRemote) {
                world.playSound(null, pos, SoundEvents.BLOCK_GRASS_PLACE, SoundCategory.BLOCKS, 0.8F, 1.0F);
            }
            event.setCancellationResult(EnumActionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (WeederTile.isWeedItem(event.getItemStack())) {
            event.getToolTip().add(I18n.format("cropmanager.weed_plantable_help"));
        }
    }
}
