import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;

/**
 * Builds the authentic IndustrialCraft 2 (IC2 Experimental 2.8.222) style Resource Pack
 * for IC2: Agronomy Expansion (Crop Manager).
 *
 * Reads native 32x32 machine casings, blocks, items, crops, and GUI palettes directly from
 * libs/industrialcraft-2-2.8.222-ex112.jar and composites/maps every Crop Manager texture
 * to match IC2's native look 1:1.
 */
public final class BuildIc2StylePack {
    private static final String VERSION = "0.5.0-alpha12";

    public static void main(String[] args) throws IOException {
        Path root = Paths.get("").toAbsolutePath();
        Path ic2JarPath = root.resolve("libs/industrialcraft-2-2.8.222-ex112.jar");
        if (!Files.isRegularFile(ic2JarPath)) {
            throw new IOException("Missing IC2 jar at: " + ic2JarPath);
        }

        Path srcTexturesDir = root.resolve("src/main/resources/assets/cropmanager/textures");
        Path packDir = root.resolve("dist/IC2-Agronomy-Expansion-IC2-Style-" + VERSION);
        Path dstTexturesDir = packDir.resolve("assets/cropmanager/textures");
        Files.createDirectories(dstTexturesDir);

        try (ZipFile ic2Jar = new ZipFile(ic2JarPath.toFile())) {
            Map<String, BufferedImage> ic2Cache = new HashMap<>();

            // Build all block textures
            generateBlockTextures(ic2Jar, ic2Cache, srcTexturesDir.resolve("blocks"), dstTexturesDir.resolve("blocks"));

            // Build all item textures
            generateItemTextures(ic2Jar, ic2Cache, srcTexturesDir.resolve("items"), dstTexturesDir.resolve("items"));

            // Build all GUI textures with authentic IC2 metallic #C6C6C6 / #555555 / #8B8B8B styling
            generateGuiTextures(ic2Jar, ic2Cache, srcTexturesDir.resolve("gui"), dstTexturesDir.resolve("gui"));

            // Create pack.mcmeta and pack.png (styled with IC2 Cropmatron + Crop Sticks)
            String mcmeta = "{\"pack\":{\"pack_format\":3,\"description\":\"\\u00A7bIC2: Agronomy Expansion \\u00A77- Authentic IC2 Style Pack\"}}";
            Files.write(packDir.resolve("pack.mcmeta"), mcmeta.getBytes(StandardCharsets.UTF_8));

            BufferedImage packIcon = buildIc2PackIcon(ic2Jar, ic2Cache);
            ImageIO.write(packIcon, "PNG", packDir.resolve("pack.png").toFile());
        }

        // Package ZIP archives into dist/ and build/libs/
        Path[] zipTargets = {
            root.resolve("dist/IC2-Agronomy-Expansion-IC2-Style-" + VERSION + ".zip"),
            root.resolve("dist/CropManager-IC2-Style-" + VERSION + ".zip"),
            root.resolve("build/libs/IC2-Agronomy-Expansion-IC2-Style-" + VERSION + ".zip")
        };

        List<Path> allPackFiles = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(packDir)) {
            walk.filter(Files::isRegularFile).forEach(allPackFiles::add);
        }
        Collections.sort(allPackFiles);

        for (Path zipPath : zipTargets) {
            if (zipPath.getParent() != null) {
                Files.createDirectories(zipPath.getParent());
            }
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
                for (Path file : allPackFiles) {
                    addToZip(zos, packDir, file);
                }
            }
            System.out.println("Generated ZIP: " + zipPath);
        }

        System.out.println("SUCCESS: Generated " + allPackFiles.size() + " files in IC2-Style Resource Pack.");
    }

    private static void generateBlockTextures(
            ZipFile ic2Jar,
            Map<String, BufferedImage> cache,
            Path srcBlocks,
            Path dstBlocks) throws IOException {
        Files.createDirectories(dstBlocks);
        Files.createDirectories(dstBlocks.resolve("crops"));
        Files.createDirectories(dstBlocks.resolve("weed_ex_fabricator"));

        // 1. Direct & composited 32x32 IC2 Machine Textures
        Map<String, String> directIc2Map = new HashMap<>();

        // Advanced Crop Manager -> Native IC2 Crop-Matron + Advanced Machine
        directIc2Map.put("advanced_crop_manager_back.png", "assets/ic2/textures/blocks/machine/resource/cropmatron_sides.png");
        directIc2Map.put("advanced_crop_manager_bottom.png", "assets/ic2/textures/blocks/machine/resource/cropmatron_bottom.png");
        directIc2Map.put("advanced_crop_manager_front.png", "assets/ic2/textures/blocks/machine/resource/cropmatron_sides.png");
        directIc2Map.put("advanced_crop_manager_front_active.png", "assets/ic2/textures/blocks/machine/resource/cropmatron_front_active.png");
        directIc2Map.put("advanced_crop_manager_side.png", "assets/ic2/textures/blocks/machine/resource/cropmatron_leftright_active.png");
        directIc2Map.put("advanced_crop_manager_top.png", "assets/ic2/textures/blocks/machine/resource/cropmatron_top.png");

        // Agricultural Monitor -> Native IC2 Crop Harvester + Trading Terminal display
        directIc2Map.put("agricultural_monitor_back.png", "assets/ic2/textures/blocks/machine/resource/crop_harvester_sides.png");
        directIc2Map.put("agricultural_monitor_bottom.png", "assets/ic2/textures/blocks/machine/resource/crop_harvester_bottom.png");
        directIc2Map.put("agricultural_monitor_front.png", "assets/ic2/textures/blocks/personal/trading_terminal_front.png");
        directIc2Map.put("agricultural_monitor_side.png", "assets/ic2/textures/blocks/machine/resource/crop_harvester_sides.png");
        directIc2Map.put("agricultural_monitor_top.png", "assets/ic2/textures/blocks/machine/resource/crop_harvester_top.png");

        // Electric Composter -> Native IC2 Fermenter / Recycler
        directIc2Map.put("electric_composter_back.png", "assets/ic2/textures/blocks/machine/processing/advanced/fermenter_back.png");
        directIc2Map.put("electric_composter_bottom.png", "assets/ic2/textures/blocks/machine/processing/advanced/fermenter_bottom.png");
        directIc2Map.put("electric_composter_front.png", "assets/ic2/textures/blocks/machine/processing/advanced/fermenter_front.png");
        directIc2Map.put("electric_composter_front_active.png", "assets/ic2/textures/blocks/machine/processing/advanced/fermenter_front_active.png");
        directIc2Map.put("electric_composter_side.png", "assets/ic2/textures/blocks/machine/processing/advanced/fermenter_leftright.png");
        directIc2Map.put("electric_composter_top.png", "assets/ic2/textures/blocks/machine/processing/advanced/fermenter_top.png");

        // Grin Grinder -> Native IC2 Macerator
        directIc2Map.put("grin_grinder_back.png", "assets/ic2/textures/blocks/machine/processing/basic/macerator_leftrightback.png");
        directIc2Map.put("grin_grinder_bottom.png", "assets/ic2/textures/blocks/machine/processing/basic/macerator_bottom.png");
        directIc2Map.put("grin_grinder_front.png", "assets/ic2/textures/blocks/machine/processing/basic/macerator_front.png");
        directIc2Map.put("grin_grinder_front_active.png", "assets/ic2/textures/blocks/machine/processing/basic/macerator_front_active.png");
        directIc2Map.put("grin_grinder_side.png", "assets/ic2/textures/blocks/machine/processing/basic/macerator_leftrightback.png");
        directIc2Map.put("grin_grinder_top.png", "assets/ic2/textures/blocks/machine/processing/basic/macerator_top_active.png");

        // Grin Extractor -> Native IC2 Extractor
        directIc2Map.put("grin_extractor_back.png", "assets/ic2/textures/blocks/machine/processing/basic/extractor_back.png");
        directIc2Map.put("grin_extractor_bottom.png", "assets/ic2/textures/blocks/machine/processing/basic/extractor_bottom.png");
        directIc2Map.put("grin_extractor_front.png", "assets/ic2/textures/blocks/machine/processing/basic/extractor_front.png");
        directIc2Map.put("grin_extractor_front_active.png", "assets/ic2/textures/blocks/machine/processing/basic/extractor_front_active.png");
        directIc2Map.put("grin_extractor_side.png", "assets/ic2/textures/blocks/machine/processing/basic/extractor_leftright.png");
        directIc2Map.put("grin_extractor_top.png", "assets/ic2/textures/blocks/machine/processing/basic/extractor_top.png");

        // Weed-Ex Fabricator -> Native IC2 Fluid Canner
        directIc2Map.put("weed_ex_fabricator/back.png", "assets/ic2/textures/blocks/machine/processing/basic/canner_back.png");
        directIc2Map.put("weed_ex_fabricator/bottom.png", "assets/ic2/textures/blocks/machine/processing/basic/canner_bottom.png");
        directIc2Map.put("weed_ex_fabricator/front.png", "assets/ic2/textures/blocks/machine/processing/basic/canner_front.png");
        directIc2Map.put("weed_ex_fabricator/front_active.png", "assets/ic2/textures/blocks/machine/processing/basic/canner_front_active.png");
        directIc2Map.put("weed_ex_fabricator/side.png", "assets/ic2/textures/blocks/machine/processing/basic/canner_leftright.png");
        directIc2Map.put("weed_ex_fabricator/top.png", "assets/ic2/textures/blocks/machine/processing/basic/canner_top.png");

        // Seed Analyzer -> Native IC2 Scanner / Pattern Storage
        directIc2Map.put("seed_analyzer_back.png", "assets/ic2/textures/blocks/machine/uu/scanner_back.png");
        directIc2Map.put("seed_analyzer_bottom.png", "assets/ic2/textures/blocks/machine/uu/scanner_bottom.png");
        directIc2Map.put("seed_analyzer_front.png", "assets/ic2/textures/blocks/machine/uu/scanner_front.png");
        directIc2Map.put("seed_analyzer_side.png", "assets/ic2/textures/blocks/machine/uu/scanner_leftright.png");
        directIc2Map.put("seed_analyzer_top.png", "assets/ic2/textures/blocks/machine/uu/scanner_top.png");

        // Hydroponic Chamber -> Native IC2 Ore Washing Plant / Solar Distiller / Cropmatron
        directIc2Map.put("hydroponic_chamber_back.png", "assets/ic2/textures/blocks/machine/processing/advanced/ore_washing_plant_back.png");
        directIc2Map.put("hydroponic_chamber_bottom.png", "assets/ic2/textures/blocks/machine/processing/advanced/ore_washing_plant_bottom.png");
        directIc2Map.put("hydroponic_chamber_front.png", "assets/ic2/textures/blocks/machine/processing/advanced/ore_washing_plant_front.png");
        directIc2Map.put("hydroponic_chamber_front_active.png", "assets/ic2/textures/blocks/machine/processing/advanced/ore_washing_plant_front_active.png");
        directIc2Map.put("hydroponic_chamber_side.png", "assets/ic2/textures/blocks/machine/processing/advanced/ore_washing_plant_left.png");
        directIc2Map.put("hydroponic_chamber_top.png", "assets/ic2/textures/blocks/machine/fluid/solar_distiller_top.png");

        // Gene Transposer -> Native IC2 Replicator / Thermal Centrifuge
        directIc2Map.put("gene_transposer_front.png", "assets/ic2/textures/blocks/machine/uu/replicator_front.png");
        directIc2Map.put("gene_transposer_front_active.png", "assets/ic2/textures/blocks/machine/uu/replicator_front_active.png");

        // Biogas Weeder -> Native IC2 Fluid Bottler / Crop Harvester
        directIc2Map.put("biogas_weeder_front.png", "assets/ic2/textures/blocks/machine/fluid/fluid_bottler_front.png");
        directIc2Map.put("biogas_weeder_front_active.png", "assets/ic2/textures/blocks/machine/fluid/fluid_bottler_front_active.png");
        directIc2Map.put("biogas_weeder_side.png", "assets/ic2/textures/blocks/machine/fluid/fluid_bottler_leftright.png");
        directIc2Map.put("biogas_weeder_top.png", "assets/ic2/textures/blocks/machine/fluid/fluid_bottler_top.png");

        // Biogas Support Machines -> Semifluid Generator, Fluid Heat Generator, Pump
        directIc2Map.put("biogas_generator.png", "assets/ic2/textures/blocks/generator/electric/semifluid_generator_front_active.png");
        directIc2Map.put("biogas_generator_casing.png", "assets/ic2/textures/blocks/resource/advanced_machine.png");
        directIc2Map.put("biogas_heat_burner.png", "assets/ic2/textures/blocks/generator/heat/fluid_heat_generator_front_active.png");
        directIc2Map.put("biogas_sprayer.png", "assets/ic2/textures/blocks/machine/fluid/pump_front_active.png");

        // Wireless EU Nodes -> Tesla Coil, Teleporter, Magnetizer
        directIc2Map.put("eu_wifi_plug.png", "assets/ic2/textures/blocks/machine/misc/magnetizer_front.png");
        directIc2Map.put("eu_wifi_point.png", "assets/ic2/textures/blocks/machine/misc/teleporter_sides_active.png");
        directIc2Map.put("eu_dish_antenna.png", "assets/ic2/textures/blocks/machine/misc/tesla_coil_sides.png");

        // Crop Database Chest -> Pattern Storage / Personal Safe
        directIc2Map.put("crop_database_chest_back.png", "assets/ic2/textures/blocks/machine/uu/pattern_storage_frontback.png");
        directIc2Map.put("crop_database_chest_bottom.png", "assets/ic2/textures/blocks/machine/uu/pattern_storage_bottom.png");
        directIc2Map.put("crop_database_chest_front.png", "assets/ic2/textures/blocks/personal/personal_chest_front.png");
        directIc2Map.put("crop_database_chest_left.png", "assets/ic2/textures/blocks/machine/uu/pattern_storage_leftright.png");
        directIc2Map.put("crop_database_chest_right.png", "assets/ic2/textures/blocks/machine/uu/pattern_storage_leftright.png");
        directIc2Map.put("crop_database_chest_top.png", "assets/ic2/textures/blocks/machine/uu/pattern_storage_top.png");

        // Multiblocks: Reservoir, Fluid Tank, Silo, Water Tower
        directIc2Map.put("reservoir_casing.png", "assets/ic2/textures/blocks/resource/machine.png");
        directIc2Map.put("reservoir_controller.png", "assets/ic2/textures/blocks/machine/fluid/fluid_regulator_front_active.png");
        directIc2Map.put("reservoir_tank_glass.png", "assets/ic2/textures/blocks/machine/fluid/tank_side.png");
        directIc2Map.put("fluid_tank_casing.png", "assets/ic2/textures/blocks/machine/fluid/tank_top.png");
        directIc2Map.put("fluid_tank_controller.png", "assets/ic2/textures/blocks/machine/fluid/fluid_distributor_front_active.png");
        directIc2Map.put("fluid_tank_iron.png", "assets/ic2/textures/blocks/resource/steel_block.png");
        directIc2Map.put("fluid_tank_band.png", "assets/ic2/textures/blocks/machine/fluid/tank_side.png");
        directIc2Map.put("silo_casing.png", "assets/ic2/textures/blocks/resource/tin_block.png");
        directIc2Map.put("silo_controller.png", "assets/ic2/textures/blocks/machine/misc/sorting_machine_front.png");
        directIc2Map.put("silo_corrugated.png", "assets/ic2/textures/blocks/generator/reactor/reactor_chamber_sides.png");
        directIc2Map.put("silo_glass.png", "assets/ic2/textures/blocks/machine/fluid/tank_side.png");
        directIc2Map.put("silo_roof.png", "assets/ic2/textures/blocks/resource/steel_block.png");

        directIc2Map.put("water_tower_brass.png", "assets/ic2/textures/blocks/resource/bronze_block.png");
        directIc2Map.put("water_tower_controller.png", "assets/ic2/textures/blocks/machine/fluid/condenser_front_active.png");
        directIc2Map.put("water_tower_copper.png", "assets/ic2/textures/blocks/resource/copper_block.png");
        directIc2Map.put("water_tower_glass.png", "assets/ic2/textures/blocks/machine/fluid/tank_side.png");
        directIc2Map.put("water_tower_iron_plate.png", "assets/ic2/textures/blocks/resource/machine.png");
        directIc2Map.put("water_tower_wood.png", "assets/ic2/textures/blocks/resource/rubber_wood_sides.png");

        // Metal storage & structural blocks -> Native IC2 resource blocks
        directIc2Map.put("storage_copper.png", "assets/ic2/textures/blocks/resource/copper_block.png");
        directIc2Map.put("storage_constantan.png", "assets/ic2/textures/blocks/resource/bronze_block.png");
        directIc2Map.put("storage_steel.png", "assets/ic2/textures/blocks/resource/steel_block.png");
        directIc2Map.put("sheetmetal_copper.png", "assets/ic2/textures/blocks/resource/copper_block.png");
        directIc2Map.put("steel_girder.png", "assets/ic2/textures/blocks/resource/steel_block.png");
        directIc2Map.put("steel_girder_top.png", "assets/ic2/textures/blocks/resource/advanced_machine.png");
        directIc2Map.put("industrial_steel_fence.png", "assets/ic2/textures/blocks/resource/steel_block.png");
        directIc2Map.put("treated_garden_wood.png", "assets/ic2/textures/blocks/resource/rubber_wood_sides.png");
        directIc2Map.put("manual_composter_wood.png", "assets/ic2/textures/blocks/resource/rubber_wood_sides.png");
        directIc2Map.put("manual_composter_rim.png", "assets/ic2/textures/blocks/resource/rubber_wood_bottomtop.png");
        directIc2Map.put("raised_planter_side.png", "assets/ic2/textures/blocks/resource/rubber_wood_sides.png");
        directIc2Map.put("farm_lantern.png", "assets/ic2/textures/blocks/machine/misc/luminator_active.png");
        directIc2Map.put("greenhouse_copper_trim.png", "assets/ic2/textures/blocks/resource/copper_block.png");
        directIc2Map.put("greenhouse_wall.png", "assets/ic2/textures/blocks/resource/reinforced_stone.png");
        directIc2Map.put("greenhouse_wall_top.png", "assets/ic2/textures/blocks/resource/machine.png");

        // Pipes & Sprinklers -> IC2 Mining Pipe & Machine Casings
        directIc2Map.put("fluid_pipe.png", "assets/ic2/textures/blocks/wiring/cable/tin_cable_1_light_blue.png");
        directIc2Map.put("fluid_pipe_collar.png", "assets/ic2/textures/blocks/resource/tin_block.png");
        directIc2Map.put("thermal_pipe.png", "assets/ic2/textures/blocks/wiring/cable/copper_cable_0.png");
        directIc2Map.put("thermal_pipe_collar.png", "assets/ic2/textures/blocks/resource/copper_block.png");
        directIc2Map.put("sprinkler_base.png", "assets/ic2/textures/blocks/resource/machine.png");
        directIc2Map.put("sprinkler_diagonal.png", "assets/ic2/textures/blocks/resource/steel_block.png");
        directIc2Map.put("sprinkler_accent_mk1.png", "assets/ic2/textures/blocks/resource/copper_block.png");
        directIc2Map.put("sprinkler_accent_mk2.png", "assets/ic2/textures/blocks/resource/bronze_block.png");
        directIc2Map.put("sprinkler_accent_mk3.png", "assets/ic2/textures/blocks/resource/advanced_machine.png");

        // Pollinator Hive -> IC2 Terraformer / Rubber Wood
        directIc2Map.put("pollinator_hive_front.png", "assets/ic2/textures/blocks/machine/misc/terraformer_sides.png");
        directIc2Map.put("pollinator_hive_front_charged.png", "assets/ic2/textures/blocks/machine/misc/terraformer_sides_active.png");
        directIc2Map.put("pollinator_hive_side.png", "assets/ic2/textures/blocks/resource/rubber_wood_wet_front.png");
        directIc2Map.put("pollinator_hive_top.png", "assets/ic2/textures/blocks/machine/misc/terraformer_top.png");

        // Radioactive Soil -> IC2 Uranium Ore / Basalt composite
        directIc2Map.put("radioactive_soil.png", "assets/ic2/textures/blocks/resource/uranium_block_sides.png");

        // Walk all block textures in src/main/resources/assets/cropmanager/textures/blocks
        List<Path> srcBlockFiles = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(srcBlocks)) {
            walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".png")).forEach(srcBlockFiles::add);
        }

        for (Path srcFile : srcBlockFiles) {
            String rel = srcBlocks.relativize(srcFile).toString().replace('\\', '/');
            Path dstFile = dstBlocks.resolve(rel);
            if (dstFile.getParent() != null) {
                Files.createDirectories(dstFile.getParent());
            }

            if (rel.startsWith("crops/")) {
                BufferedImage cropImg = buildIc2CropTexture(ic2Jar, cache, rel, srcFile);
                ImageIO.write(cropImg, "PNG", dstFile.toFile());
            } else if ("agricultural_monitor_front_active.png".equals(rel)) {
                BufferedImage base = getIc2Image(ic2Jar, cache, "assets/ic2/textures/blocks/personal/trading_terminal_front.png");
                BufferedImage active = addActiveGreenGlow(base);
                ImageIO.write(active, "PNG", dstFile.toFile());
            } else if ("seed_analyzer_front_active.png".equals(rel)) {
                BufferedImage base = getIc2Image(ic2Jar, cache, "assets/ic2/textures/blocks/machine/uu/scanner_front.png");
                BufferedImage active = addActiveCyanGlow(base);
                ImageIO.write(active, "PNG", dstFile.toFile());
            } else if ("biogas_generator_obj.png".equals(rel)) {
                BufferedImage objSheet = buildIc2BiogasObjSheet(ic2Jar, cache);
                ImageIO.write(objSheet, "PNG", dstFile.toFile());
            } else if (directIc2Map.containsKey(rel)) {
                BufferedImage ic2Img = getIc2Image(ic2Jar, cache, directIc2Map.get(rel));
                ImageIO.write(ic2Img, "PNG", dstFile.toFile());
            } else if (rel.contains("greenhouse_glass")) {
                BufferedImage srcImg = ImageIO.read(srcFile.toFile());
                BufferedImage ic2Glass = restyleGlassToIc2Reinforced(ic2Jar, cache, srcImg, rel);
                ImageIO.write(ic2Glass, "PNG", dstFile.toFile());
            } else {
                BufferedImage srcImg = ImageIO.read(srcFile.toFile());
                BufferedImage restyled = restyleBlockToIc2Palette(ic2Jar, cache, srcImg, rel);
                ImageIO.write(restyled, "PNG", dstFile.toFile());
            }
        }
    }

    private static BufferedImage buildIc2CropTexture(
            ZipFile ic2Jar,
            Map<String, BufferedImage> cache,
            String rel,
            Path srcFile) throws IOException {
        String fileName = rel.substring("crops/".length());
        // Direct native IC2 crop mappings
        Map<String, String[]> cropMap = new HashMap<>();
        cropMap.put("weed_crop", new String[]{"weed_1", "weed_2", "weed_3", "weed_5"});
        cropMap.put("resincane", new String[]{"stickreed_1", "stickreed_2", "stickreed_3", "stickreed_4"});
        cropMap.put("cupric_moss", new String[]{"cyprium_1", "cyprium_2", "cyprium_3", "cyprium_4"});
        cropMap.put("stannum_herb", new String[]{"stagnium_1", "stagnium_2", "stagnium_3", "stagnium_4"});
        cropMap.put("lazuli_bloom", new String[]{"cyazint_1", "cyazint_2", "cyazint_3", "cyazint_4"});
        cropMap.put("voltreed", new String[]{"redwheat_1", "redwheat_2", "redwheat_3", "redwheat_4"});
        cropMap.put("glowbloom", new String[]{"aurelia_1", "aurelia_2", "aurelia_3", "aurelia_5"});
        cropMap.put("grinbloom", new String[]{"venomilia_1", "venomilia_3", "venomilia_4", "venomilia_6"});
        cropMap.put("bioreed", new String[]{"hops_1", "hops_3", "hops_5", "hops_7"});
        cropMap.put("quartzreed", new String[]{"diareed_1", "diareed_2", "diareed_3", "diareed_4"});
        cropMap.put("sulfurbud", new String[]{"blazereed_1", "blazereed_2", "blazereed_3", "blazereed_4"});
        cropMap.put("lithivine", new String[]{"plumbiscus_1", "plumbiscus_2", "plumbiscus_3", "plumbiscus_4"});
        cropMap.put("cryolotus", new String[]{"Tearstalks_1", "Tearstalks_2", "Tearstalks_3", "Tearstalks_4"});
        cropMap.put("nitrobulb", new String[]{"creeper_weed_1", "creeper_weed_2", "creeper_weed_3", "creeper_weed_4"});
        cropMap.put("radbloom", new String[]{"shining_1", "shining_2", "shining_3", "shining_5"});
        cropMap.put("irid_moss", new String[]{"ferru_1", "ferru_2", "ferru_3", "ferru_4"});

        int dot = fileName.lastIndexOf('.');
        String base = fileName.substring(0, dot);
        int lastUnderscore = base.lastIndexOf('_');
        if (lastUnderscore > 0) {
            String cropName = base.substring(0, lastUnderscore);
            int stage = Integer.parseInt(base.substring(lastUnderscore + 1));
            String[] stages = cropMap.get(cropName);
            if (stages != null && stage >= 1 && stage <= stages.length) {
                String ic2CropEntry = "assets/ic2/textures/blocks/crop/" + stages[stage - 1] + ".png";
                if (ic2Jar.getEntry(ic2CropEntry) != null) {
                    return getIc2Image(ic2Jar, cache, ic2CropEntry);
                }
            }
        }
        return ImageIO.read(srcFile.toFile());
    }

    private static void generateItemTextures(
            ZipFile ic2Jar,
            Map<String, BufferedImage> cache,
            Path srcItems,
            Path dstItems) throws IOException {
        Files.createDirectories(dstItems);

        // Map every Crop Manager item to an authentic native IC2 item texture or composite
        Map<String, BufferedImage> itemOutputs = new HashMap<>();

        // Tools & Analyzers
        itemOutputs.put("agricultural_probe.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/cropnalyzer.png"));
        itemOutputs.put("crossing_tool.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/weeding_trowel.png"));
        itemOutputs.put("portable_crop_database.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/tool/electric/advanced_scanner.png"));
        itemOutputs.put("upgrade_linker.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/tool/frequency_transmitter.png"));
        itemOutputs.put("grinding_blade.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crafting/steel_block_cutting_blade.png"));

        // Agricultural Manual -> IC2 Circuit + Crop Seed Bag emblem
        itemOutputs.put("agricultural_manual.png",
                overlayBadge(
                        getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/tool/tool_box.png"),
                        getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/crop_stick.png")));

        // Upgrades -> Native IC2 Upgrade Circuit frames
        itemOutputs.put("wireless_eu_upgrade.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/upgrade/energy_storage.png"));
        itemOutputs.put("wireless_range_upgrade.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/upgrade/remote_interface.png"));
        itemOutputs.put("weed_killer_upgrade.png",
                overlayCornerTint(
                        getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/upgrade/overclocker.png"),
                        getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/weed_ex.png")));
        itemOutputs.put("harvest_transfer_upgrade.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/upgrade/advanced_pulling.png"));

        // Bio & Agronomy Items -> Native IC2 Crop & Crafting items
        itemOutputs.put("bio_fiber.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crafting/bio_chaff.png"));
        itemOutputs.put("organic_compost.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crafting/compressed_plants.png"));
        itemOutputs.put("catalytic_fertilizer.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/fertilizer.png"));
        itemOutputs.put("mutagenic_powder.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/grin_powder.png"));
        itemOutputs.put("nitro_essence.png",
                getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/resource/dust/energium.png"));
        itemOutputs.put("weed_seed.png",
                overlayCornerTint(
                        getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/crop_seed_bag.png"),
                        getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/weed.png")));

        try (Stream<Path> walk = Files.walk(srcItems)) {
            List<Path> files = new ArrayList<>();
            walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".png")).forEach(files::add);
            for (Path srcFile : files) {
                String name = srcFile.getFileName().toString();
                BufferedImage out = itemOutputs.get(name);
                if (out == null) {
                    out = ImageIO.read(srcFile.toFile());
                }
                ImageIO.write(out, "PNG", dstItems.resolve(name).toFile());
            }
        }
    }

    private static void generateGuiTextures(
            ZipFile ic2Jar,
            Map<String, BufferedImage> cache,
            Path srcGui,
            Path dstGui) throws IOException {
        Files.createDirectories(dstGui);

        List<Path> guiFiles = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(srcGui)) {
            walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".png")).forEach(guiFiles::add);
        }

        for (Path srcFile : guiFiles) {
            String name = srcFile.getFileName().toString();
            BufferedImage srcImg = ImageIO.read(srcFile.toFile());
            BufferedImage ic2Gui = toAuthenticIc2Gui(srcImg, "guide_book.png".equals(name));
            ImageIO.write(ic2Gui, "PNG", dstGui.resolve(name).toFile());
        }
    }

    /**
     * Normalizes GUI textures to authentic IndustrialCraft 2 metallic #C6C6C6 body,
     * #8B8B8B recessed slot backgrounds, #373737 top-left inner shadow, #FFFFFF bottom-right highlight,
     * and crisp #555555 IC2 bevel lines.
     */
    private static BufferedImage toAuthenticIc2Gui(BufferedImage src, boolean isGuideBook) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a == 0) {
                    out.setRGB(x, y, 0);
                    continue;
                }
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                int spread = max - min;

                if (spread <= 12 || (isGuideBook && spread <= 48 && r >= g && g >= b && max >= 135)) {
                    int lum = (r + g + b) / 3;
                    int mapped;
                    if (lum >= 235) {
                        mapped = 0xFFFFFF; // pure IC2 white bevel highlight
                    } else if (lum >= 186) {
                        mapped = 0xC6C6C6; // authentic IC2 gui_cropmatron body (#C6C6C6)
                    } else if (lum >= 165) {
                        mapped = 0xB0B0B0; // IC2 secondary machine frame panel
                    } else if (lum >= 132) {
                        mapped = 0x8B8B8B; // authentic IC2 slot recess (#8B8B8B)
                    } else if (lum >= 98) {
                        mapped = 0x727272; // IC2 slot inner glyph
                    } else if (lum >= 64) {
                        mapped = 0x555555; // IC2 dark border bevel (#555555)
                    } else if (lum >= 28) {
                        mapped = 0x373737; // IC2 slot top-left shadow (#373737)
                    } else {
                        mapped = 0x000000; // outer black outline
                    }
                    out.setRGB(x, y, (a << 24) | mapped);
                } else {
                    out.setRGB(x, y, argb);
                }
            }
        }
        return out;
    }

    private static BufferedImage buildIc2BiogasObjSheet(ZipFile ic2Jar, Map<String, BufferedImage> cache) throws IOException {
        BufferedImage out = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        BufferedImage advMachine = getIc2Image(ic2Jar, cache, "assets/ic2/textures/blocks/resource/advanced_machine.png");
        BufferedImage semiFluid = getIc2Image(ic2Jar, cache, "assets/ic2/textures/blocks/generator/electric/semifluid_generator_front_active.png");
        BufferedImage copperBlock = getIc2Image(ic2Jar, cache, "assets/ic2/textures/blocks/resource/copper_block.png");
        BufferedImage tankSide = getIc2Image(ic2Jar, cache, "assets/ic2/textures/blocks/machine/fluid/tank_side.png");

        Graphics2D g = out.createGraphics();
        for (int ty = 0; ty < 4; ty++) {
            for (int tx = 0; tx < 4; tx++) {
                BufferedImage tile;
                if (ty == 0) {
                    tile = advMachine;
                } else if (ty == 1) {
                    tile = semiFluid;
                } else if (ty == 2) {
                    tile = copperBlock;
                } else {
                    tile = tankSide;
                }
                g.drawImage(tile, tx * 32, ty * 32, 32, 32, null);
            }
        }
        g.dispose();
        return out;
    }

    private static BufferedImage restyleGlassToIc2Reinforced(
            ZipFile ic2Jar,
            Map<String, BufferedImage> cache,
            BufferedImage src,
            String rel) throws IOException {
        BufferedImage casing = getIc2Image(ic2Jar, cache,
                rel.contains("timber")
                        ? "assets/ic2/textures/blocks/resource/rubber_wood_sides.png"
                        : "assets/ic2/textures/blocks/resource/steel_block.png");
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a == 0) {
                    out.setRGB(x, y, 0);
                    continue;
                }
                if (a >= 230) {
                    // Frame border -> map to IC2 steel / rubber wood pixel
                    int cx = (x * casing.getWidth()) / w;
                    int cy = (y * casing.getHeight()) / h;
                    int cRgb = casing.getRGB(cx, cy) & 0xFFFFFF;
                    out.setRGB(x, y, (a << 24) | cRgb);
                } else {
                    // Translucent IC2 reinforced glass tint
                    out.setRGB(x, y, (a << 24) | 0xB8D8E8);
                }
            }
        }
        return out;
    }

    private static BufferedImage restyleBlockToIc2Palette(
            ZipFile ic2Jar,
            Map<String, BufferedImage> cache,
            BufferedImage src,
            String rel) throws IOException {
        BufferedImage machine = getIc2Image(ic2Jar, cache, "assets/ic2/textures/blocks/resource/machine.png");
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a == 0) {
                    out.setRGB(x, y, 0);
                    continue;
                }
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                int spread = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                if (spread <= 18) {
                    int mx = (x * machine.getWidth()) / w;
                    int my = (y * machine.getHeight()) / h;
                    int mRgb = machine.getRGB(mx, my) & 0xFFFFFF;
                    int mr = (mRgb >>> 16) & 0xFF;
                    int mg = (mRgb >>> 8) & 0xFF;
                    int mb = mRgb & 0xFF;
                    int nr = Math.min(255, (r + mr) / 2);
                    int ng = Math.min(255, (g + mg) / 2);
                    int nb = Math.min(255, (b + mb) / 2);
                    out.setRGB(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
                } else {
                    out.setRGB(x, y, argb);
                }
            }
        }
        return out;
    }

    private static BufferedImage addActiveGreenGlow(BufferedImage base) {
        int w = base.getWidth();
        int h = base.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = base.getRGB(x, y);
                if (x >= w / 4 && x < (w * 3) / 4 && y >= h / 4 && y < (h * 5) / 8) {
                    int r = (argb >>> 16) & 0xFF;
                    int g = Math.min(255, ((argb >>> 8) & 0xFF) + 70);
                    int b = (argb & 0xFF);
                    out.setRGB(x, y, (0xFF << 24) | (r << 16) | (g << 8) | b);
                } else {
                    out.setRGB(x, y, argb);
                }
            }
        }
        return out;
    }

    private static BufferedImage addActiveCyanGlow(BufferedImage base) {
        int w = base.getWidth();
        int h = base.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = base.getRGB(x, y);
                if (x >= w / 4 && x < (w * 3) / 4 && y >= h / 4 && y < (h * 3) / 4) {
                    int r = (argb >>> 16) & 0xFF;
                    int g = Math.min(255, ((argb >>> 8) & 0xFF) + 55);
                    int b = Math.min(255, (argb & 0xFF) + 85);
                    out.setRGB(x, y, (0xFF << 24) | (r << 16) | (g << 8) | b);
                } else {
                    out.setRGB(x, y, argb);
                }
            }
        }
        return out;
    }

    private static BufferedImage overlayCornerTint(BufferedImage base, BufferedImage badge) {
        int w = base.getWidth();
        int h = base.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(base, 0, 0, null);
        g.drawImage(badge, w / 3, h / 3, (w * 2) / 3, (h * 2) / 3, null);
        g.dispose();
        return out;
    }

    private static BufferedImage overlayBadge(BufferedImage base, BufferedImage badge) {
        int w = base.getWidth();
        int h = base.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(base, 0, 0, null);
        g.drawImage(badge, 2, 2, w - 4, h - 4, null);
        g.dispose();
        return out;
    }

    private static BufferedImage buildIc2PackIcon(ZipFile ic2Jar, Map<String, BufferedImage> cache) throws IOException {
        BufferedImage icon = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        BufferedImage cropmatron = getIc2Image(ic2Jar, cache, "assets/ic2/textures/blocks/machine/resource/cropmatron_front_active.png");
        BufferedImage cropnalyzer = getIc2Image(ic2Jar, cache, "assets/ic2/textures/items/crop/cropnalyzer.png");

        Graphics2D g = icon.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(cropmatron, 0, 0, 64, 64, null);
        g.drawImage(cropnalyzer, 32, 32, 30, 30, null);
        g.setColor(new Color(0x55, 0x55, 0x55));
        g.drawRect(0, 0, 63, 63);
        g.dispose();
        return icon;
    }

    private static BufferedImage getIc2Image(ZipFile ic2Jar, Map<String, BufferedImage> cache, String entryPath) throws IOException {
        BufferedImage cached = cache.get(entryPath);
        if (cached != null) {
            return cached;
        }
        ZipEntry entry = ic2Jar.getEntry(entryPath);
        if (entry == null) {
            throw new IOException("Missing IC2 entry in JAR: " + entryPath);
        }
        try (InputStream in = ic2Jar.getInputStream(entry)) {
            BufferedImage img = ImageIO.read(in);
            if (img == null) {
                throw new IOException("Failed to decode IC2 PNG: " + entryPath);
            }
            cache.put(entryPath, img);
            return img;
        }
    }

    private static void addToZip(ZipOutputStream zos, Path root, Path file) throws IOException {
        String entryName = root.relativize(file).toString().replace('\\', '/');
        ZipEntry entry = new ZipEntry(entryName);
        zos.putNextEntry(entry);
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        Files.copy(file, buf);
        zos.write(buf.toByteArray());
        zos.closeEntry();
    }
}
