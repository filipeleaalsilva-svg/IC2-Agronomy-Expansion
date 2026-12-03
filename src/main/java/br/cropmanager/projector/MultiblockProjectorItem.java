package br.cropmanager.projector;

import br.cropmanager.CropManager;
import br.cropmanager.ManagerConfig;
import br.cropmanager.MultiblockBlueprintStructure.Blueprint;
import br.cropmanager.MultiblockProjectorBuilder;
import br.cropmanager.MultiblockProjectorBuilder.BuildResult;
import br.cropmanager.MultiblockProjectorBuilder.Status;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Holographic multiblock projection & instant-assembly tool inspired by Immersive Engineering's Projector.
 */
public final class MultiblockProjectorItem extends Item {

    public MultiblockProjectorItem() {
        setRegistryName(CropManager.ID, "multiblock_projector");
        setTranslationKey("cropmanager.multiblock_projector");
        setCreativeTab(CropManager.TAB);
        setMaxStackSize(1);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
            EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty() || stack.getItem() != this) return EnumActionResult.PASS;

        if (player.isSpectator()) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        BlockPos targetBase = world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos : pos.offset(facing);
        if (!player.isSneaking()) {
            EnumFacing front = MultiblockProjectorData.effectiveFacing(stack, player);
            MultiblockProjectorData.anchorAt(stack, world.provider.getDimension(), targetBase, front);
            Blueprint bp = MultiblockProjectorData.getBlueprint(stack);
            player.sendStatusMessage(new TextComponentTranslation(
                    "cropmanager.projector.anchored",
                    new TextComponentTranslation(bp.translationKey()),
                    Integer.valueOf(targetBase.getX()),
                    Integer.valueOf(targetBase.getY()),
                    Integer.valueOf(targetBase.getZ())), true);
            return EnumActionResult.SUCCESS;
        }

        // Sneak + right-click on block: instant build
        Blueprint bp = MultiblockProjectorData.getBlueprint(stack);
        BlockPos buildAnchor = targetBase;
        EnumFacing buildFacing = MultiblockProjectorData.effectiveFacing(stack, player);

        if (MultiblockProjectorData.isAnchored(stack)
                && MultiblockProjectorData.getAnchorDim(stack) == world.provider.getDimension()) {
            BlockPos anchored = MultiblockProjectorData.getAnchorPos(stack);
            double maxRange = Math.max(8, ManagerConfig.projectorMaxRange);
            if (anchored != null && player.getDistanceSqToCenter(anchored) <= maxRange * maxRange) {
                buildAnchor = anchored;
                buildFacing = MultiblockProjectorData.getLockedFacing(stack);
            }
        }

        BuildResult result = MultiblockProjectorBuilder.tryInstantBuild(world, player, buildAnchor, buildFacing, bp, hand, facing);
        if (result.status == Status.BUILT || result.status == Status.ALREADY_COMPLETE) {
            MultiblockProjectorData.clearAnchor(stack);
        }
        player.sendStatusMessage(formatBuildMessage(bp, result), true);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSpectator()) return new ActionResult<>(EnumActionResult.PASS, stack);

        if (player.isSneaking()) {
            if (world.isRemote) return new ActionResult<>(EnumActionResult.SUCCESS, stack);
            if (MultiblockProjectorData.isAnchored(stack)) {
                MultiblockProjectorData.clearAnchor(stack);
                player.sendStatusMessage(new TextComponentTranslation("cropmanager.projector.cleared"), true);
            } else {
                Blueprint next = MultiblockProjectorData.cycleBlueprint(stack);
                player.sendStatusMessage(new TextComponentTranslation(
                        "cropmanager.projector.selected",
                        new TextComponentTranslation(next.translationKey()),
                        next.dimensionLabel()), true);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }

        if (world.isRemote) {
            CropManager.proxy.openProjectorGui(hand);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    public static ITextComponent formatBuildMessage(Blueprint bp, BuildResult result) {
        switch (result.status) {
            case BUILT:
                return new TextComponentTranslation("cropmanager.projector.built",
                        new TextComponentTranslation(bp.translationKey()));
            case ALREADY_COMPLETE:
                return new TextComponentTranslation("cropmanager.projector.already_complete",
                        new TextComponentTranslation(bp.translationKey()));
            case DISABLED:
                return new TextComponentTranslation("cropmanager.projector.disabled");
            case NO_PERMISSION:
                return new TextComponentTranslation("cropmanager.projector.no_permission");
            case OUT_OF_BOUNDS:
            case UNLOADED:
                return new TextComponentTranslation("cropmanager.projector.out_of_bounds");
            case OBSTRUCTED:
                return new TextComponentTranslation("cropmanager.projector.obstructed",
                        Integer.valueOf(result.conflictCount));
            case ENTITY_BLOCKING:
                return new TextComponentTranslation("cropmanager.projector.entity_blocking");
            case MISSING_ITEMS:
                if (!result.missingItems.isEmpty()) {
                    Map.Entry<Block, Integer> first = result.missingItems.entrySet().iterator().next();
                    return new TextComponentTranslation("cropmanager.projector.missing_items",
                            first.getValue(),
                            new TextComponentTranslation(first.getKey().getTranslationKey() + ".name"));
                }
                return new TextComponentTranslation("cropmanager.projector.no_permission");
            default:
                return new TextComponentTranslation("cropmanager.projector.no_permission");
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        Blueprint bp = MultiblockProjectorData.getBlueprint(stack);
        tooltip.add(net.minecraft.client.resources.I18n.format(
                "cropmanager.projector.tooltip.selected",
                net.minecraft.client.resources.I18n.format(bp.translationKey()),
                bp.dimensionLabel()));
        if (MultiblockProjectorData.isAnchored(stack)) {
            BlockPos pos = MultiblockProjectorData.getAnchorPos(stack);
            if (pos != null) {
                tooltip.add(net.minecraft.client.resources.I18n.format(
                        "cropmanager.projector.tooltip.anchored",
                        Integer.valueOf(pos.getX()),
                        Integer.valueOf(pos.getY()),
                        Integer.valueOf(pos.getZ())));
            }
        }
        tooltip.add(net.minecraft.client.resources.I18n.format("cropmanager.multiblock_projector_help"));
    }
}
