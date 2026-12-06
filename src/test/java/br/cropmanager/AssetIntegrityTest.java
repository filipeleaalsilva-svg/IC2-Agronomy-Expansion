package br.cropmanager;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.Test;
import static org.junit.Assert.*;

/** Verifies models, blockstates, textures, GUI dimensions, and translations on disk. */
public final class AssetIntegrityTest {
    private static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "cropmanager");
    private static final Pattern MODEL_REF = Pattern.compile("\"(?:model|parent)\"\\s*:\\s*\"cropmanager:([^\"]+)\"");
    private static final Pattern TEXTURE_REF = Pattern.compile("\"cropmanager:((?:blocks|items)/[^\"]+)\"");
    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    @Test
    public void weedExFactoryModelsFitTheirBlocksAndUse16PixelRgbaTextures() throws IOException {
        JsonParser parser = new JsonParser();
        for (String name : new String[]{"crusher", "primary_reactor", "maturation_reactor", "synthesizer"}) {
            String[] suffixes = "crusher".equals(name) ? new String[]{"", "_active", "_top", "_top_active"}
                    : "synthesizer".equals(name) ? new String[]{"", "_active", "_top"} : new String[]{"", "_top"};
            for (String suffix : suffixes) {
                Path path = ASSETS.resolve("models/block/weed_ex_" + name + suffix + ".json");
                JsonObject model = parser.parse(new String(Files.readAllBytes(path), StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject textures = model.getAsJsonObject("textures");
                for (java.util.Map.Entry<String, JsonElement> entry : textures.entrySet()) {
                    String sprite = entry.getValue().getAsString();
                    assertTrue(path.toString(), sprite.startsWith("cropmanager:blocks/"));
                    assertPngSize(ASSETS.resolve("textures/" + sprite.substring("cropmanager:".length()) + ".png"), 16, 16);
                }
                int glassWalls = 0;
                for (JsonElement element : model.getAsJsonArray("elements")) {
                    JsonObject part = element.getAsJsonObject();
                    if (part.get("name").getAsString().startsWith("glass_")) glassWalls++;
                    for (int axis = 0; axis < 3; axis++) {
                        double from = part.getAsJsonArray("from").get(axis).getAsDouble();
                        double to = part.getAsJsonArray("to").get(axis).getAsDouble();
                        assertTrue(path.toString(), from >= 0 && from < to && to <= 16);
                    }
                    for (java.util.Map.Entry<String, JsonElement> face : part.getAsJsonObject("faces").entrySet()) {
                        String ref = face.getValue().getAsJsonObject().get("texture").getAsString();
                        assertTrue(path.toString(), ref.startsWith("#") && textures.has(ref.substring(1)));
                    }
                }
                if (name.endsWith("reactor") && "_top".equals(suffix)) assertEquals(path.toString(), 4, glassWalls);
            }
        }
    }

    @Test
    public void synthesizerRaisedPanelShowsTheConsoleInBothStates() throws IOException {
        for (String suffix : new String[]{"", "_active"}) {
            Path path = ASSETS.resolve("models/block/weed_ex_synthesizer" + suffix + ".json");
            JsonObject model = new JsonParser().parse(new String(Files.readAllBytes(path),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            int panels = 0;
            for (JsonElement element : model.getAsJsonArray("elements")) {
                JsonObject part = element.getAsJsonObject();
                if (!part.has("name") || !"raised_console".equals(part.get("name").getAsString())) continue;
                String front = part.getAsJsonObject("faces").getAsJsonObject("north").get("texture").getAsString();
                assertEquals("#console" + suffix, front);
                panels++;
            }
            assertEquals(path.toString(), 1, panels);
        }
    }

    @Test
    public void agriculturalReservoirIsSquare3x5x3AndKeepsItsGlassFaces() throws IOException {
        java.util.List<double[]> vertices = new java.util.ArrayList<>();
        String material = "";
        int glassFaces = 0;
        double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        for (String line : Files.readAllLines(ASSETS.resolve("models/block/agricultural_reservoir.obj"), StandardCharsets.UTF_8)) {
            String[] fields = line.trim().split("\\s+");
            if (fields[0].equals("usemtl")) material = fields[1];
            if (fields[0].equals("v")) {
                double y = Double.parseDouble(fields[2]);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
                vertices.add(new double[]{Double.parseDouble(fields[1]), y, Double.parseDouble(fields[3])});
            }
            if (!fields[0].equals("f")) continue;
            assertEquals("Reservoir renderer requires quads", 5, fields.length);
            if (material.equals("glass")) glassFaces++;
        }
        assertTrue("Expected non-empty vertices", !vertices.isEmpty());
        assertEquals(0.0, minY, 0.001);
        assertEquals(5.0, maxY, 0.001);
        assertEquals("Keep the two front level-view glass surfaces", 2, glassFaces);
    }

    @Test
    public void fluidPipeSleevesAreSeparateFromArmsOnEveryFace() throws IOException {
        Path models = ASSETS.resolve("models/block");
        JsonObject arm = new JsonParser().parse(new String(Files.readAllBytes(
                models.resolve("fluid_pipe_arm.json")), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(1, arm.getAsJsonArray("elements").size());
        JsonObject body = arm.getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals("pipe_body", body.get("name").getAsString());
        assertEquals(0, body.getAsJsonArray("from").get(2).getAsInt());
        for (String name : new String[]{"fluid_pipe", "advanced_fluid_pipe", "fluid_pipe_valve",
                "fluid_pipe_check", "fluid_pipe_router", "fluid_pipe_overflow"}) {
            JsonObject state = new JsonParser().parse(new String(Files.readAllBytes(
                    ASSETS.resolve("blockstates/" + name + ".json")), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String face : new String[]{"north", "south", "up", "down", "west", "east"}) {
                int arms = 0, collars = 0;
                for (JsonElement entry : state.getAsJsonArray("multipart")) {
                    JsonObject part = entry.getAsJsonObject();
                    JsonObject when = part.getAsJsonObject("when");
                    if (when == null || !when.has(face)) continue;
                    String model = part.getAsJsonObject("apply").get("model").getAsString();
                    if (model.equals("cropmanager:fluid_pipe_arm")) {
                        assertEquals("plain|collar", when.get(face).getAsString());
                        arms++;
                    }
                    if (model.equals("cropmanager:fluid_pipe_collar")) {
                        assertEquals("collar", when.get(face).getAsString());
                        collars++;
                    }
                }
                assertEquals(name + " arm " + face, 1, arms);
                assertEquals(name + " collar " + face, 1, collars);
            }
        }
        for (String tex : new String[]{"fluid_pipe", "fluid_pipe_collar", "advanced_fluid_pipe", "fluid_pipe_check",
                "fluid_pipe_router", "fluid_pipe_overflow", "fluid_pipe_valve_on", "fluid_pipe_valve_off"}) {
            assertPngSize(ASSETS.resolve("textures/blocks/" + tex + ".png"), 16, 16);
        }
    }

    @Test
    public void hydroponicColumnModelsStayWithinTheirBlock() throws IOException {
        verifyJsonRefs(ASSETS.resolve("blockstates/hydroponic_chamber_part.json"), true);
        for (String model : new String[]{"hydroponic_chamber", "hydroponic_chamber_active",
                "hydroponic_chamber_middle", "hydroponic_chamber_middle_active",
                "hydroponic_chamber_top", "../item/hydroponic_chamber"}) {
            Path path = ASSETS.resolve("models/block/" + model + ".json");
            JsonObject json = new JsonParser().parse(new String(Files.readAllBytes(path),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement element : json.getAsJsonArray("elements")) {
                JsonObject part = element.getAsJsonObject();
                String name = part.get("name").getAsString();
                assertFalse("Roof gantry above the glass", name.startsWith("gantry_"));
                if (name.equals("dome_top_cap")) {
                    for (java.util.Map.Entry<String, JsonElement> face : part.getAsJsonObject("faces").entrySet()) {
                        assertEquals("#4", face.getValue().getAsJsonObject().get("texture").getAsString());
                    }
                }
                for (String direction : new String[]{"from", "to"}) {
                    for (JsonElement coordinate : element.getAsJsonObject().getAsJsonArray(direction)) {
                        double value = coordinate.getAsDouble();
                        assertTrue(path + " has a coordinate outside [0,16]: " + value,
                                value >= 0 && value <= 16);
                    }
                }
            }
        }
    }

    @Test
    public void everyBlockAndItemHasModelsAndTextures() throws IOException {
        String[] blocks = {
                "crop_manager", "advanced_crop_manager", "agricultural_monitor", "electric_composter",
                "biogas_weeder", "industrial_mixer", "industrial_mixer_casing", "grin_grinder", "grin_extractor",
                "thermal_pipe", "biogas_heat_burner", "biogas_generator", "biogas_generator_casing", "biogas_sprayer", "seed_analyzer", "manual_composter", "radioactive_soil",
                "sprinkler_mk1", "sprinkler_mk2", "sprinkler_mk3", "overhead_irrigation_pipe", "hanging_sprinkler", "crop_database_chest"
                , "agricultural_reservoir", "reservoir_casing", "pollinator_hive", "greenhouse_glass",
                "timber_greenhouse_glass", "luminous_greenhouse_glass", "reinforced_greenhouse_glass", "steel_framed_greenhouse_glass",
                "greenhouse_glass_pane", "timber_greenhouse_glass_pane",
                "luminous_greenhouse_glass_pane", "reinforced_greenhouse_glass_pane", "steel_framed_greenhouse_glass_pane",
                "steel_framed_greenhouse_glass_stairs", "greenhouse_glass_stairs", "timber_greenhouse_glass_stairs",
                "luminous_greenhouse_glass_stairs", "reinforced_greenhouse_glass_stairs",
                "fluid_tank", "fluid_tank_casing", "fuel_tank", "fuel_tank_casing", "agricultural_silo", "silo_casing", "fluid_pipe",
                "fluid_pipe_valve", "fluid_pipe_router", "advanced_fluid_pipe", "fluid_pipe_overflow", "fluid_pipe_check", "pressurized_fluid_pipe",
                "greenhouse_frame", "timber_greenhouse_frame", "reinforced_greenhouse_frame",
                "garden_trellis", "raised_planter_bed", "steel_girder", "timber_steel_girder", "industrial_factory_base",
                "greenhouse_wall", "timber_greenhouse_wall", "reinforced_greenhouse_wall",
                "industrial_steel_fence", "treated_garden_fence", "treated_garden_gate", "greenhouse_catwalk",
                "farm_lantern", "wooden_sconce", "industrial_lantern", "glass_lamp",
                "hydroponic_chamber", "gene_transposer", "greenhouse_heater", "surface_redstone_wire", "machine_manager", "hybrid_fiber_cable",
                "weed_ex_crusher", "weed_ex_primary_reactor", "weed_ex_maturation_reactor", "weed_ex_synthesizer", "weed_ex_pressurizer"
        };
        for (String block : blocks) {
            Path bs = ASSETS.resolve("blockstates").resolve(block + ".json");
            assertTrue("Missing blockstate: " + bs, Files.isRegularFile(bs));
            verifyJsonRefs(bs, true);

            Path itemModel = ASSETS.resolve("models").resolve("item").resolve(block + ".json");
            assertTrue("Missing item model for block: " + itemModel, Files.isRegularFile(itemModel));
            verifyJsonRefs(itemModel, false);
        }
        assertPngSize(ASSETS.resolve("textures/blocks/greenhouse_heater.png"), 16, 16);
        assertPngSize(ASSETS.resolve("textures/blocks/surface_redstone_wire.png"), 16, 16);
        assertPngSize(ASSETS.resolve("textures/blocks/machine_manager_front.png"), 16, 16);
        assertPngSize(ASSETS.resolve("textures/blocks/hybrid_fiber_cable.png"), 16, 16);

        String[] seedBags = {
                "seed_bag_grinbloom", "seed_bag_bioreed", "seed_bag_nitrobulb", "seed_bag_lazuli_bloom",
                "seed_bag_irid_moss", "seed_bag_radbloom", "seed_bag_glowbloom", "seed_bag_quartzreed",
                "seed_bag_lithivine", "seed_bag_sulfurbud", "seed_bag_resincane", "seed_bag_cryolotus",
                "seed_bag_cupric_moss", "seed_bag_stannum_herb", "seed_bag_voltreed", "seed_bag_weed_crop",
                "seed_bag_osmium", "seed_bag_starmetal", "seed_bag_ardite", "seed_bag_cobalt"
        };
        String[] items = {
                "multiblock_projector", "agricultural_probe", "weed_killer_upgrade", "wireless_range_upgrade",
                "harvest_transfer_upgrade", "wireless_eu_upgrade", "grinding_blade",
                "organic_compost", "catalytic_fertilizer", "nitro_essence", "bio_fiber", "weed_seed",
                "portable_crop_database", "upgrade_linker", "mutagenic_powder",
                "reservoir_capacity", "reservoir_pump", "reservoir_reserve", "agricultural_manual", "crossing_tool", "osmium_fragment", "starmetal_fragment",
                "item_filter", "advanced_item_filter", "limit_item_filter", "fluid_filter", "advanced_fluid_filter", "extract_upgrade", "extract_limiter_upgrade",
                "seed_bag_grinbloom", "seed_bag_bioreed", "seed_bag_nitrobulb", "seed_bag_lazuli_bloom",
                "seed_bag_irid_moss", "seed_bag_radbloom", "seed_bag_glowbloom", "seed_bag_quartzreed",
                "seed_bag_lithivine", "seed_bag_sulfurbud", "seed_bag_resincane", "seed_bag_cryolotus",
                "seed_bag_cupric_moss", "seed_bag_stannum_herb", "seed_bag_voltreed", "seed_bag_weed_crop",
                "seed_bag_osmium", "seed_bag_starmetal", "seed_bag_ardite", "seed_bag_cobalt"
        };
        for (String item : items) {
            Path itemModel = ASSETS.resolve("models").resolve("item").resolve(item + ".json");
            assertTrue("Missing item model: " + itemModel, Files.isRegularFile(itemModel));
            verifyJsonRefs(itemModel, false);
        }
        for (String seedBag : seedBags) {
            assertPngSize(ASSETS.resolve("textures/items/" + seedBag + ".png"), 16, 16);
        }
    }

    @Test
    public void guiTexturesHaveExpectedDimensions() throws IOException {
        String[] gui512 = {
                "equipment_analyzer", "equipment_composter", "equipment_extractor", "equipment_grinder",
                "equipment_hydroponic", "equipment_mixer", "equipment_monitor",
                "equipment_monitor_compact", "equipment_transposer", "equipment_weeder_compact", "equipment_weeder_expanded",
                "manager_advanced", "manager_advanced_compact", "manager_basic"
        };
        Path darkGuiDir = ASSETS.resolve("textures").resolve("gui").resolve("dark");
        for (String name : gui512) {
            assertPngSize(ASSETS.resolve("textures").resolve("gui").resolve(name + ".png"), 512, 512);
            assertPngSize(darkGuiDir.resolve(name + ".png"), 512, 512);
        }
        assertPngSize(darkGuiDir.resolve("guide_book.png"), 512, 512);
        for (String name256 : new String[] {
                "agricultural_reservoir", "fluid_tank", "fuel_tank", "agricultural_silo", "crop_database_chest"
        }) {
            assertPngSize(darkGuiDir.resolve(name256 + ".png"), 256, 256);
        }
        assertPngSize(darkGuiDir.resolve("crop_database_drawer.png"), 128, 128);
        BufferedImage darkMonitor = ImageIO.read(darkGuiDir.resolve("equipment_monitor.png").toFile());
        assertNotNull("Unreadable dark equipment_monitor.png", darkMonitor);
        assertEquals("Dark equipment_monitor.png RGB at (10, 10)", 0x1C1C1D, darkMonitor.getRGB(10, 10) & 0x00FFFFFF);
        assertPngSize(ASSETS.resolve("textures/gui/agricultural_reservoir.png"), 256, 256);
        assertPngSize(ASSETS.resolve("textures/gui/fluid_tank.png"), 256, 256);
        assertPngSize(ASSETS.resolve("textures/gui/fuel_tank.png"), 256, 256);
        assertPngSize(ASSETS.resolve("textures/gui/agricultural_silo.png"), 256, 256);
        for (String texture : new String[] {"fluid_tank_iron", "fluid_tank_band", "fluid_tank_casing", "fluid_tank_controller", "fuel_tank_casing", "fuel_tank_controller"})
            assertPngSize(ASSETS.resolve("textures/blocks/" + texture + ".png"), 16, 16);
        for (String hdTex : new String[] {"fluid_tank_hd_shell", "fluid_tank_hd_steel", "fluid_tank_hd_band",
                "fluid_tank_hd_copper", "fluid_tank_hd_deck", "fluid_tank_hd_controller",
                "reservoir_32_steel", "reservoir_32_iron_plate", "reservoir_32_wood",
                "reservoir_32_sheetmetal_copper", "reservoir_32_storage_copper", "reservoir_32_copper",
                "reservoir_32_brass", "reservoir_32_controller"})
            assertPngSize(ASSETS.resolve("textures/blocks/" + hdTex + ".png"), 32, 32);
        assertPngSize(ASSETS.resolve("textures/blocks/biogas_generator_obj.png"), 192, 192);
        assertPngSize(ASSETS.resolve("textures/blocks/fuel_tank_atlas.png"), 256, 256);
        assertPngSize(ASSETS.resolve("textures/blocks/agricultural_silo_atlas.png"), 128, 128);
        for (String texture : new String[] {"silo_casing", "silo_controller", "silo_corrugated", "silo_roof", "silo_glass",
                "silo_body_sheet", "silo_hopper_sheet", "silo_copper_sheet", "silo_roof_sheet"})
            assertPngSize(ASSETS.resolve("textures/blocks/" + texture + ".png"), 16, 16);
        assertTrue("Missing agricultural_reservoir.obj", Files.isRegularFile(ASSETS.resolve("models/block/agricultural_reservoir.obj")));
        assertTrue("Missing agricultural_reservoir.mtl", Files.isRegularFile(ASSETS.resolve("models/block/agricultural_reservoir.mtl")));
        assertTrue("Missing fluid_tank.obj", Files.isRegularFile(ASSETS.resolve("models/block/fluid_tank.obj")));
        assertTrue("Missing fluid_tank.mtl", Files.isRegularFile(ASSETS.resolve("models/block/fluid_tank.mtl")));
        assertTrue("Missing fuel_tank.obj", Files.isRegularFile(ASSETS.resolve("models/block/fuel_tank.obj")));
        assertTrue("Missing fuel_tank.mtl", Files.isRegularFile(ASSETS.resolve("models/block/fuel_tank.mtl")));
        assertTrue("Missing agricultural_silo.obj", Files.isRegularFile(ASSETS.resolve("models/block/agricultural_silo.obj")));
        assertTrue("Missing agricultural_silo.mtl", Files.isRegularFile(ASSETS.resolve("models/block/agricultural_silo.mtl")));
        java.util.List<String> siloLines = Files.readAllLines(ASSETS.resolve("models/block/agricultural_silo.obj"), StandardCharsets.UTF_8);
        int siloQuads = 0;
        boolean siloHasGlass = false;
        double siloMinY = Double.MAX_VALUE;
        double siloMaxY = -Double.MAX_VALUE;
        for (String line : siloLines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("v ")) {
                double y = Double.parseDouble(trimmed.split("\\s+")[2]);
                if (y < siloMinY) siloMinY = y;
                if (y > siloMaxY) siloMaxY = y;
            } else if ("usemtl glass".equals(trimmed)) {
                siloHasGlass = true;
            } else if (trimmed.startsWith("f ")) {
                assertEquals("Silo OBJ face must be a quad: " + trimmed, 5, trimmed.split("\\s+").length);
                siloQuads++;
            }
        }
        assertTrue("agricultural_silo.obj must contain glass material", siloHasGlass);
        assertTrue("agricultural_silo.obj must contain quad faces", siloQuads > 0);
        assertEquals(0.0, siloMinY, 0.01);
        assertEquals(7.0, siloMaxY, 0.01);
        assertTrue("Missing biogas_generator.obj", Files.isRegularFile(ASSETS.resolve("models/block/biogas_generator.obj")));
        assertTrue("Missing biogas_generator.mtl", Files.isRegularFile(ASSETS.resolve("models/block/biogas_generator.mtl")));
        for (String part : new String[] {"body", "bowl", "head_housing", "lid_guard", "spiral_hook"}) {
            assertTrue("Missing industrial_mixer_" + part + ".obj",
                    Files.isRegularFile(ASSETS.resolve("models/block/industrial_mixer_" + part + ".obj")));
            assertTrue("Missing industrial_mixer_" + part + ".mtl",
                    Files.isRegularFile(ASSETS.resolve("models/block/industrial_mixer_" + part + ".mtl")));
        }
        assertPngSize(ASSETS.resolve("textures/blocks/industrial_mixer_atlas.png"), 128, 128);
        assertPngSize(ASSETS.resolve("textures/blocks/industrial_mixer_casing.png"), 16, 16);
        for (String material : new String[] {"brass", "controller", "copper", "glass", "iron_plate", "wood"})
            assertPngSize(ASSETS.resolve("textures/blocks/water_tower_" + material + ".png"), 16, 16);
        for (String texture : new String[] {"sheetmetal_copper", "storage_copper", "storage_steel", "storage_constantan"})
            assertPngSize(ASSETS.resolve("textures/blocks/" + texture + ".png"), 16, 16);
        assertPngSize(ASSETS.resolve("textures").resolve("gui").resolve("crop_database_chest.png"), 256, 256);
        assertPngSize(ASSETS.resolve("textures").resolve("gui").resolve("crop_database_drawer.png"), 128, 128);
        assertPngSize(ASSETS.resolve("textures").resolve("gui").resolve("icons.png"), 64, 64);
        assertPngSize(ASSETS.resolve("textures").resolve("gui").resolve("ic2_widgets.png"), 256, 256);
        assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve("grin_grinder_front_active.png"), 16, 64);
        assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve("grin_extractor_front_active.png"), 16, 64);
        for (String texture : new String[] {"reservoir_casing", "reservoir_tank_glass", "reservoir_ladder", "reservoir_railing", "reservoir_controller"})
            assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve(texture + ".png"), 16, 16);
        for (String texture : new String[] {"pollinator_hive_front", "pollinator_hive_front_charged", "pollinator_hive_side", "pollinator_hive_top"})
            assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve(texture + ".png"), 16, 16);
        assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve("greenhouse_glass.png"), 16, 16);
        assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve("seed_analyzer_front_active.png"), 16, 64);
        assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve("hydroponic_chamber_front_active.png"), 16, 64);
        assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve("gene_transposer_front.png"), 16, 16);
        assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve("gene_transposer_front_active.png"), 16, 64);
        assertTrue("Missing mcmeta for grin_grinder_front_active", Files.isRegularFile(ASSETS.resolve("textures").resolve("blocks").resolve("grin_grinder_front_active.png.mcmeta")));
        assertTrue("Missing mcmeta for grin_extractor_front_active", Files.isRegularFile(ASSETS.resolve("textures").resolve("blocks").resolve("grin_extractor_front_active.png.mcmeta")));
        assertTrue("Missing mcmeta for seed_analyzer_front_active", Files.isRegularFile(ASSETS.resolve("textures").resolve("blocks").resolve("seed_analyzer_front_active.png.mcmeta")));
        assertTrue("Missing mcmeta for hydroponic_chamber_front_active", Files.isRegularFile(ASSETS.resolve("textures").resolve("blocks").resolve("hydroponic_chamber_front_active.png.mcmeta")));
        assertTrue("Missing mcmeta for gene_transposer_front_active", Files.isRegularFile(ASSETS.resolve("textures").resolve("blocks").resolve("gene_transposer_front_active.png.mcmeta")));
        for (String fluidTex : new String[] {
                "raw_weed_solution_still", "raw_weed_solution_flow",
                "agitated_weed_solution_still", "agitated_weed_solution_flow",
                "stabilized_weed_solution_still", "stabilized_weed_solution_flow"
        }) {
            Path png = ASSETS.resolve("textures").resolve("blocks").resolve(fluidTex + ".png");
            assertPngSize(png, 16, 64);
            verifyAnimatedMcmeta(png);
        }
        for (String machine : new String[]{"synthesizer", "primary_reactor", "maturation_reactor", "crusher"}) {
            assertPngSize(ASSETS.resolve("textures/blocks/weed_ex_" + machine + "_panel.png"), 16, 16);
        }
        verifyJsonRefs(ASSETS.resolve("blockstates/weed_ex_factory_top.json"), true);
        String[] customCrops = {
                "grinbloom", "bioreed", "nitrobulb", "lazuli_bloom", "irid_moss",
                "radbloom", "glowbloom", "quartzreed", "lithivine", "sulfurbud",
                "resincane", "cryolotus", "cupric_moss", "stannum_herb", "voltreed", "weed_crop", "osmium", "starmetal", "ardite", "cobalt"
        };
        for (String crop : customCrops) {
            for (int stage = 1; stage <= 4; stage++) {
                assertPngSize(ASSETS.resolve("textures").resolve("blocks").resolve("crops").resolve(crop + "_" + stage + ".png"), 16, 16);
            }
        }
    }

    @Test
    public void greenhouseGlassTextureHasTransparentCutoutOpening() throws IOException {
        for (String glassName : new String[] {
                "greenhouse_glass", "timber_greenhouse_glass",
                "luminous_greenhouse_glass", "reinforced_greenhouse_glass"}) {
            Path texture = ASSETS.resolve("textures").resolve("blocks").resolve(glassName + ".png");
            assertPngSize(texture, 16, 16);
            BufferedImage image = ImageIO.read(texture.toFile());
            for (int y = 4; y <= 11; y++) {
                for (int x = 4; x <= 11; x++) {
                    assertEquals("Central window area (" + x + "," + y + ") must stay clean/transparent in " + glassName,
                            0, (image.getRGB(x, y) >>> 24) & 0xFF);
                }
            }
            assertEquals("The outer frame must remain opaque in " + glassName, 255,
                    (image.getRGB(1, 1) >>> 24) & 0xFF);
        }
        for (String paneName : new String[] {
                "greenhouse_glass_pane", "timber_greenhouse_glass_pane",
                "luminous_greenhouse_glass_pane", "reinforced_greenhouse_glass_pane"}) {
            Path paneTex = ASSETS.resolve("textures").resolve("blocks").resolve(paneName + ".png");
            assertPngSize(paneTex, 16, 16);
            BufferedImage paneImg = ImageIO.read(paneTex.toFile());
            for (int y = 2; y <= 13; y++) {
                for (int x = 2; x <= 13; x++) {
                    assertEquals("Pane window area (" + x + "," + y + ") must stay clean/transparent in " + paneName,
                            0, (paneImg.getRGB(x, y) >>> 24) & 0xFF);
                }
            }
            assertEquals("Pane outer rail must remain opaque in " + paneName, 255,
                    (paneImg.getRGB(0, 0) >>> 24) & 0xFF);

            Path topTex = ASSETS.resolve("textures").resolve("blocks").resolve(paneName + "_top.png");
            assertPngSize(topTex, 16, 16);
            BufferedImage topImg = ImageIO.read(topTex.toFile());
            assertEquals("Pane edge strip center must be opaque in " + paneName + "_top", 255,
                    (topImg.getRGB(7, 8) >>> 24) & 0xFF);
            assertEquals("Pane edge outer margin must stay transparent in " + paneName + "_top", 0,
                    (topImg.getRGB(0, 8) >>> 24) & 0xFF);
        }
        Path catwalkTop = ASSETS.resolve("textures").resolve("blocks").resolve("greenhouse_catwalk_top.png");
        assertPngSize(catwalkTop, 16, 16);
        BufferedImage catwalkImg = ImageIO.read(catwalkTop.toFile());
        assertEquals("Catwalk grate slot must stay transparent for CUTOUT", 0,
                (catwalkImg.getRGB(4, 4) >>> 24) & 0xFF);
        assertEquals("Catwalk steel rim must remain opaque", 255,
                (catwalkImg.getRGB(1, 1) >>> 24) & 0xFF);

        for (String frameName : new String[] {
                "greenhouse_frame", "timber_greenhouse_frame", "reinforced_greenhouse_frame"}) {
            Path frameTex = ASSETS.resolve("textures").resolve("blocks").resolve(frameName + ".png");
            assertPngSize(frameTex, 16, 16);
            BufferedImage frameImg = ImageIO.read(frameTex.toFile());
            assertEquals("Frame truss cutout opening must stay transparent in " + frameName, 0,
                    (frameImg.getRGB(6, 2) >>> 24) & 0xFF);
            assertEquals("Frame outer rim and central hub must remain opaque in " + frameName, 255,
                    (frameImg.getRGB(0, 0) >>> 24) & 0xFF);
            assertEquals("Frame central X-hub must remain opaque in " + frameName, 255,
                    (frameImg.getRGB(7, 7) >>> 24) & 0xFF);
        }
        assertFalse("Retired greenhouse_vent texture must not exist",
                Files.exists(ASSETS.resolve("textures/blocks/greenhouse_vent_side.png")));
        assertFalse("Retired greenhouse_vent blockstate must not exist",
                Files.exists(ASSETS.resolve("blockstates/greenhouse_vent.json")));
    }

    @Test
    public void customDecorBlockModelsStayWithinUnitCubeBounds() throws IOException {
        JsonParser parser = new JsonParser();
        for (String modelName : new String[] {
                "greenhouse_wall_post", "greenhouse_wall_side", "greenhouse_wall_inventory",
                "industrial_steel_fence_post", "industrial_steel_fence_side", "industrial_steel_fence_inventory",
                "treated_garden_fence_post", "treated_garden_fence_side", "treated_garden_fence_inventory",
                "treated_garden_gate_closed", "treated_garden_gate_open",
                "treated_garden_gate_wall_closed", "treated_garden_gate_wall_open",
                "greenhouse_catwalk",
                "greenhouse_glass_stairs", "greenhouse_glass_stairs_inner", "greenhouse_glass_stairs_outer",
                "timber_greenhouse_glass_stairs", "timber_greenhouse_glass_stairs_inner", "timber_greenhouse_glass_stairs_outer",
                "luminous_greenhouse_glass_stairs", "luminous_greenhouse_glass_stairs_inner", "luminous_greenhouse_glass_stairs_outer",
                "reinforced_greenhouse_glass_stairs", "reinforced_greenhouse_glass_stairs_inner", "reinforced_greenhouse_glass_stairs_outer",
                "steel_framed_greenhouse_glass_stairs", "steel_framed_greenhouse_glass_stairs_inner",
                "steel_framed_greenhouse_glass_stairs_outer"}) {
            Path modelPath = ASSETS.resolve("models/block/" + modelName + ".json");
            assertTrue("Missing custom decor model: " + modelPath, Files.isRegularFile(modelPath));
            JsonObject root = parser.parse(new String(Files.readAllBytes(modelPath), StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement el : root.getAsJsonArray("elements")) {
                JsonObject obj = el.getAsJsonObject();
                for (int axis = 0; axis < 3; axis++) {
                    double from = obj.getAsJsonArray("from").get(axis).getAsDouble();
                    double to = obj.getAsJsonArray("to").get(axis).getAsDouble();
                    assertTrue("Element 'from' out of [0..16] in " + modelPath, from >= 0.0 && from <= 16.0);
                    assertTrue("Element 'to' out of [0..16] in " + modelPath, to >= 0.0 && to <= 16.0);
                }
            }
        }
    }

    @Test
    public void catalogTexturesAreSixteenPixelRgba() throws IOException {
        for (String item : new String[] {"organic_compost", "mutagenic_powder", "catalytic_fertilizer",
                "bio_fiber", "nitro_essence", "agricultural_probe", "weed_seed", "upgrade_linker", "agricultural_manual"}) {
            assertPngSize(ASSETS.resolve("textures/items/" + item + ".png"), 16, 16);
        }
        for (String part : new String[] {"wood", "rim", "raw", "fermenting", "ready"}) {
            assertPngSize(ASSETS.resolve("textures/blocks/manual_composter_" + part + ".png"), 16, 16);
        }
    }

    @Test
    public void manualComposterModelsStayWithinHalfHeightAndWoodenStyle() throws IOException {
        assertFalse("Legacy steel frame texture should not remain",
                Files.exists(ASSETS.resolve("textures/blocks/manual_composter_steel.png")));
        assertPngSize(ASSETS.resolve("textures/blocks/manual_composter_wood.png"), 16, 16);
        assertPngSize(ASSETS.resolve("textures/blocks/manual_composter_rim.png"), 16, 16);
        JsonParser parser = new JsonParser();
        for (int fill = 0; fill <= 5; fill++) {
            Path modelPath = ASSETS.resolve("models/block/manual_composter_" + fill + ".json");
            JsonObject root = parser.parse(new String(Files.readAllBytes(modelPath), StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement el : root.getAsJsonArray("elements")) {
                JsonObject obj = el.getAsJsonObject();
                double minY = obj.getAsJsonArray("from").get(1).getAsDouble();
                double maxY = obj.getAsJsonArray("to").get(1).getAsDouble();
                assertTrue("minY out of bounds in " + modelPath, minY >= 0.0 && minY <= 8.0);
                assertTrue("maxY exceeds half-block height (8px) in " + modelPath + ": " + maxY, maxY >= 0.0 && maxY <= 8.0);
            }
        }
    }

    @Test
    public void enUsAndPtBrHaveAllIntegratedKeys() throws IOException {
        Set<String> enKeys = loadLangKeys(ASSETS.resolve("lang").resolve("en_us.lang"));
        Set<String> ptKeys = loadLangKeys(ASSETS.resolve("lang").resolve("pt_br.lang"));
        String[] required = {
                "tile.cropmanager.crop_database_chest.name",
                "item.cropmanager.portable_crop_database.name",
                "item.cropmanager.upgrade_linker.name",
                "cropmanager.linker.bound",
                "cropmanager.linker.applied",
                "cropmanager.linker.unavailable",
                "cropdatabasechest.info.discovered_by",
                "cropdatabasechest.info.scan",
                "cropdatabasechest.info.attributes",
                "cropdatabasechest.mode.chest",
                "cropdatabasechest.mode.portable",
                "cropdatabasechest.mode.linked",
                "cropmanager.extract_short",
                "tile.cropmanager.manual_composter.name",
                "tile.cropmanager.seed_analyzer.name",
                "item.cropmanager.organic_compost.name",
                "item.cropmanager.catalytic_fertilizer.name",
                "item.cropmanager.mutagenic_powder.name",
                "cropmanager.mutagenic_powder_help",
                "item.cropmanager.nitro_essence.name",
                "item.cropmanager.bio_fiber.name",
                "cropmanager.crop.grinbloom",
                "cropmanager.crop.bioreed",
                "cropmanager.crop.nitrobulb",
                "cropmanager.crop.lazuli_bloom",
                "cropmanager.crop.irid_moss",
                "cropmanager.crop.radbloom",
                "cropmanager.crop.glowbloom",
                "cropmanager.crop.quartzreed",
                "cropmanager.crop.lithivine",
                "cropmanager.crop.sulfurbud",
                "cropmanager.crop.resincane",
                "cropmanager.crop.cryolotus",
                "cropmanager.crop.cupric_moss",
                "cropmanager.crop.stannum_herb",
                "cropmanager.crop.voltreed",
                "cropmanager.crop.weed_crop",
                "item.cropmanager.weed_seed.name",
                "cropmanager.weed_seed_help",
                "tile.cropmanager.radioactive_soil.name",
                "tile.cropmanager.sprinkler_mk1.name",
                "tile.cropmanager.sprinkler_mk2.name",
                "tile.cropmanager.sprinkler_mk3.name",
                "cropmanager.jei_crops_title",
                "itemGroup.cropmanager"
                , "tile.cropmanager.agricultural_reservoir.name", "tile.cropmanager.reservoir_casing.name",
                "cropmanager.reservoir_title", "cropmanager.reservoir_formed", "cropmanager.reservoir_unformed", "cropmanager.reservoir_auto_on",
                "cropmanager.reservoir_auto_off", "cropmanager.reservoir_auto_water_help", "cropmanager.reservoir_auto_weed_help",
                "cropmanager.reservoir_empty", "cropmanager.reservoir_filter", "cropmanager.reservoir_container", "cropmanager.reservoir_tank_a", "cropmanager.reservoir_tank_b"
                , "tile.cropmanager.pollinator_hive.name", "tile.cropmanager.greenhouse_glass.name",
                "tile.cropmanager.fluid_tank.name", "tile.cropmanager.fluid_tank_casing.name",
                "cropmanager.fluid_tank_title", "cropmanager.fluid_tank_help",
                "cropmanager.fluid_tank_item_stored", "cropmanager.fluid_tank_item_upgrades",
                "cropmanager.fluid_tank_capacity_tip", "cropmanager.fluid_tank_comparator_tip",
                "cropmanager.fluid_tank_comparator_desc", "cropmanager.fluid_tank_auto_desc",
                "cropmanager.fluid_tank_rs_desc", "cropmanager.fluid_tank_port_hint",
                "tile.cropmanager.fuel_tank.name", "tile.cropmanager.fuel_tank_casing.name",
                "cropmanager.fuel_tank_title", "cropmanager.fuel_tank_help", "cropmanager.fuel_tank_unformed",
                "cropmanager.fuel_tank_port_closed", "cropmanager.fuel_tank_port_pull",
                "cropmanager.fuel_tank_port_push", "cropmanager.fuel_tank_port_both",
                "cropmanager.fuel_tank_port_hint", "cropmanager.fuel_tank_auto_pull_on",
                "cropmanager.fuel_tank_auto_pull_off", "cropmanager.fuel_tank_auto_pull_desc",
                "cropmanager.fuel_tank_auto_push_on", "cropmanager.fuel_tank_auto_push_off",
                "cropmanager.fuel_tank_auto_push_desc",
                "tile.cropmanager.agricultural_silo.name", "tile.cropmanager.silo_casing.name",
                "cropmanager.silo_unformed", "cropmanager.silo_item_stored",
                "cropmanager.silo_stacks_tip", "cropmanager.silo_locked",
                "cropmanager.silo_unlocked", "cropmanager.silo_lock_hint",
                "tile.cropmanager.biogas_generator.name", "tile.cropmanager.biogas_heat_burner.name",
                "tile.cropmanager.biogas_sprayer.name",
                "item.cropmanager.crossing_tool.name",
                "tile.cropmanager.hydroponic_chamber.name", "cropmanager.hydroponic_name",
                "cropmanager.hydroponic_no_seed", "cropmanager.hydroponic_no_glass",
                "cropmanager.hydroponic_no_soil", "cropmanager.hydroponic_slot_soil", "cropmanager.hydroponic_no_water",
                "cropmanager.hydroponic_no_catalyst", "cropmanager.hydroponic_working",
                "cropmanager.weed_plantable_help",
                "tile.cropmanager.weed_ex_crusher.name", "tile.cropmanager.weed_ex_primary_reactor.name",
                "tile.cropmanager.weed_ex_maturation_reactor.name", "tile.cropmanager.weed_ex_synthesizer.name",
                "tile.cropmanager.weed_ex_pressurizer.name", "tile.cropmanager.weed_ex_factory_top.name",
                "tile.cropmanager.hydroponic_chamber_part.name", "tile.cropmanager.pressurized_fluid_pipe.name",
                "tile.cropmanager.industrial_factory_base.name", "tile.cropmanager.industrial_mixer_casing.name",
                "tile.cropmanager.overhead_irrigation_pipe.name", "tile.cropmanager.hanging_sprinkler.name",
                "fluid.raw_weed_solution", "fluid.agitated_weed_solution", "fluid.stabilized_weed_solution"
        };
        for (String key : required) {
            assertTrue("Missing en_us key: " + key, enKeys.contains(key));
            assertTrue("Missing pt_br key: " + key, ptKeys.contains(key));
        }
    }

    @Test
    public void enUsAndPtBrHaveExactKeyParity() throws IOException {
        Set<String> enKeys = loadLangKeys(ASSETS.resolve("lang").resolve("en_us.lang"));
        Set<String> ptKeys = loadLangKeys(ASSETS.resolve("lang").resolve("pt_br.lang"));
        assertEquals("Translation keys count mismatch", enKeys.size(), ptKeys.size());
        assertEquals("Translation keys mismatch", enKeys, ptKeys);
    }

    @Test
    public void manualTextureAndNavigationKeysArePresent() throws IOException {
        assertPngSize(ASSETS.resolve("textures/gui/guide_book.png"), 512, 512);
        Set<String> keys = loadLangKeys(ASSETS.resolve("lang/en_us.lang"));
        assertTrue(keys.contains("item.cropmanager.agricultural_manual.name"));
        for (String category : new String[]{"crops", "machines", "chemistry", "irrigation", "upgrades", "storage"}) {
            assertTrue("Missing manual category: " + category, keys.contains("cropmanager.guide.cat." + category));
        }
        for (String control : new String[]{"home", "back", "forward", "search", "contents", "subtitle", "index_help",
                "no_results", "no_recipe", "scroll", "recipe_index", "shapeless", "portable_link"}) {
            assertTrue("Missing manual control: " + control, keys.contains("cropmanager.guide.ui." + control));
        }
    }

    private static void verifyJsonRefs(Path jsonFile, boolean isBlockstate) throws IOException {
        String text = new String(Files.readAllBytes(jsonFile), StandardCharsets.UTF_8);
        if (isBlockstate) {
            verifyBlockstateVariantKeyOrder(jsonFile, text);
        }
        Matcher m = MODEL_REF.matcher(text);
        while (m.find()) {
            String target = m.group(1);
            String rel = (isBlockstate && !target.contains("/")) ? "block/" + target : target;
            Path modelFile = ASSETS.resolve("models").resolve(rel + ".json");
            assertTrue("Referenced model missing in " + jsonFile + ": " + modelFile, Files.isRegularFile(modelFile));
            verifyJsonRefs(modelFile, false);
        }
        Matcher t = TEXTURE_REF.matcher(text);
        while (t.find()) {
            String ref = t.group(1);
            Path tex = ASSETS.resolve("textures").resolve(ref + ".png");
            verifyReferencedTexture(jsonFile, ref, tex);
        }
    }

    private static void verifyBlockstateVariantKeyOrder(Path jsonFile, String text) {
        JsonObject root = new JsonParser().parse(text).getAsJsonObject();
        if (!root.has("variants") || root.has("forge_marker")) return;
        JsonObject variants = root.getAsJsonObject("variants");
        for (java.util.Map.Entry<String, JsonElement> entry : variants.entrySet()) {
            String key = entry.getKey();
            if ("normal".equals(key) || "inventory".equals(key) || !key.contains(",")) continue;
            String[] parts = key.split(",");
            String prevProp = null;
            for (String part : parts) {
                int eq = part.indexOf('=');
                assertTrue("Invalid variant property '" + part + "' in " + jsonFile, eq > 0);
                String prop = part.substring(0, eq);
                if (prevProp != null) {
                    assertTrue("Blockstate variant properties must be alphabetically sorted for 1.12.2 StateMapperBase ("
                            + key + ") in " + jsonFile, prevProp.compareTo(prop) < 0);
                }
                prevProp = prop;
            }
        }
    }

    private static void verifyReferencedTexture(Path jsonFile, String textureRef, Path tex) throws IOException {
        assertTrue("Referenced texture missing in " + jsonFile + ": " + tex, Files.isRegularFile(tex));
        int[] dims = assertPng8BitRgba(tex);
        int w = dims[0];
        int h = dims[1];
        boolean isStatic16 = w == 16 && h == 16;
        boolean isAnimatedStrip = w == 16 && h > 16 && h % 16 == 0;
        assertTrue("Non-canonical block/item texture dimensions (" + w + "x" + h + ") in " + tex
                + " (referenced by " + jsonFile + ")", isStatic16 || isAnimatedStrip);
        if (isAnimatedStrip) {
            verifyAnimatedMcmeta(tex);
        }
    }

    private static void assertPngSize(Path path, int expectedW, int expectedH) throws IOException {
        assertTrue("Missing PNG texture: " + path, Files.isRegularFile(path));
        int[] dims = assertPng8BitRgba(path);
        assertEquals("Width mismatch: " + path, expectedW, dims[0]);
        assertEquals("Height mismatch: " + path, expectedH, dims[1]);
        if (expectedW == 16 && expectedH > 16 && expectedH % 16 == 0) {
            verifyAnimatedMcmeta(path);
        }
    }

    private static int[] assertPng8BitRgba(Path path) throws IOException {
        byte[] header = new byte[26];
        try (InputStream in = Files.newInputStream(path)) {
            int offset = 0;
            while (offset < header.length) {
                int read = in.read(header, offset, header.length - offset);
                if (read < 0) break;
                offset += read;
            }
            assertEquals("Truncated PNG header: " + path, header.length, offset);
        }
        for (int i = 0; i < PNG_SIGNATURE.length; i++) {
            assertEquals("Invalid PNG signature byte " + i + ": " + path, PNG_SIGNATURE[i], header[i]);
        }
        assertEquals("Invalid IHDR chunk length: " + path, 13, readIntBE(header, 8));
        assertEquals("Missing IHDR chunk: " + path, "IHDR", new String(header, 12, 4, StandardCharsets.US_ASCII));

        int width = readIntBE(header, 16);
        int height = readIntBE(header, 20);
        int bitDepth = header[24] & 0xFF;
        int colorType = header[25] & 0xFF;

        assertEquals("PNG bit depth must be 8-bit: " + path, 8, bitDepth);
        assertEquals("PNG color type must be 6 (RGBA): " + path, 6, colorType);

        BufferedImage img = ImageIO.read(path.toFile());
        assertNotNull("Unreadable PNG: " + path, img);
        assertEquals("IHDR/ImageIO width mismatch: " + path, width, img.getWidth());
        assertEquals("IHDR/ImageIO height mismatch: " + path, height, img.getHeight());
        return new int[]{width, height};
    }

    private static void verifyAnimatedMcmeta(Path pngPath) throws IOException {
        Path mcmeta = pngPath.resolveSibling(pngPath.getFileName().toString() + ".mcmeta");
        assertTrue("Missing .mcmeta for animated texture: " + mcmeta, Files.isRegularFile(mcmeta));
        String content = new String(Files.readAllBytes(mcmeta), StandardCharsets.UTF_8);
        JsonElement rootEl = new JsonParser().parse(content);
        assertTrue("Invalid JSON object in " + mcmeta, rootEl != null && rootEl.isJsonObject());
        JsonObject root = rootEl.getAsJsonObject();
        assertTrue("Missing 'animation' object in " + mcmeta,
                root.has("animation") && root.get("animation").isJsonObject());
        JsonObject anim = root.getAsJsonObject("animation");
        assertTrue("Missing boolean 'interpolate' in " + mcmeta,
                anim.has("interpolate") && anim.get("interpolate").isJsonPrimitive()
                        && anim.get("interpolate").getAsJsonPrimitive().isBoolean());
        assertFalse("Animated texture must set \"interpolate\": false in " + mcmeta,
                anim.get("interpolate").getAsBoolean());
        assertTrue("Missing numeric 'frametime' in " + mcmeta,
                anim.has("frametime") && anim.get("frametime").isJsonPrimitive()
                        && anim.get("frametime").getAsJsonPrimitive().isNumber());
        assertTrue("Animated texture must set \"frametime\" > 0 in " + mcmeta,
                anim.get("frametime").getAsInt() > 0);
    }

    private static int readIntBE(byte[] buf, int offset) {
        return ((buf[offset] & 0xFF) << 24)
                | ((buf[offset + 1] & 0xFF) << 16)
                | ((buf[offset + 2] & 0xFF) << 8)
                | (buf[offset + 3] & 0xFF);
    }

    private static Set<String> loadLangKeys(Path lang) throws IOException {
        Set<String> keys = new HashSet<>();
        int lineNo = 0;
        for (String line : Files.readAllLines(lang, StandardCharsets.UTF_8)) {
            lineNo++;
            assertFalse("Replacement character (\\ufffd) in " + lang + " at line " + lineNo,
                    line.indexOf('\ufffd') >= 0);
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            int eq = trimmed.indexOf('=');
            assertTrue("Malformed lang line (missing '=') in " + lang + " at line " + lineNo + ": " + trimmed, eq > 0);
            String key = trimmed.substring(0, eq);
            String value = trimmed.substring(eq + 1).trim();
            assertFalse("Empty translation value for key '" + key + "' in " + lang + " at line " + lineNo,
                    value.isEmpty());
            assertTrue("Duplicate translation key '" + key + "' in " + lang + " at line " + lineNo,
                    keys.add(key));
        }
        return keys;
    }

    @Test
    public void multiblockObjAndMtlMaterialsResolveToValidPngs() throws IOException {
        for (String name : new String[] {
                "agricultural_reservoir", "agricultural_silo", "biogas_generator", "biogas_generator_fan",
                "biogas_generator_turbo_wheel", "biogas_generator_coupling_shaft", "biogas_generator_alternator_rotor",
                "fluid_tank", "fuel_tank"}) {
            Path mtlPath = ASSETS.resolve("models/block/" + name + ".mtl");
            Path objPath = ASSETS.resolve("models/block/" + name + ".obj");
            assertTrue("Missing MTL: " + mtlPath, Files.isRegularFile(mtlPath));
            assertTrue("Missing OBJ: " + objPath, Files.isRegularFile(objPath));

            Set<String> materials = new HashSet<>();
            String currentMat = null;
            for (String line : Files.readAllLines(mtlPath, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                String[] fields = trimmed.split("\\s+");
                if ("newmtl".equals(fields[0]) && fields.length > 1) {
                    currentMat = fields[1];
                } else if ("map_Kd".equals(fields[0]) && fields.length > 1) {
                    assertNotNull("map_Kd without newmtl in " + mtlPath, currentMat);
                    assertTrue("Expected cropmanager: map_Kd in " + mtlPath + ": " + fields[1],
                            fields[1].startsWith("cropmanager:"));
                    String rel = fields[1].substring("cropmanager:".length());
                    Path tex = ASSETS.resolve("textures/" + rel + ".png");
                    assertTrue("MTL texture missing for " + name + " (" + currentMat + "): " + tex,
                            Files.isRegularFile(tex));
                    assertPng8BitRgba(tex);
                    materials.add(currentMat);
                }
            }
            assertFalse("No materials declared in " + mtlPath, materials.isEmpty());

            for (String line : Files.readAllLines(objPath, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                String[] fields = trimmed.split("\\s+");
                if ("usemtl".equals(fields[0])) {
                    assertTrue("Unknown OBJ material '" + (fields.length > 1 ? fields[1] : "") + "' in " + objPath,
                            fields.length > 1 && materials.contains(fields[1]));
                } else if ("f".equals(fields[0])) {
                    assertEquals("Expected quad face in " + objPath + ": " + trimmed, 5, fields.length);
                }
            }
        }
    }
}
