package br.cropmanager;

import br.cropmanager.crop.CropRegistry;
import br.cropmanager.crop.StarmetalCrop;
import ic2.api.crops.BaseSeed;
import ic2.api.crops.Crops;
import ic2.api.item.IC2Items;
import ic2.core.crop.TileEntityCrop;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod(modid = "cropmanager_starmetal_tests", name = "Starmetal World Checks", version = "1",
        dependencies = "required-after:cropmanager;after:astralsorcery")
public final class StarmetalWorldChecks {
    private static final String ASTRAL = "hellfirepvp.astralsorcery.common.";

    @Mod.EventHandler public void started(FMLServerStartedEvent event) throws ReflectiveOperationException {
        if (!Boolean.getBoolean("cropmanager.testStarmetalOnly")) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!"cropmanager-test-world".equals(server.getFolderName()))
            throw new IllegalStateException("Starmetal checks require the disposable test world");
        try {
            boolean expected = Boolean.getBoolean("cropmanager.expectAstral");
            check(Loader.isModLoaded("astralsorcery") == expected, "Astral Sorcery presence matches fixture mode");
            check(StarmetalCrop.available() == expected, "Starmetal availability matches loaded integration");
            ResourceLocation recipeId = new ResourceLocation(CropManager.ID, "starmetal_ingot");
            IRecipe recipe = ForgeRegistries.RECIPES.getValue(recipeId);
            if (expected) {
                ItemStack ingot = StarmetalCrop.ingot();
                check(!ingot.isEmpty(), "Starmetal resolves a real Astral Sorcery ingot");
                check(recipe != null && recipe.getIngredients().size() == 9
                                && ItemStack.areItemsEqual(ingot, recipe.getRecipeOutput())
                                && recipe.getIngredients().stream().allMatch(i -> i.apply(new ItemStack(CropManager.STARMETAL_FRAGMENT))),
                        "Nine crop fragments make an Astral Sorcery ingot");
                BaseSeed seed = Crops.instance.getBaseSeed(ingot);
                check(seed != null && seed.crop == CropRegistry.STARMETAL, "Astral ingot starts the registered IC2 crop");
                check(Crops.instance.getCropCard(CropManager.ID, "starmetal") == CropRegistry.STARMETAL,
                        "Starmetal is registered with IC2 when Astral Sorcery is loaded");
                checkGrowth(server.getWorld(0));
            } else {
                check(recipe == null && StarmetalCrop.ingot().isEmpty() && !CropRegistry.available().contains(CropRegistry.STARMETAL),
                        "No crop or fragment processing recipe is exposed without Astral Sorcery");
                check(Crops.instance.getCrops().stream().noneMatch(c -> c == CropRegistry.STARMETAL),
                        "IC2 does not register the Starmetal crop without Astral Sorcery");
            }
            CropManager.log.info("STARMETAL_RUNTIME_PASSED expectAstral={}", expected);
        } finally {
            server.initiateShutdown();
        }
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        CropManager.log.info("Starmetal check passed: {}", message);
    }

    private static TileEntity placeCollector(WorldServer world, BlockPos position) throws ReflectiveOperationException {
        Block collector = (Block) Class.forName(ASTRAL + "lib.BlocksAS").getField("collectorCrystal").get(null);
        world.setBlockState(position, collector.getDefaultState(), 3);
        TileEntity tile = world.getTileEntity(position);
        Class<?> propertiesClass = Class.forName(ASTRAL + "item.crystal.CrystalProperties");
        Object properties = propertiesClass.getMethod("getMaxRockProperties").invoke(null);
        Class<?> type = Class.forName(ASTRAL + "block.network.BlockCollectorCrystalBase$CollectorCrystalType");
        Object rock = type.getField("ROCK_CRYSTAL").get(null);
        Object constellation = Class.forName(ASTRAL + "lib.Constellations").getField("aevitas").get(null);
        tile.getClass().getMethod("onPlace", Class.forName(ASTRAL + "constellation.IWeakConstellation"),
                Class.forName(ASTRAL + "constellation.IMinorConstellation"), propertiesClass, UUID.class, type)
                .invoke(tile, constellation, null, properties, new UUID(1, 2), rock);
        for (int i = 0; i < 32; i++) ((ITickable) tile).update();
        return tile;
    }

    private static TileEntityCrop placeCrop(WorldServer world, BlockPos position) {
        world.setBlockState(position.down(), Blocks.FARMLAND.getDefaultState(), 2);
        world.setBlockState(position, IC2Items.getItemAPI().getBlockState("te", "crop"), 2);
        TileEntityCrop crop = new TileEntityCrop();
        world.setTileEntity(position, crop);
        crop.setCrop(CropRegistry.STARMETAL);
        crop.setCurrentSize(3);
        return crop;
    }

    private static void checkGrowth(WorldServer world) throws ReflectiveOperationException {
        BlockPos cropPos = new BlockPos(100040, 140, 100040);
        BlockPos distant = cropPos.east(8);
        BlockPos collectorPos = cropPos.west(2);
        BlockPos roof = cropPos.up(2);
        long time = world.getWorldTime();
        try {
            TileEntityCrop crop = placeCrop(world, cropPos);
            TileEntityCrop withoutCollector = placeCrop(world, distant);
            check(world.canSeeSky(cropPos.up()) && world.canSeeSky(distant.up()), "Both test crops have open sky");
            check(!StarmetalCrop.hasStarlight(world, cropPos) && !CropRegistry.STARMETAL.canGrow(crop),
                    "Open sky without an Astral collector cannot mature Starmetal");
            TileEntity collector = placeCollector(world, collectorPos);
            check((Boolean) collector.getClass().getMethod("doesSeeSky").invoke(collector), "The real collector sees the sky");
            Class<?> skyClass = Class.forName(ASTRAL + "constellation.distribution.ConstellationSkyHandler");
            Object skyHandler = skyClass.getMethod("getInstance").invoke(null);
            Method tickSky = skyClass.getMethod("tick", TickEvent.Type.class, Object[].class);
            boolean active = false;
            for (int night = 0; night < 16 && !active; night++) {
                world.setWorldTime(night * 24000L + 18000L);
                tickSky.invoke(skyHandler, TickEvent.Type.WORLD, new Object[]{world});
                active = StarmetalCrop.hasStarlight(world, cropPos);
            }
            check(active, "A native Astral collector produces real Starlight on at least one test night");
            world.setLightFor(net.minecraft.world.EnumSkyBlock.SKY, cropPos, 0);
            world.setLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, cropPos, 8);
            check(!CropRegistry.STARMETAL.canGrow(crop), "The last stage still respects the IC2 minimum light level");
            world.setLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, distant, 15);
            world.setLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, cropPos, 15);
            check(CropRegistry.STARMETAL.canGrow(crop), "Starlight enables the final crop stage");
            check(!CropRegistry.STARMETAL.canGrow(withoutCollector) && !StarmetalCrop.hasStarlight(world, distant),
                    "The second crop is outside the collector range under the same sky");
            world.setBlockState(roof, Blocks.STONE.getDefaultState(), 3);
            check(!StarmetalCrop.hasStarlight(world, cropPos) && !CropRegistry.STARMETAL.canGrow(crop),
                    "A roof blocks the crop despite a producing collector nearby");
            world.setBlockToAir(roof);
            check(StarmetalCrop.hasStarlight(world, cropPos), "Restoring the crop's sky access restores its Starlight");
            crop.setCurrentSize(4);
            ItemStack harvest = CropRegistry.STARMETAL.getGain(crop);
            check(CropRegistry.STARMETAL.canBeHarvested(crop)
                            && harvest.getItem() == CropManager.STARMETAL_FRAGMENT,
                    "The mature crop yields the Starmetal fragment");
            ItemStack preview = CropRegistry.STARMETAL.previewGain();
            harvest.shrink(1);
            preview.shrink(1);
            check(CropRegistry.STARMETAL.getGain(crop).getCount() == 1 && CropRegistry.STARMETAL.previewGain().getCount() == 1,
                    "Harvested and previewed fragment stacks are independent copies");
        } finally {
            for (BlockPos pos : new BlockPos[]{collectorPos, roof, cropPos, cropPos.down(), distant, distant.down()})
                world.setBlockToAir(pos);
            world.setWorldTime(time);
        }
    }
}
