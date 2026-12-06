package br.cropmanager;

import ic2.api.tile.IWrenchable;
import ic2.core.item.tool.ItemToolWrench;
import ic2.core.item.tool.ItemToolWrenchNew;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Uses IC2's wrench handling for horizontal machine controllers. */
interface MachineWrench extends IWrenchable {
    static boolean isIc2Wrench(ItemStack stack) {
        return isLegacyWrench(stack) || (stack != null && stack.getItem() instanceof ItemToolWrenchNew);
    }

    static boolean isLegacyWrench(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemToolWrench;
    }

    @Override default EnumFacing getFacing(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == this ? state.getValue(BlockHorizontal.FACING) : null;
    }

    @Override default boolean canSetFacing(World world, BlockPos pos, EnumFacing facing, EntityPlayer player) {
        if (facing == null || !facing.getAxis().isHorizontal() || !canEditForWrench(world, pos, player)
                || facing == getFacing(world, pos)) return false;
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof AgriculturalReservoirTile) return !((AgriculturalReservoirTile) tile).formed;
        return !(tile instanceof StorageMultiblock) || !((StorageMultiblock) tile).isFormed();
    }

    @Override default boolean setFacing(World world, BlockPos pos, EnumFacing facing, EntityPlayer player) {
        if (!canSetFacing(world, pos, facing, player)) return false;
        if (world.isRemote) return true;
        return world.setBlockState(pos, world.getBlockState(pos).withProperty(BlockHorizontal.FACING, facing), 3);
    }

    @Override default boolean wrenchCanRemove(World world, BlockPos pos, EntityPlayer player) {
        if (!canEditForWrench(world, pos, player)) return false;
        // Legacy removal is recognized by the tool in the main hand. Otherwise
        // multiblocks defer removal for vanilla harvesting, which IC2 skips.
        return (!(this instanceof AgriculturalReservoirBlock) && !(world.getTileEntity(pos) instanceof StorageMultiblock))
                || !isLegacyWrench(player.getHeldItemOffhand()) || isLegacyWrench(player.getHeldItemMainhand());
    }

    default boolean canEditForWrench(World world, BlockPos pos, EntityPlayer player) {
        return player != null && world.isBlockLoaded(pos, false) && world.getBlockState(pos).getBlock() == this
                && world.isBlockModifiable(player, pos)
                && player.canPlayerEdit(pos, getFacing(world, pos), player.getHeldItemMainhand());
    }

    @Override default List<ItemStack> getWrenchDrops(World world, BlockPos pos, IBlockState state,
            TileEntity tile, EntityPlayer player, int fortune) {
        if (state.getBlock() != this) return Collections.emptyList();
        ItemStack stack = new ItemStack(state.getBlock());
        // Legacy/electric wrenches pass the old tile after removing the block.
        NBTTagCompound data = null;
        if (tile instanceof AgriculturalReservoirTile) data = ((AgriculturalReservoirTile) tile).writeItemData();
        else if (tile instanceof IndustrialTankTile) data = ((IndustrialTankTile) tile).writeItemData();
        else if (tile instanceof FuelTankTile) data = ((FuelTankTile) tile).writeItemData();
        else if (tile instanceof AgriculturalSiloTile) data = ((AgriculturalSiloTile) tile).writeItemData();
        else if (tile instanceof BiogasGeneratorTile) data = ((BiogasGeneratorTile) tile).writeItemData();
        if (data != null) stack.setTagInfo("BlockEntityTag", data);
        return Collections.singletonList(stack);
    }
}
