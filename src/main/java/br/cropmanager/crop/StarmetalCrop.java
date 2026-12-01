package br.cropmanager.crop;

import br.cropmanager.CropManager;
import ic2.api.crops.CropProperties;
import ic2.api.crops.ICropTile;
import java.lang.reflect.Method;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/** The last stage requires starlight produced by a nearby Astral Sorcery collector crystal. */
public final class StarmetalCrop extends BaseCropCard {
    private static final int COLLECTOR_RANGE = 4;
    private static final ResourceLocation CRAFTING_COMPONENT = new ResourceLocation("astralsorcery", "itemcraftingcomponent");
    private static final int STARMETAL_META = 1;

    StarmetalCrop() {
        super("starmetal", new CropProperties(9, 0, 0, 2, 1, 3),
                new String[]{"Metal", "Crystal", "Astral"}, StarmetalCrop::fragment, false);
    }

    public static boolean available() {
        return !ingot().isEmpty();
    }

    public static ItemStack ingot() {
        Item item = ForgeRegistries.ITEMS.getValue(CRAFTING_COMPONENT);
        return item == null || CollectorApi.INSTANCE == null ? ItemStack.EMPTY : new ItemStack(item, 1, STARMETAL_META);
    }

    private static ItemStack fragment() {
        return available() ? new ItemStack(CropManager.STARMETAL_FRAGMENT) : ItemStack.EMPTY;
    }

    @Override public boolean canGrow(ICropTile crop) {
        if (!available() || !super.canGrow(crop)) return false;
        if (crop.getCurrentSize() < getMaxSize() - 1) return true;
        World world = crop instanceof TileEntity ? ((TileEntity) crop).getWorld() : crop.getWorld();
        return hasStarlight(world, crop.getLocation());
    }

    @Override public boolean canBeHarvested(ICropTile crop) {
        return available() && super.canBeHarvested(crop);
    }

    public static boolean hasStarlight(World world, BlockPos crop) {
        if (world == null || world.isRemote || crop == null || !available() || !hasOpenSky(world, crop)) return false;
        IChunkProvider chunks = world.getChunkProvider();
        if (chunks == null) return false;
        int minX = (crop.getX() - COLLECTOR_RANGE) >> 4;
        int maxX = (crop.getX() + COLLECTOR_RANGE) >> 4;
        int minZ = (crop.getZ() - COLLECTOR_RANGE) >> 4;
        int maxZ = (crop.getZ() + COLLECTOR_RANGE) >> 4;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                Chunk chunk = chunks.getLoadedChunk(x, z);
                if (chunk == null) continue;
                for (TileEntity tile : chunk.getTileEntityMap().values()) {
                    if (CollectorApi.INSTANCE.collector.isInstance(tile) && !tile.isInvalid()
                            && crop.distanceSq(tile.getPos()) <= COLLECTOR_RANGE * COLLECTOR_RANGE
                            && hasOpenSky(world, tile.getPos()) && CollectorApi.INSTANCE.producesLight(tile, world)) return true;
                }
            }
        }
        return false;
    }

    private static boolean hasOpenSky(World world, BlockPos pos) {
        return pos.getY() >= 0 && pos.getY() < world.getHeight()
                && world.isBlockLoaded(pos, false) && world.canSeeSky(pos.up());
    }

    /** Optional bridge for Astral Sorcery 1.12.2, with no hard runtime linkage. */
    private static final class CollectorApi {
        static final CollectorApi INSTANCE = load();
        private final Class<?> collector;
        private final Method sourceNode;
        private final Method produce;
        private boolean loggedFailure;

        private CollectorApi(Class<?> collector, Method sourceNode, Method produce) {
            this.collector = collector;
            this.sourceNode = sourceNode;
            this.produce = produce;
        }

        private static CollectorApi load() {
            try {
                ClassLoader loader = StarmetalCrop.class.getClassLoader();
                Class<?> collector = Class.forName("hellfirepvp.astralsorcery.common.tile.network.TileCollectorCrystal", false, loader);
                Class<?> source = Class.forName("hellfirepvp.astralsorcery.common.starlight.IIndependentStarlightSource", false, loader);
                return new CollectorApi(collector, collector.getMethod("provideNewSourceNode"),
                        source.getMethod("produceStarlightTick", World.class, BlockPos.class));
            } catch (ReflectiveOperationException | LinkageError failure) {
                if (CropManager.log != null) CropManager.log.warn("Astral Sorcery collector integration is unavailable", failure);
                return null;
            }
        }

        private boolean producesLight(TileEntity collectorTile, World world) {
            try {
                Object source = sourceNode.invoke(collectorTile);
                float light = ((Number) produce.invoke(source, world, collectorTile.getPos())).floatValue();
                return Float.isFinite(light) && light > 0;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
                if (!loggedFailure && CropManager.log != null) {
                    loggedFailure = true;
                    CropManager.log.warn("Astral Sorcery collector could not report starlight", failure);
                }
                return false;
            }
        }
    }
}
