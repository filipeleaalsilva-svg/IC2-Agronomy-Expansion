package br.cropmanager;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;

@Mod(modid = "cropmanager_machine_manager_tests", name = "Machine Manager World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class MachineManagerWorldChecks {
    @Mod.EventHandler public void started(FMLServerStartedEvent event) {
        if (!Boolean.getBoolean("cropmanager.testMachineManagerOnly")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!"cropmanager-test-world".equals(server.getFolderName()))
            throw new IllegalStateException("Machine Manager checks require the disposable test world");
        try {
            checkCircuit(server.getWorld(0));
            CropManager.log.info("MACHINE_MANAGER_RUNTIME_PASSED");
        } finally {
            server.initiateShutdown();
        }
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        CropManager.log.info("Machine Manager check passed: {}", message);
    }

    private static void advance(WorldServer world, MachineManagerTile panel) {
        world.getWorldInfo().setWorldTotalTime(world.getTotalWorldTime() + 1);
        panel.update();
    }

    private static void checkCircuit(WorldServer world) {
        BlockPos panelPos = new BlockPos(100040, 120, 100040);
        BlockPos composterPos = panelPos.east(3);
        BlockPos grinderPos = panelPos.west(3);
        BlockPos extractorPos = panelPos.south(3);
        BlockPos signal = panelPos.north();
        long time = world.getTotalWorldTime();
        try {
            world.setBlockState(panelPos, CropManager.MACHINE_MANAGER.getDefaultState(), 3);
            world.setBlockState(composterPos, CropManager.COMPOSTER.getDefaultState(), 3);
            world.setBlockState(grinderPos, CropManager.GRIN_GRINDER.getDefaultState(), 3);
            world.setBlockState(extractorPos, CropManager.GRIN_EXTRACTOR.getDefaultState(), 3);
            world.setBlockToAir(signal);
            MachineManagerTile panel = (MachineManagerTile) world.getTileEntity(panelPos);
            ComposterTile composter = (ComposterTile) world.getTileEntity(composterPos);
            GrinGrinderTile grinder = (GrinGrinderTile) world.getTileEntity(grinderPos);
            GrinExtractorTile extractor = (GrinExtractorTile) world.getTileEntity(extractorPos);
            int dimension = world.provider.getDimension();
            check(panel.link(composterPos, dimension) && panel.link(grinderPos, dimension) && panel.link(extractorPos, dimension),
                    "Three supported machines link to one panel");
            check(panel.setMode(0, 2) && panel.setMode(1, 1) && panel.setMode(2, 3),
                    "Each linked slot accepts a separate control mode");

            composter.energy.setEnergyStored(10000);
            composter.inventory.setStackInSlot(0, new ItemStack(Items.WHEAT, ManagerConfig.composterRequiredItems));
            composter.water.fill(new FluidStack(FluidRegistry.WATER, ManagerConfig.composterWaterPerRecipe), true);
            advance(world, panel);
            composter.update();
            int progress = composter.progress;
            double eu = composter.getEnergy();
            check(progress == 1 && !panel.allows(grinder) && panel.allows(extractor),
                    "Without an input signal the composter works and the other two honor their modes");

            world.setBlockState(signal, Blocks.REDSTONE_BLOCK.getDefaultState(), 3);
            advance(world, panel);
            composter.update();
            check(panel.inputPowered() && panel.allows(grinder) && !panel.allows(extractor),
                    "Vanilla redstone starts one slot and toggles the pulse slot");
            check(composter.progress == progress && composter.getEnergy() == eu
                            && composter.inventory.getStackInSlot(0).getCount() == ManagerConfig.composterRequiredItems
                            && composter.water.getFluidAmount() == ManagerConfig.composterWaterPerRecipe,
                    "The paused composter keeps progress, EU, and recipe inputs");
            NBTTagCompound saved = composter.writeToNBT(new NBTTagCompound());
            ComposterTile restored = new ComposterTile();
            restored.readFromNBT(saved);
            check(panelPos.equals(restored.machineManager()) && restored.progress == progress && restored.getEnergy() == eu,
                    "The machine retains its controller, progress, and energy in NBT");
            advance(world, panel);
            check(!panel.pulseEnabled(2), "Holding a high input does not create additional pulses");

            world.setBlockToAir(signal);
            advance(world, panel);
            composter.update();
            check(composter.progress == progress + 1 && !panel.allows(grinder) && !panel.pulseEnabled(2),
                    "Removing the signal resumes the same recipe without toggling on the falling edge");
            world.setBlockState(signal, Blocks.REDSTONE_BLOCK.getDefaultState(), 3);
            advance(world, panel);
            check(panel.pulseEnabled(2), "A new rising edge toggles the third machine back on");
        } finally {
            world.getWorldInfo().setWorldTotalTime(time);
            for (BlockPos pos : new BlockPos[] {panelPos, composterPos, grinderPos, extractorPos, signal})
                world.setBlockToAir(pos);
        }
    }
}
