package br.cropmanager.crop;

import br.cropmanager.CropManager;
import br.cropmanager.GreenhouseHeaterTile;
import ic2.api.crops.CropProperties;
import ic2.api.crops.ICropTile;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.oredict.OreDictionary;

@Mod.EventBusSubscriber(modid = CropManager.ID)
public final class OsmiumCrop extends BaseCropCard {
    private static final int MIN_WARMTH = 50;
    private static final int SAMPLE_INTERVAL = 256;
    private static final int REGRESS_TICKS = 1200;
    private static final int LOSS_TICKS = 3600;
    private static final String COLD = "CropManagerOsmiumCold";
    private static final String LAST = "CropManagerOsmiumSample";
    private static final String LOSS = "CropManagerOsmiumLoss";
    private static final Set<ICropTile> PENDING_LOSSES = new HashSet<>();

    OsmiumCrop() {
        super("osmium", new CropProperties(8, 0, 0, 3, 0, 3),
                new String[]{"Metal", "Heat"}, () -> new ItemStack(CropManager.OSMIUM_FRAGMENT), false);
    }

    public static boolean available() {
        return !OreDictionary.getOres("ingotOsmium").isEmpty()
                && !OreDictionary.getOres("blockOsmium").isEmpty();
    }

    public static ItemStack ingot() {
        if (!available()) return ItemStack.EMPTY;
        ItemStack result = OreDictionary.getOres("ingotOsmium").get(0).copy();
        result.setCount(1);
        return result;
    }

    private static boolean hasSubstrate(ICropTile crop) {
        World world = worldOf(crop);
        if (world == null) return false;
        BlockPos substrate = crop.getLocation().down(2);
        if (substrate.getY() < 0 || !world.isBlockLoaded(substrate, false)) return false;
        net.minecraft.block.state.IBlockState state = world.getBlockState(substrate);
        ItemStack stack = new ItemStack(state.getBlock(), 1, state.getBlock().getMetaFromState(state));
        for (int ore : OreDictionary.getOreIDs(stack)) {
            if ("blockOsmium".equals(OreDictionary.getOreName(ore))) return true;
        }
        return false;
    }

    @Override public boolean canGrow(ICropTile crop) {
        return available() && super.canGrow(crop) && hasSubstrate(crop)
                && (crop.getCurrentSize() < 2
                    || GreenhouseHeaterTile.thermalCoverage(worldOf(crop), crop.getLocation()) >= MIN_WARMTH);
    }

    private static World worldOf(ICropTile crop) {
        return crop instanceof TileEntity ? ((TileEntity) crop).getWorld() : crop.getWorld();
    }

    @Override public void tick(ICropTile crop) {
        World world = worldOf(crop);
        if (world == null || world.isRemote) return;
        NBTTagCompound data = crop.getCustomData();
        int warmth = GreenhouseHeaterTile.thermalCoverage(world, crop.getLocation());
        long now = world.getTotalWorldTime();
        long last = data.hasKey(LAST, 4) ? data.getLong(LAST) : now;
        data.setLong(LAST, now);
        if (warmth >= MIN_WARMTH) {
            data.removeTag(COLD);
            data.removeTag(LOSS);
        } else if (warmth >= 0 && now > last && now - last <= SAMPLE_INTERVAL) {
            int before = Math.max(0, Math.min(LOSS_TICKS, data.getInteger(COLD)));
            int cold = Math.min(LOSS_TICKS, before + (int) (now - last));
            data.setInteger(COLD, cold);
            if (before < REGRESS_TICKS && cold >= REGRESS_TICKS && crop.getCurrentSize() > 1) {
                crop.setCurrentSize(crop.getCurrentSize() - 1);
                crop.setGrowthPoints(0);
                crop.updateState();
            }
            if (cold >= LOSS_TICKS && !data.getBoolean(LOSS)) {
                data.setBoolean(LOSS, true);
                if (world.rand.nextInt(10) == 0) PENDING_LOSSES.add(crop);
            }
        } else if (warmth < 0) {
            data.removeTag(LAST);
        }
        if (crop instanceof TileEntity) {
            ((TileEntity) crop).markDirty();
        }
    }

    @SubscribeEvent
    public static void applyColdLoss(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        PENDING_LOSSES.removeIf(crop -> {
            if (worldOf(crop) != event.world) return false;
            BlockPos pos = crop.getLocation();
            if (event.world.isBlockLoaded(pos, false) && event.world.getTileEntity(pos) == crop
                    && crop.getCrop() == CropRegistry.OSMIUM) {
                crop.reset();
                crop.updateState();
            }
            return true;
        });
    }
}
