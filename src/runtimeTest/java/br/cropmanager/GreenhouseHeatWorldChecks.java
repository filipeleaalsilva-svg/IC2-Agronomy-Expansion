package br.cropmanager;

import ic2.core.ref.FluidName;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;

@Mod(modid = "cropmanager_greenhouse_heat_tests", name = "Greenhouse Heat World Checks", version = "1",
        dependencies = "required-after:cropmanager")
public final class GreenhouseHeatWorldChecks {
    @Mod.EventHandler
    public void provideOsmium(net.minecraftforge.fml.common.event.FMLPreInitializationEvent event) {
        if (!Boolean.getBoolean("cropmanager.testOsmiumOnly")) return;
        net.minecraftforge.oredict.OreDictionary.registerOre("ingotOsmium", net.minecraft.init.Items.GOLD_INGOT);
        net.minecraftforge.oredict.OreDictionary.registerOre("blockOsmium", Blocks.GOLD_BLOCK);
    }

    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) {
        boolean osmium = Boolean.getBoolean("cropmanager.testOsmiumOnly");
        if (!osmium && !Boolean.getBoolean("cropmanager.testNetherMetalsOnly") && !Boolean.getBoolean("cropmanager.testGreenhouseHeatOnly")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!"cropmanager-test-world".equals(server.getFolderName()))
            throw new IllegalStateException("Greenhouse heat checks require the disposable test world");
        try {
            checkGreenhouse(server.getWorld(0), osmium);
            if (osmium) CropManager.log.info("OSMIUM_RUNTIME_PASSED");
            CropManager.log.info("GREENHOUSE_HEAT_RUNTIME_PASSED");
        } finally {
            server.initiateShutdown();
        }
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        CropManager.log.info("Greenhouse heat check passed: {}", message);
    }

    private static void advance(WorldServer world, GreenhouseHeaterTile heater, int ticks) {
        for (int i = 0; i < ticks; i++) {
            world.getWorldInfo().setWorldTotalTime(world.getTotalWorldTime() + 1);
            heater.update();
        }
    }

    private static void checkOsmium(WorldServer world, GreenhouseHeaterTile heater, BlockPos pos,
            BlockPos roof, IBlockState glass, BlockPos burnerPos) {
        br.cropmanager.crop.OsmiumCrop card = br.cropmanager.crop.CropRegistry.OSMIUM;
        check(ic2.api.crops.Crops.instance.getCropCard(card.getOwner(), card.getId()) == card,
                "Ore Dictionary provider enables registration in IC2");
        check(net.minecraftforge.fml.common.registry.ForgeRegistries.RECIPES
                .getValue(new net.minecraft.util.ResourceLocation(CropManager.ID, "osmium_ingot")) != null,
                "The provider enables the fragment conversion recipe");
        checkMetal(world, heater, pos, roof, glass, burnerPos, card, Blocks.GOLD_BLOCK,
                new net.minecraft.item.ItemStack(CropManager.OSMIUM_FRAGMENT), "CropManagerOsmium");
    }

    private static void checkMetal(WorldServer world, GreenhouseHeaterTile heater, BlockPos pos,
            BlockPos roof, IBlockState glass, BlockPos burnerPos, br.cropmanager.crop.HeatedMetalCrop card,
            net.minecraft.block.Block substrate, net.minecraft.item.ItemStack drop, String prefix) {
        world.setBlockState(pos, ic2.api.item.IC2Items.getItemAPI().getBlockState("te", "crop"));
        ic2.core.crop.TileEntityCrop crop = new ic2.core.crop.TileEntityCrop();
        world.setTileEntity(pos, crop);
        world.setBlockState(pos.east(), Blocks.GLOWSTONE.getDefaultState());
        crop.setCrop(card);
        crop.setCurrentSize(3);
        world.setBlockState(pos.down(2), substrate.getDefaultState());
        world.setBlockState(burnerPos, CropManager.BIOGAS_HEAT_BURNER.getDefaultState()
                .withProperty(AgriculturalMachineBlock.FACING, EnumFacing.SOUTH));
        world.setBlockState(burnerPos.south(), CropManager.THERMAL_PIPE.getDefaultState());
        BiogasHeatBurnerTile burner = (BiogasHeatBurnerTile) world.getTileEntity(burnerPos);
        burner.gas.fill(new FluidStack(FluidName.biogas.getInstance(), 250), true);
        advance(world, heater, 70);
        check(card.canGrow(crop), "Warm sealed greenhouse and required substrate permit crop growth");
        world.setBlockState(pos.down(2), Blocks.STONE.getDefaultState());
        check(!card.canGrow(crop), "Warmth alone cannot replace the required substrate");
        world.setBlockState(pos.down(2), substrate.getDefaultState());
        world.setBlockToAir(roof);
        advance(world, heater, 100);
        check(!card.canGrow(crop), "An open roof prevents maturation after the heat escapes");
        card.tick(crop);
        for (int i = 0; i < 5; i++) {
            advance(world, heater, 256);
            card.tick(crop);
        }
        check(crop.getCurrentSize() == 2, "Prolonged cold regresses the crop by one stage");
        int cold = crop.getCustomData().getInteger(prefix + "Cold");
        NBTTagCompound savedCrop = crop.writeToNBT(new NBTTagCompound());
        world.removeTileEntity(pos);
        crop = new ic2.core.crop.TileEntityCrop();
        crop.setWorld(world);
        crop.readFromNBT(savedCrop);
        world.setTileEntity(pos, crop);
        check(crop.getCrop() == card && crop.getCurrentSize() == 2 && cold >= 1200
                        && crop.getCustomData().getInteger(prefix + "Cold") == cold,
                card.getId() + " retains species, stage and cold exposure across NBT reload");
        world.setBlockState(roof, glass);
        advance(world, heater, 70);
        card.tick(crop);
        check(card.canGrow(crop), "Repair and heat allow the crop to recover");
        crop.setCurrentSize(4);
        check(card.canBeHarvested(crop) && net.minecraft.item.ItemStack.areItemStacksEqual(card.getGain(crop), drop),
                "A mature crop yields the expected metal drop");
        world.setBlockToAir(roof);
        advance(world, heater, 120);
        crop.getCustomData().setInteger(prefix + "Cold", 3599);
        crop.getCustomData().setLong(prefix + "Sample", world.getTotalWorldTime() - 1);
        world.rand.setSeed(0L);
        card.tick(crop);
        check(crop.getCrop() == card, "Crop loss waits until IC2 finishes its callback");
        br.cropmanager.crop.HeatedMetalCrop.applyColdLoss(new net.minecraftforge.fml.common.gameevent.TickEvent.WorldTickEvent(
                net.minecraftforge.fml.relauncher.Side.SERVER, net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END, world));
        check(crop.getCrop() == null, "Prolonged cold can remove the plant while leaving the crop tile");
        world.setBlockState(roof, glass);
        world.setBlockToAir(pos.down(2));
    }

    private static void checkGreenhouse(WorldServer world, boolean osmium) {
        BlockPos origin = new BlockPos(100037, 120, 100037);
        BlockPos heaterPos = origin.add(2, 1, 0);
        BlockPos pipePos = heaterPos.north();
        BlockPos burnerPos = pipePos.north();
        BlockPos cropPos = origin.add(2, 1, 2);
        BlockPos roof = cropPos.up(2);
        BlockPos door = origin.add(1, 1, 0);
        BlockPos monitorPos = origin.west(2).up();
        long time = world.getTotalWorldTime();
        try {
            IBlockState glass = CropManager.GREENHOUSE_GLASS.getDefaultState();
            for (int y = 0; y < 4; y++) for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) {
                boolean shell = y == 0 || x == 0 || x == 4 || z == 0 || z == 4;
                IBlockState state = y == 3 ? glass : shell ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState();
                world.setBlockState(origin.add(x, y, z), state, 2);
            }
            world.setBlockState(cropPos.down(), Blocks.FARMLAND.getDefaultState(), 2);
            IBlockState closedDoor = Blocks.OAK_DOOR.getDefaultState().withProperty(BlockDoor.OPEN, false);
            world.setBlockState(door, closedDoor, 2);
            world.setBlockState(door.up(), closedDoor.withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.UPPER), 2);
            world.setBlockState(heaterPos, CropManager.GREENHOUSE_HEATER.getDefaultState()
                    .withProperty(AgriculturalMachineBlock.FACING, EnumFacing.SOUTH), 2);
            world.setBlockState(pipePos, CropManager.THERMAL_PIPE.getDefaultState(), 2);
            world.setBlockState(burnerPos, CropManager.BIOGAS_HEAT_BURNER.getDefaultState()
                    .withProperty(AgriculturalMachineBlock.FACING, EnumFacing.SOUTH), 2);
            world.setBlockState(monitorPos, CropManager.MONITOR.getDefaultState(), 2);

            GreenhouseHeaterTile heater = (GreenhouseHeaterTile) world.getTileEntity(heaterPos);
            BiogasHeatBurnerTile burner = (BiogasHeatBurnerTile) world.getTileEntity(burnerPos);
            IFluidHandler fuel = burner.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.WEST);
            check(fuel != null && fuel.fill(new FluidStack(FluidName.biogas.getInstance(), 250), true) == 250,
                    "Fuel is inserted into the real burner through its fluid capability");
            advance(world, heater, 60);
            int warm = heater.warmth();
            check(warm > 0 && burner.gas.getFluidAmount() < 250 && GreenhouseHeaterTile.warmthAt(world, cropPos) == warm,
                    "The burner delivers heat through the pipe to the sealed greenhouse");
            check(GreenhouseHeaterTile.warmthAt(world, origin.west()) == 0, "The greenhouse cannot warm a crop outside");
            MonitorTile monitor = (MonitorTile) world.getTileEntity(monitorPos);
            monitor.link(heaterPos, world.provider.getDimension());
            check("connected".equals(monitor.connection) && "greenhouse_heating".equals(monitor.snapshot.getString("State"))
                            && monitor.snapshot.getInteger("Warmth") == warm && monitor.signal == 0,
                    "The linked Monitor reports active heating");

            NBTTagCompound save = heater.writeToNBT(new NBTTagCompound());
            GreenhouseHeaterTile restored = new GreenhouseHeaterTile();
            restored.setWorld(world);
            restored.readFromNBT(save);
            check(restored.warmth() == warm && !restored.covers(cropPos),
                    "Temperature survives reload while the room awaits validation");
            world.removeTileEntity(heaterPos);
            world.setTileEntity(heaterPos, restored);
            heater = restored;
            advance(world, heater, 1);
            check(heater.covers(cropPos), "The restored heater validates the saved room bounds");
            world.setBlockState(door, closedDoor.withProperty(BlockDoor.OPEN, true), 2);
            advance(world, heater, 25);
            check("greenhouse_seal_broken".equals(heater.condition()) && heater.warmth() < warm,
                    "Opening the door leaks stored heat");
            world.setBlockState(door, closedDoor, 2);
            advance(world, heater, 30);
            check("greenhouse_heating".equals(heater.condition()), "Closing the door restores heating");

            world.setBlockToAir(roof);
            advance(world, heater, 25);
            monitor.refresh();
            check("greenhouse_seal_broken".equals(monitor.snapshot.getString("State"))
                            && world.getRedstonePower(monitorPos, EnumFacing.UP) == 15,
                    "The Monitor reports the missing roof block as a seal breach");
            world.setBlockState(roof, glass, 2);
            world.setBlockToAir(pipePos);
            advance(world, heater, 25);
            monitor.refresh();
            check("greenhouse_no_heat".equals(monitor.snapshot.getString("State")),
                    "The Monitor distinguishes a sealed room that lost its heat supply");
            if (Boolean.getBoolean("cropmanager.testNetherMetalsOnly")) {
                for (br.cropmanager.crop.NetherMetalCrop card : new br.cropmanager.crop.NetherMetalCrop[]{
                        br.cropmanager.crop.CropRegistry.ARDITE, br.cropmanager.crop.CropRegistry.COBALT}) {
                    check(ic2.api.crops.Crops.instance.getCropCard(card.getOwner(), card.getId()) == card,
                            card.getId() + " registered");
                    check(ic2.api.crops.Crops.instance.getBaseSeed(card.ingot()).crop == card,
                            card.getId() + " ingot plants the right species");
                    String metal = card == br.cropmanager.crop.CropRegistry.ARDITE ? "Ardite" : "Cobalt";
                    net.minecraft.item.ItemStack drop = card.previewGain();
                    check(!drop.isEmpty() && java.util.Arrays.stream(net.minecraftforge.oredict.OreDictionary.getOreIDs(drop))
                            .anyMatch(id -> ("nugget" + metal).equals(net.minecraftforge.oredict.OreDictionary.getOreName(id))),
                            "Harvest matches the native " + metal + " nugget");
                    checkMetal(world, heater, cropPos, roof, glass, burnerPos, card, Blocks.NETHERRACK,
                            drop, "CropManager" + metal);
                }
                CropManager.log.info("NETHER_METALS_RUNTIME_PASSED");
            }
            if (osmium) checkOsmium(world, heater, cropPos, roof, glass, burnerPos);
        } finally {
            world.getWorldInfo().setWorldTotalTime(time);
            for (int y = 0; y < 4; y++) for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++)
                world.setBlockToAir(origin.add(x, y, z));
            world.setBlockToAir(pipePos);
            world.setBlockToAir(burnerPos);
            world.setBlockToAir(monitorPos);
        }
    }
}
