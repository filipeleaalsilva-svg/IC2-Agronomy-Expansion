package br.cropmanager;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Ghost-slot filter items for the Universal Fiber Cable (Basic/Advanced/Limit Item, Basic/Advanced Fluid).
 * Right-clicking in hand opens the filter configuration GUI (ID 35).
 */
public final class CableFilterItem extends Item {
    static final int GUI = 35;

    final String id;
    final CableFilterData.FilterKind kind;

    CableFilterItem(String id, CableFilterData.FilterKind kind) {
        this.id = id;
        this.kind = kind;
        setRegistryName(CropManager.ID, id);
        setTranslationKey("cropmanager." + id);
        setCreativeTab(CropManager.TAB);
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote) {
            int slotIndex = hand == EnumHand.MAIN_HAND ? player.inventory.currentItem : 40;
            player.openGui(CropManager.instance, GUI, world, slotIndex, 0, 0);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
            net.minecraft.client.util.ITooltipFlag flag) {
        tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager." + id + "_help"));
    }
}
