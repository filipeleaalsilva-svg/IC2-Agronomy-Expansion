package br.cropmanager.crop;

import br.cropmanager.CropManager;
import br.cropmanager.GreenhouseHeaterTile;
import ic2.api.crops.CropProperties;
import ic2.api.crops.ICropTile;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = CropManager.ID)
public abstract class HeatedMetalCrop extends BaseCropCard {
    public static final int MIN_WARMTH = 50;
    private static final int SAMPLE_INTERVAL = 256;
    private static final int REGRESS_TICKS = 1200;
    private static final int LOSS_TICKS = 3600;
    private final String coldKey;
    private final String sampleKey;
    private final String lossKey;
    private static final Map<ICropTile, HeatedMetalCrop> PENDING_LOSSES = new HashMap<>();

    HeatedMetalCrop(String id, String metal, Supplier<ItemStack> drop) {
        super(id, new CropProperties(8, 0, 0, 3, 0, 3), new String[]{"Metal", "Heat"}, drop, false);
        String prefix = "CropManager" + metal;
        coldKey = prefix + "Cold";
        sampleKey = prefix + "Sample";
        lossKey = prefix + "Loss";
    }

    protected abstract boolean hasSubstrate(World world, BlockPos crop);

    @Override public boolean canGrow(ICropTile crop) {
        return super.canGrow(crop) && hasSubstrate(worldOf(crop), crop.getLocation())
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
        long last = data.hasKey(sampleKey, 4) ? data.getLong(sampleKey) : now;
        data.setLong(sampleKey, now);
        if (warmth >= MIN_WARMTH) {
            data.removeTag(coldKey);
            data.removeTag(lossKey);
        } else if (warmth >= 0 && now > last && now - last <= SAMPLE_INTERVAL) {
            int before = Math.max(0, Math.min(LOSS_TICKS, data.getInteger(coldKey)));
            int cold = Math.min(LOSS_TICKS, before + (int) (now - last));
            data.setInteger(coldKey, cold);
            if (before < REGRESS_TICKS && cold >= REGRESS_TICKS && crop.getCurrentSize() > 1) {
                crop.setCurrentSize(crop.getCurrentSize() - 1);
                crop.setGrowthPoints(0);
                crop.updateState();
            }
            if (cold >= LOSS_TICKS && !data.getBoolean(lossKey)) {
                data.setBoolean(lossKey, true);
                if (world.rand.nextInt(10) == 0) PENDING_LOSSES.put(crop, this);
            }
        } else if (warmth < 0) {
            data.removeTag(sampleKey);
        }
        if (crop instanceof TileEntity) {
            ((TileEntity) crop).markDirty();
        }
    }

    @SubscribeEvent
    public static void applyColdLoss(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        PENDING_LOSSES.entrySet().removeIf(entry -> {
            ICropTile crop = entry.getKey();
            if (worldOf(crop) != event.world) return false;
            BlockPos pos = crop.getLocation();
            if (event.world.isBlockLoaded(pos, false) && event.world.getTileEntity(pos) == crop
                    && crop.getCrop() == entry.getValue()) {
                crop.reset();
                crop.updateState();
            }
            return true;
        });
    }
}
