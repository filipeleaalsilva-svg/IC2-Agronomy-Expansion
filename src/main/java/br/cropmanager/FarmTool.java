package br.cropmanager;

import ic2.core.crop.TileEntityCrop;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

public final class FarmTool extends Item {
    public FarmTool(String name) {
        setRegistryName(CropManager.ID, name); setTranslationKey("cropmanager." + name);
        setCreativeTab(CropManager.TAB); setMaxStackSize(1);
    }
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override public void addInformation(ItemStack stack, World world, java.util.List<String> tooltip, net.minecraft.client.util.ITooltipFlag flag) {
        tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.probe_link_help"));
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("Linked")) {
            BlockPos linked = BlockPos.fromLong(tag.getLong("Linked"));
            tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.probe_target_tip", linked.getX(), linked.getY(), linked.getZ(), tag.getInteger("Dimension")));
        }
    }
    private static void tell(EntityPlayer player, String key) { player.sendMessage(new TextComponentTranslation("cropmanager." + key)); }
    @Override public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side, float x, float y, float z, EnumHand hand) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof ManagerTile && !((ManagerTile) tile).advanced) {
            if (!world.isRemote && player.isSneaking()) tell(player, "probe_basic_unsupported");
            return player.isSneaking() ? EnumActionResult.SUCCESS : EnumActionResult.PASS;
        }
        boolean machineTarget = MachineManagerTile.supports(tile);
        if (machineTarget && !player.isSneaking()) return EnumActionResult.PASS;
        if (!(machineTarget || tile instanceof MachineManagerTile || MonitorTile.supported(tile)
                || tile instanceof MonitorTile || tile instanceof TileEntityCrop)) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        if (!player.canPlayerEdit(pos, side, player.getHeldItem(hand)) || !world.isBlockModifiable(player, pos)) return EnumActionResult.FAIL;
        ItemStack stack = player.getHeldItem(hand);
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        if (machineTarget) {
            tag.setLong("Linked", pos.toLong());
            tag.setInteger("Dimension", world.provider.getDimension());
            tag.setBoolean("LinkedMachine", true);
            tag.setInteger("LinkSide", side.getIndex());
            tag.removeTag("LinkedTank");
            tag.removeTag("LinkedGreenhouse");
            stack.setTagCompound(tag);
            tell(player, "probe_linked");
        } else if (tile instanceof MachineManagerTile) {
            int dimension = tag.getInteger("Dimension");
            BlockPos target = BlockPos.fromLong(tag.getLong("Linked"));
            int face = tag.getInteger("LinkSide");
            boolean linked = tag.getBoolean("LinkedMachine") && tag.hasKey("Linked", 4)
                    && face >= 0 && face < EnumFacing.values().length && dimension == world.provider.getDimension()
                    && world.isBlockLoaded(target, false) && world.isBlockModifiable(player, target)
                    && player.canPlayerEdit(target, EnumFacing.byIndex(face), stack)
                    && ((MachineManagerTile) tile).link(target, dimension);
            tell(player, linked ? "machine_manager_linked" : "machine_manager_link_failed");
        } else if (MonitorTile.supported(tile)) {
            if (player.isSneaking()) {
                tag.setLong("Linked", pos.toLong());
                tag.setInteger("Dimension", world.provider.getDimension());
                tag.setBoolean("LinkedTank", MonitorTile.isTankTarget(tile));
                tag.setBoolean("LinkedGreenhouse", tile instanceof GreenhouseHeaterTile);
                tag.removeTag("LinkedMachine");
                stack.setTagCompound(tag);
                tell(player, "probe_linked");
            }
            else tell(player, "probe_link_help");
        } else if (tile instanceof MonitorTile) {
            if (!tag.hasKey("Linked") || tag.getBoolean("LinkedMachine")) tell(player, "probe_link_help");
            else {
                ((MonitorTile) tile).link(BlockPos.fromLong(tag.getLong("Linked")), tag.getInteger("Dimension"),
                        tag.getBoolean("LinkedTank"), tag.getBoolean("LinkedGreenhouse"));
                tell(player, "monitor_linked");
            }
        } else if (tile instanceof TileEntityCrop) {
            NBTTagCompound data = cropReadout((TileEntityCrop)tile);
            ManagerNetwork.CHANNEL.sendTo(new ManagerNetwork.Readout(data), (EntityPlayerMP)player);
        }
        return EnumActionResult.SUCCESS;
    }
    static NBTTagCompound cropReadout(TileEntityCrop crop) {
        NBTTagCompound data = new NBTTagCompound();
            boolean known = crop.getScanLevel() >= 4;
            data.setBoolean("Analyzed", known);
            data.setString("Species", crop.getCrop() != null && crop.getScanLevel() >= 1 ? crop.getCrop().getOwner() + ":" + crop.getCrop().getId() : "?");
            data.setInteger("Size", crop.getCurrentSize()); data.setInteger("MaxSize", crop.getCrop() == null ? 0 : crop.getCrop().getMaxSize());
            data.setInteger("Water", crop.getStorageWater()); data.setInteger("Nutrients", crop.getStorageNutrients()); data.setInteger("Weed", crop.getStorageWeedEX());
            data.setInteger("Catalyzed", FertilizerItem.catalyzedCharges(crop));
            data.setInteger("Light", crop.getLightLevel()); data.setInteger("Humidity", crop.getTerrainHumidity()); data.setInteger("TerrainNutrients", crop.getTerrainNutrients()); data.setInteger("Air", crop.getTerrainAirQuality());
            if (known) data.setIntArray("Stats", new int[] {crop.getStatGrowth(), crop.getStatGain(), crop.getStatResistance()});
        return data;
    }
}
