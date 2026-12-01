package br.cropmanager;

import ic2.api.energy.tile.IHeatSource;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

/** A sealed section of greenhouse wall that draws heat from its outside face. */
public final class GreenhouseHeaterTile extends TileEntity implements ITickable {
    static final int MAX_HEAT_PER_TICK = 32;
    static final int HEAT_PER_BLOCK = 64;
    static final int RESCAN_TICKS = 20;
    private static final int MAX_REACH = GreenhouseRoom.MAX_WIDTH - 2;

    private GreenhouseRoom room;
    private GreenhouseRoom.Validation seal = GreenhouseRoom.Validation.BROKEN;
    private int heat;
    private int scanRemaining;
    private boolean scanned;
    private String condition = "greenhouse_seal_broken";

    @Override public void update() {
        if (world == null || world.isRemote || !world.isBlockLoaded(pos, false)) return;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != CropManager.GREENHOUSE_HEATER) return;
        EnumFacing inward = state.getValue(AgriculturalMachineBlock.FACING);
        if (--scanRemaining <= 0) {
            scanRemaining = RESCAN_TICKS;
            scan(inward);
        }
        if (seal == GreenhouseRoom.Validation.UNLOADED) {
            condition = "greenhouse_unavailable";
            return;
        }
        if (room == null) {
            condition = "greenhouse_seal_broken";
            return;
        }
        int before = heat;
        int volume = room.volume();
        if (seal == GreenhouseRoom.Validation.SEALED) {
            heat = Math.max(0, heat - (volume + 31) / 32);
            int intake = drawHeat(inward, Math.min(MAX_HEAT_PER_TICK, capacity() - heat));
            heat += intake;
            condition = intake > 0 ? "greenhouse_heating" : "greenhouse_no_heat";
        } else {
            heat = Math.max(0, heat - Math.max(12, (volume + 3) / 4));
            condition = "greenhouse_seal_broken";
        }
        if (heat != before) markDirty();
    }

    private void scan(EnumFacing inward) {
        GreenhouseRoom previous = room;
        if (room != null && !room.acceptsHeater(pos, inward)) room = null;
        seal = room == null ? GreenhouseRoom.Validation.BROKEN : room.validate(world, pos);
        if (seal == GreenhouseRoom.Validation.BROKEN) {
            GreenhouseRoom found = GreenhouseRoom.find(world, pos, inward);
            if (found != null) {
                room = found;
                seal = GreenhouseRoom.Validation.SEALED;
            }
        }
        if (room != previous) {
            heat = 0;
            markDirty();
        }
        scanned = true;
    }

    private int drawHeat(EnumFacing inward, int requested) {
        if (requested <= 0) return 0;
        BlockPos exterior = pos.offset(inward.getOpposite());
        if (!world.isBlockLoaded(exterior, false)) return 0;
        TileEntity source = world.getTileEntity(exterior);
        if (!(source instanceof IHeatSource) || source.isInvalid()) return 0;
        return Math.max(0, Math.min(requested, ((IHeatSource) source).drawHeat(inward, requested, false)));
    }

    private int capacity() {
        return room == null ? 0 : room.volume() * HEAT_PER_BLOCK;
    }

    public int warmth() {
        int capacity = capacity();
        return capacity == 0 ? 0 : heat * 100 / capacity;
    }

    public String condition() {
        return condition;
    }

    boolean covers(BlockPos position) {
        return scanned && seal != GreenhouseRoom.Validation.UNLOADED && room != null && room.contains(position);
    }

    /** Returns the highest available warmth at this position without loading any chunks. */
    public static int warmthAt(World world, BlockPos position) {
        return Math.max(0, thermalCoverage(world, position));
    }

    /** Returns -1 if no loaded, validated greenhouse can sample this position. */
    public static int thermalCoverage(World world, BlockPos position) {
        if (world == null || world.isRemote || !world.isBlockLoaded(position, false)) return -1;
        IChunkProvider provider = world.getChunkProvider();
        if (provider == null) return -1;
        int max = -1;
        int minChunkX = (position.getX() - MAX_REACH) >> 4;
        int maxChunkX = (position.getX() + MAX_REACH) >> 4;
        int minChunkZ = (position.getZ() - MAX_REACH) >> 4;
        int maxChunkZ = (position.getZ() + MAX_REACH) >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                Chunk chunk = provider.getLoadedChunk(cx, cz);
                if (chunk == null) continue;
                for (TileEntity tile : chunk.getTileEntityMap().values()) {
                    if (tile instanceof GreenhouseHeaterTile && !tile.isInvalid()) {
                        GreenhouseHeaterTile heater = (GreenhouseHeaterTile) tile;
                        if (heater.covers(position)) max = Math.max(max, heater.warmth());
                    }
                }
            }
        }
        return max;
    }

    @Override public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (room != null) tag.setTag("Room", room.write());
        tag.setInteger("Heat", heat);
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        room = GreenhouseRoom.read(tag.getCompoundTag("Room"));
        heat = Math.max(0, Math.min(capacity(), tag.getInteger("Heat")));
        scanRemaining = 0;
        scanned = false;
        seal = GreenhouseRoom.Validation.BROKEN;
        condition = "greenhouse_seal_broken";
    }
}
