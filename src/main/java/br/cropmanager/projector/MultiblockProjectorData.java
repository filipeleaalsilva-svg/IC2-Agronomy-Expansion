package br.cropmanager.projector;

import br.cropmanager.MultiblockBlueprintStructure;
import br.cropmanager.MultiblockBlueprintStructure.Blueprint;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/**
 * NBT persistence and clamping helpers for {@link MultiblockProjectorItem}.
 */
public final class MultiblockProjectorData {
    private static final String TAG_BLUEPRINT = "Blueprint";
    private static final String TAG_ROT_STEPS = "RotSteps";
    private static final String TAG_LOCKED_FACING = "LockedFacing";
    private static final String TAG_VIEW_LAYER = "ViewLayer";
    private static final String TAG_ANCHORED = "Anchored";
    private static final String TAG_ANCHOR_X = "AnchorX";
    private static final String TAG_ANCHOR_Y = "AnchorY";
    private static final String TAG_ANCHOR_Z = "AnchorZ";
    private static final String TAG_ANCHOR_DIM = "AnchorDim";

    private MultiblockProjectorData() {}

    private static NBTTagCompound ensureTag(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        return stack.getTagCompound();
    }

    public static Blueprint getBlueprint(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTagCompound()) {
            return Blueprint.AGRICULTURAL_RESERVOIR;
        }
        return Blueprint.byId(stack.getTagCompound().getString(TAG_BLUEPRINT));
    }

    public static void setBlueprint(ItemStack stack, Blueprint blueprint) {
        if (stack == null || stack.isEmpty()) return;
        Blueprint bp = blueprint == null ? Blueprint.AGRICULTURAL_RESERVOIR : blueprint;
        NBTTagCompound tag = ensureTag(stack);
        tag.setString(TAG_BLUEPRINT, bp.id);
        int clampedLayer = clampLayer(bp, getViewLayer(stack));
        tag.setInteger(TAG_VIEW_LAYER, clampedLayer);
    }

    public static Blueprint cycleBlueprint(ItemStack stack) {
        Blueprint next = getBlueprint(stack).next();
        setBlueprint(stack, next);
        setViewLayer(stack, -1);
        return next;
    }

    public static int getRotSteps(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTagCompound()) return 0;
        return stack.getTagCompound().getInteger(TAG_ROT_STEPS) & 3;
    }

    public static void setRotSteps(ItemStack stack, int steps) {
        if (stack == null || stack.isEmpty()) return;
        ensureTag(stack).setInteger(TAG_ROT_STEPS, steps & 3);
    }

    public static EnumFacing getLockedFacing(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTagCompound()) return EnumFacing.NORTH;
        int idx = stack.getTagCompound().getInteger(TAG_LOCKED_FACING);
        return EnumFacing.byHorizontalIndex(idx & 3);
    }

    public static void setLockedFacing(ItemStack stack, EnumFacing facing) {
        if (stack == null || stack.isEmpty()) return;
        EnumFacing safe = MultiblockBlueprintStructure.sanitizeFacing(facing);
        ensureTag(stack).setInteger(TAG_LOCKED_FACING, safe.getHorizontalIndex());
    }

    public static int getViewLayer(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTagCompound()
                || !stack.getTagCompound().hasKey(TAG_VIEW_LAYER)) {
            return -1;
        }
        Blueprint bp = getBlueprint(stack);
        return clampLayer(bp, stack.getTagCompound().getInteger(TAG_VIEW_LAYER));
    }

    public static void setViewLayer(ItemStack stack, int layer) {
        if (stack == null || stack.isEmpty()) return;
        Blueprint bp = getBlueprint(stack);
        ensureTag(stack).setInteger(TAG_VIEW_LAYER, clampLayer(bp, layer));
    }

    private static int clampLayer(Blueprint bp, int layer) {
        if (layer < 0) return -1;
        int max = Math.max(0, bp.height - 1);
        return Math.min(max, layer);
    }

    public static boolean isAnchored(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasTagCompound()
                && stack.getTagCompound().getBoolean(TAG_ANCHORED);
    }

    @Nullable
    public static BlockPos getAnchorPos(ItemStack stack) {
        if (!isAnchored(stack)) return null;
        NBTTagCompound tag = stack.getTagCompound();
        return new BlockPos(tag.getInteger(TAG_ANCHOR_X), tag.getInteger(TAG_ANCHOR_Y), tag.getInteger(TAG_ANCHOR_Z));
    }

    public static int getAnchorDim(ItemStack stack) {
        if (!isAnchored(stack)) return 0;
        return stack.getTagCompound().getInteger(TAG_ANCHOR_DIM);
    }

    public static void anchorAt(ItemStack stack, int dim, BlockPos pos, EnumFacing facing) {
        if (stack == null || stack.isEmpty() || pos == null) return;
        NBTTagCompound tag = ensureTag(stack);
        tag.setBoolean(TAG_ANCHORED, true);
        tag.setInteger(TAG_ANCHOR_DIM, dim);
        tag.setInteger(TAG_ANCHOR_X, pos.getX());
        tag.setInteger(TAG_ANCHOR_Y, pos.getY());
        tag.setInteger(TAG_ANCHOR_Z, pos.getZ());
        tag.setInteger(TAG_LOCKED_FACING, MultiblockBlueprintStructure.sanitizeFacing(facing).getHorizontalIndex());
    }

    public static void clearAnchor(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTagCompound()) return;
        NBTTagCompound tag = stack.getTagCompound();
        tag.removeTag(TAG_ANCHORED);
        tag.removeTag(TAG_ANCHOR_X);
        tag.removeTag(TAG_ANCHOR_Y);
        tag.removeTag(TAG_ANCHOR_Z);
        tag.removeTag(TAG_ANCHOR_DIM);
    }

    public static EnumFacing effectiveFacing(ItemStack stack, @Nullable EntityPlayer player) {
        if (isAnchored(stack)) {
            return getLockedFacing(stack);
        }
        EnumFacing base = player != null ? player.getHorizontalFacing().getOpposite() : EnumFacing.NORTH;
        int steps = getRotSteps(stack);
        for (int i = 0; i < steps; i++) {
            base = base.rotateY();
        }
        return base;
    }

    public static EnumFacing rotateClockwise(ItemStack stack) {
        if (isAnchored(stack)) {
            EnumFacing next = getLockedFacing(stack).rotateY();
            setLockedFacing(stack, next);
            return next;
        }
        int nextSteps = (getRotSteps(stack) + 1) & 3;
        setRotSteps(stack, nextSteps);
        return EnumFacing.byHorizontalIndex(nextSteps);
    }
}
