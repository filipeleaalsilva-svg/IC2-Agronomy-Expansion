package br.cropmanager;

import ic2.api.item.IC2Items;
import ic2.core.ref.FluidName;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * In-world validation harness for the 1x2 modular Weed-EX factory line
 * (Base platform + Pressurized Pipes + Crusher -> Primary -> Maturation -> Synthesizer -> Pressurizer).
 */
final class WeedExFactoryWorldChecks {
    private WeedExFactoryWorldChecks() {}

    static void verifyPressurizedPipe(WorldServer world) {
        BlockPos base = new BlockPos(36, 80, 36);
        BlockPos pipePos = base.up();
        try {
            world.setBlockState(base, CropManager.INDUSTRIAL_FACTORY_BASE.getDefaultState(), 3);
            world.setBlockState(pipePos, CropManager.PRESSURIZED_FLUID_PIPE.getDefaultState(), 3);
            TileEntity te = world.getTileEntity(pipePos);
            if (!(te instanceof FluidPipeTile) || ((FluidPipeTile) te).kind != FluidPipeBlock.Kind.PRESSURIZED) {
                throw new AssertionError("Expected pressurized FluidPipeTile at " + pipePos);
            }
        } finally {
            world.setBlockToAir(pipePos);
            world.setBlockToAir(base);
        }
    }

    static void run(WorldServer world) {
        verifyPressurizedPipe(world);
        BlockPos origin = new BlockPos(48, 80, 48);
        for (int dx = 0; dx < 5; dx++) {
            // A previous run can leave inventories, fluids and pipe cooldowns in this test world.
            for (int dy = 3; dy >= 1; dy--) world.setBlockToAir(origin.add(dx, dy, 0));
            world.setBlockState(origin.add(dx, 0, 0), CropManager.INDUSTRIAL_FACTORY_BASE.getDefaultState(), 3);
        }

        BlockPos pCrusher = origin.add(0, 1, 0);
        BlockPos pPrimary = origin.add(1, 1, 0);
        BlockPos pMaturation = origin.add(2, 1, 0);
        BlockPos pSynth = origin.add(3, 1, 0);
        BlockPos pPress = origin.add(4, 1, 0);

        placeMachine(world, pCrusher, CropManager.WEED_EX_CRUSHER);
        placeMachine(world, pPrimary, CropManager.WEED_EX_PRIMARY_REACTOR);
        placeMachine(world, pMaturation, CropManager.WEED_EX_MATURATION_REACTOR);
        placeMachine(world, pSynth, CropManager.WEED_EX_SYNTHESIZER);
        placeMachine(world, pPress, CropManager.WEED_EX_PRESSURIZER);

        // Pressurized pipes connecting upper Y+2 modules and front Y+1 buses
        for (int dx = 0; dx < 5; dx++) {
            world.setBlockState(origin.add(dx, 3, 0), CropManager.PRESSURIZED_FLUID_PIPE.getDefaultState(), 3);
        }

        WeedExCrusherTile crusher = (WeedExCrusherTile) world.getTileEntity(pCrusher);
        WeedExPrimaryReactorTile primary = (WeedExPrimaryReactorTile) world.getTileEntity(pPrimary);
        WeedExMaturationReactorTile maturation = (WeedExMaturationReactorTile) world.getTileEntity(pMaturation);
        WeedExSynthesizerTile synth = (WeedExSynthesizerTile) world.getTileEntity(pSynth);
        WeedExPressurizerTile press = (WeedExPressurizerTile) world.getTileEntity(pPress);
        if (crusher == null || primary == null || maturation == null || synth == null || press == null) {
            throw new AssertionError("Missing Weed-EX factory TileEntities after placement");
        }

        Object veto = new RuntimeChecks.FactoryBreakVeto(pCrusher);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(veto);
        try {
            BlockPos top = pCrusher.up();
            IBlockState state = world.getBlockState(top);
            if (state.getBlock().removedByPlayer(state, world, top,
                    net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(world), true)
                    || world.getTileEntity(pCrusher) != crusher || world.getBlockState(top) != state) {
                throw new AssertionError("A canceled base break must preserve both factory blocks");
            }
        } finally {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(veto);
        }

        // Validate 1x2 top capability delegation
        TileEntity topPrimary = world.getTileEntity(pPrimary.up());
        if (topPrimary == null || !topPrimary.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP)) {
            throw new AssertionError("WeedExFactoryTopTile must expose fluid capability at Y+1");
        }
        IFluidHandler topFluid = topPrimary.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
        if (topFluid == null || topFluid.fill(new FluidStack(FluidRegistry.WATER, 1000), true) != 1000) {
            throw new AssertionError("Top capability delegation failed to accept Water");
        }

        crusher.inventory.setStackInSlot(0, IC2Items.getItem("crop_res", "grin_powder").copy());
        crusher.inventory.setStackInSlot(1, new ItemStack(Items.REDSTONE));
        crusher.water.fillInternal(new FluidStack(FluidRegistry.WATER, 1000), true);
        crusher.energy.setEnergyStored(crusher.energy.getCapacity());
        primary.energy.setEnergyStored(primary.energy.getCapacity());
        maturation.energy.setEnergyStored(maturation.energy.getCapacity());
        synth.energy.setEnergyStored(synth.energy.getCapacity());
        press.energy.setEnergyStored(press.energy.getCapacity());

        // Simulate 500 ticks across machines and pipes
        for (int t = 0; t < 500; t++) {
            crusher.update();
            primary.update();
            maturation.update();
            synth.update();
            press.update();
            for (int dx = 0; dx < 5; dx++) {
                TileEntity pipe = world.getTileEntity(origin.add(dx, 3, 0));
                if (pipe instanceof ITickable) ((ITickable) pipe).update();
            }
        }

        int totalWeedEx = synth.weed.getFluidAmount() + press.weed.getFluidAmount();
        if (totalWeedEx < 500 || FluidName.weed_ex.getInstance() == null) {
            throw new AssertionError("Expected >= 500 mB Weed-EX produced end-to-end, got " + totalWeedEx);
        }

        // NBT persistence round-trip
        NBTTagCompound saved = press.writeToNBT(new NBTTagCompound());
        WeedExPressurizerTile reloaded = new WeedExPressurizerTile();
        reloaded.readFromNBT(saved);
        if (reloaded.weed.getFluidAmount() != press.weed.getFluidAmount()) {
            throw new AssertionError("Pressurizer NBT round-trip mismatch");
        }
        CropManager.log.info("RUNTIME PASS: WeedExFactoryWorldChecks produced {} mB Weed-EX", totalWeedEx);
    }

    private static void placeMachine(WorldServer world, BlockPos pos, WeedExFactoryBlock block) {
        IBlockState state = block.getDefaultState().withProperty(WeedExFactoryBlock.FACING, EnumFacing.NORTH);
        world.setBlockState(pos, state, 3);
        WeedExFactoryBlock.placeTop(world, pos, EnumFacing.NORTH, false);
    }
}
