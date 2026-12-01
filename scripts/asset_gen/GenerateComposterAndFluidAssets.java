import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Deterministic Java asset generator for the half-height Manual Composter. */
public final class GenerateComposterAndFluidAssets {
    private static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "cropmanager");
    private static final Path TEX_BLOCKS = ASSETS.resolve("textures").resolve("blocks");
    private static final Path BLOCKSTATES = ASSETS.resolve("blockstates");
    private static final Path MODELS_BLOCK = ASSETS.resolve("models").resolve("block");
    private static final Path MODELS_ITEM = ASSETS.resolve("models").resolve("item");

    private static final Map<Character, Integer> PAL = new HashMap<>();
    static {
        PAL.put('.', 0x00000000);
        PAL.put('k', 0xFF1E1915);
        PAL.put('w', 0xFF2E261F);
        PAL.put('W', 0xFF42372E);
        PAL.put('m', 0xFF57493D);
        PAL.put('M', 0xFF6C5B4D);
        PAL.put('t', 0xFF827060);
    }

    private static final Map<Character, Integer> RAW_PAL = new HashMap<>();
    static {
        RAW_PAL.put('d', 0xFF263322);
        RAW_PAL.put('g', 0xFF32432C);
        RAW_PAL.put('G', 0xFF3F5437);
        RAW_PAL.put('l', 0xFF4D6643);
        RAW_PAL.put('L', 0xFF5B754F);
        RAW_PAL.put('s', 0xFF4A4335);
    }

    private static final Map<Character, Integer> FERM_PAL = new HashMap<>();
    static {
        FERM_PAL.put('d', 0xFF282419);
        FERM_PAL.put('o', 0xFF383223);
        FERM_PAL.put('O', 0xFF48412E);
        FERM_PAL.put('b', 0xFF595039);
        FERM_PAL.put('B', 0xFF695E45);
        FERM_PAL.put('g', 0xFF434D34);
    }

    private static final Map<Character, Integer> READY_PAL = new HashMap<>();
    static {
        READY_PAL.put('d', 0xFF1B1612);
        READY_PAL.put('h', 0xFF27201A);
        READY_PAL.put('H', 0xFF342B22);
        READY_PAL.put('m', 0xFF42362B);
        READY_PAL.put('M', 0xFF504235);
        READY_PAL.put('s', 0xFF5C4D3E);
    }

    public static void main(String[] args) throws Exception {
        String target = args.length > 0 ? args[0] : "all";
        if ("all".equals(target) || "composter".equals(target)) {
            generateManualComposter();
        }
        // Fluid pipe models and textures are authored from art_src/blockbench/fluid_pipe_single.bbmodel.
        if (target.startsWith("fluid_")) System.out.println("Using the checked-in Blockbench fluid pipe assets.");
    }

    private static BufferedImage fromGrid(String[] rows) {
        return fromGrid(rows, PAL);
    }

    private static BufferedImage fromGrid(String[] rows, Map<Character, Integer> palette) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            String r = rows[y];
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, y, palette.get(r.charAt(x)));
            }
        }
        return img;
    }

    private static void savePng(Path path, BufferedImage img) throws IOException {
        Files.createDirectories(path.getParent());
        // Ensure at least one pixel has alpha=254 if all are 255? Wait: ImageIO TYPE_INT_ARGB always writes colorType=6!
        ImageIO.write(img, "PNG", path.toFile());
    }

    private static void saveJson(Path path, String content) throws IOException {
        Files.createDirectories(path.getParent());
        Files.write(path, (content.trim() + "\n").getBytes(StandardCharsets.UTF_8));
    }

    private static void generateManualComposter() throws IOException {
        BufferedImage wood = fromGrid(new String[] {
                "wWWWWWWWWWWWWWWw",
                "WttMtMMttMMtMttW",
                "WMmMMmmMMmMMmmMW",
                "WmmWmmmWWmmmWmmW",
                "WWWWWWWWWWWWWWWW",
                "wttttMMttMMttttw",
                "WMmmMMmMMmMMmmMW",
                "WmmWWmmWWmmWWmmW",
                "WWWWWWWWWWWWWWWW",
                "wttMMtMttMtMMttw",
                "WMmMMmmMMmmMMmMW",
                "WmmmWmmWWmmWmmmW",
                "WWWWWWWWWWWWWWWW",
                "wtMttMMttMMttMtw",
                "WMmmWmmMMmmWmmMW",
                "wwwwwwwwwwwwwwww"
        });
        savePng(TEX_BLOCKS.resolve("manual_composter_wood.png"), wood);

        BufferedImage rim = fromGrid(new String[] {
                "kkkkkkkkkkkkkkkk",
                "kMMMMMMMMMMMMMMw",
                "kMtWWWWWWWWWWtWw",
                "kMWmmmmmmmmmmWWw",
                "kMWmWWWWWWWWmWWw",
                "kMWmWwwwwwwWmWWw",
                "kMWmWwWWWWwWmWWw",
                "kMWmWwWmmWwWmWWw",
                "kMWmWwWmmWwWmWWw",
                "kMWmWwWWWWwWmWWw",
                "kMWmWwwwwwwWmWWw",
                "kMWmWWWWWWWWmWWw",
                "kMWmmmmmmmmmmWWw",
                "kMtWWWWWWWWWWtWw",
                "kwwwwwwwwwwwwwww",
                "kkkkkkkkkkkkkkkk"
        });
        savePng(TEX_BLOCKS.resolve("manual_composter_rim.png"), rim);
        Files.deleteIfExists(TEX_BLOCKS.resolve("manual_composter_steel.png"));

        BufferedImage raw = fromGrid(new String[] {
                "dgGlgGdGsGgLGgdg",
                "gLlGdGGldGLgdGlg",
                "GgdGlLgdgGlgGLGd",
                "lsgGdgLlgdGsgGlg",
                "dgLGgdGsGgLlGdGg",
                "gGlGdGLlgdGgdLlg",
                "GGdgLlGdgLGgGdgd",
                "dgGsdgGlLGdGsGlg",
                "gLlGdGsGgLGgdGgd",
                "GgdGLlgdGdgLlGlg",
                "lsGgdGlLGgGsdgGd",
                "dgLGgGdgLlGdGLlg",
                "gGgdGLlgdGsGgdGg",
                "GlLGdgGlgdGLlGdg",
                "dgGsdGLgdGgdsGlg",
                "gGlGdGlgdGLgdGgd"
        }, RAW_PAL);
        savePng(TEX_BLOCKS.resolve("manual_composter_raw.png"), raw);

        BufferedImage fermenting = fromGrid(new String[] {
                "doObOodOgObBOodo",
                "oBbOdOOboOBodObo",
                "OodObBodoOboOBOd",
                "bgOdoBbodOgoObOo",
                "doBOodOgObBoodOo",
                "oOoOdOBbodoOdoBo",
                "OOdoBbOdoBOoOdod",
                "doOgdoObBOdOgObo",
                "oBbOdOgObBOodOod",
                "OodOBbodoOdoBbOo",
                "bgOodObBOoOgdoOd",
                "doBOoOdoBbOdOBbo",
                "oOodOBbodoOgOdOo",
                "ObBOdoObodOBbOdo",
                "doOgdoBOodOogdOo",
                "oOoOdObodOBodOod"
        }, FERM_PAL);
        savePng(TEX_BLOCKS.resolve("manual_composter_fermenting.png"), fermenting);

        BufferedImage ready = fromGrid(new String[] {
                "dhHmHhdHsHmMMhdh",
                "hMmHdHHmhHMhdHmh",
                "HhdHmMhdhHmhHMHd",
                "msHdhMmhdsHshHmh",
                "dhHMhdHsHmMmHdHh",
                "hHhHdHMmhdHhdMmh",
                "HHdhMmHdhHMhHdhd",
                "dhHsdhHmMHdHsHmh",
                "hMmHdHsHmMMhdHhd",
                "HhdHMmhdHdhMmHmh",
                "msHhdHmMHhHsdhHd",
                "dhHMhHdhMmHdHMmh",
                "hHhdHMmhdHsHhdHh",
                "HmMHdhHmhdHMmHdh",
                "dhHsdHMhdHhhsHmh",
                "hHhHdHmhdHMhdHhd"
        }, READY_PAL);
        savePng(TEX_BLOCKS.resolve("manual_composter_ready.png"), ready);

        double[] topYs = {-1, 3.2, 4.8, 6.2, 7.2, 7.2};
        String[] fillTexs = {
                null,
                "cropmanager:blocks/manual_composter_raw",
                "cropmanager:blocks/manual_composter_raw",
                "cropmanager:blocks/manual_composter_raw",
                "cropmanager:blocks/manual_composter_fermenting",
                "cropmanager:blocks/manual_composter_ready"
        };

        StringBuilder bs = new StringBuilder("{\n  \"variants\": {\n");
        for (int level = 0; level <= 5; level++) {
            StringBuilder m = new StringBuilder();
            m.append("{\n  \"parent\": \"block/block\",\n  \"textures\": {\n");
            m.append("    \"wood\": \"cropmanager:blocks/manual_composter_wood\",\n");
            m.append("    \"rim\": \"cropmanager:blocks/manual_composter_rim\",\n");
            m.append("    \"particle\": \"cropmanager:blocks/manual_composter_wood\"");
            if (fillTexs[level] != null) {
                m.append(",\n    \"fill\": \"").append(fillTexs[level]).append("\"");
            }
            m.append("\n  },\n  \"elements\": [\n");
            // Floor + 4 corner posts + 2 plank tiers + top lip (all y <= 8.0)
            m.append(boxAll(2, 0.5, 2, 14, 1.5, 14, "wood", "0, 0, 16, 16")).append(",\n");
            m.append(boxAll(1, 0, 1, 3, 8, 3, "rim", "0, 0, 4, 16")).append(",\n");
            m.append(boxAll(13, 0, 1, 15, 8, 3, "rim", "12, 0, 16, 16")).append(",\n");
            m.append(boxAll(1, 0, 13, 3, 8, 15, "rim", "0, 0, 4, 16")).append(",\n");
            m.append(boxAll(13, 0, 13, 15, 8, 15, "rim", "12, 0, 16, 16")).append(",\n");
            m.append(plankNs(1.0, 4.0, 1.5, 2.5)).append(",\n");
            m.append(plankNs(1.0, 4.0, 13.5, 14.5)).append(",\n");
            m.append(plankEw(1.0, 4.0, 1.5, 2.5)).append(",\n");
            m.append(plankEw(1.0, 4.0, 13.5, 14.5)).append(",\n");
            m.append(plankNs(4.2, 7.0, 1.5, 2.5)).append(",\n");
            m.append(plankNs(4.2, 7.0, 13.5, 14.5)).append(",\n");
            m.append(plankEw(4.2, 7.0, 1.5, 2.5)).append(",\n");
            m.append(plankEw(4.2, 7.0, 13.5, 14.5)).append(",\n");
            m.append(boxAll(3, 7.0, 1, 13, 8.0, 2.6, "rim", "2, 0, 14, 3")).append(",\n");
            m.append(boxAll(3, 7.0, 13.4, 13, 8.0, 15, "rim", "2, 0, 14, 3")).append(",\n");
            m.append(boxAll(1, 7.0, 3, 2.6, 8.0, 13, "rim", "0, 2, 3, 14")).append(",\n");
            m.append(boxAll(13.4, 7.0, 3, 15, 8.0, 13, "rim", "13, 2, 16, 14"));
            if (topYs[level] > 0) {
                m.append(",\n    {\n      \"from\": [2.5, 1.5, 2.5],\n      \"to\": [13.5, ").append(topYs[level]).append(", 13.5],\n");
                m.append("      \"faces\": {\n");
                m.append("        \"up\": {\"texture\": \"#fill\", \"uv\": [1, 1, 15, 15]},\n");
                m.append("        \"north\": {\"texture\": \"#fill\", \"uv\": [1, 4, 15, 12]},\n");
                m.append("        \"south\": {\"texture\": \"#fill\", \"uv\": [1, 4, 15, 12]},\n");
                m.append("        \"east\": {\"texture\": \"#fill\", \"uv\": [1, 4, 15, 12]},\n");
                m.append("        \"west\": {\"texture\": \"#fill\", \"uv\": [1, 4, 15, 12]}\n      }\n    }");
            }
            m.append("\n  ],\n  \"display\": {\n");
            m.append("    \"gui\": {\"rotation\": [30, 225, 0], \"translation\": [0, 1.5, 0], \"scale\": [0.65, 0.65, 0.65]},\n");
            m.append("    \"ground\": {\"rotation\": [0, 0, 0], \"translation\": [0, 3, 0], \"scale\": [0.25, 0.25, 0.25]},\n");
            m.append("    \"fixed\": {\"rotation\": [0, 0, 0], \"translation\": [0, 1, 0], \"scale\": [0.5, 0.5, 0.5]}\n  }\n}");
            saveJson(MODELS_BLOCK.resolve("manual_composter_" + level + ".json"), m.toString());

            bs.append("    \"fill=").append(level).append("\": {\"model\": \"cropmanager:manual_composter_").append(level).append("\"}");
            bs.append(level < 5 ? ",\n" : "\n");
        }
        bs.append("  }\n}");
        saveJson(BLOCKSTATES.resolve("manual_composter.json"), bs.toString());
        saveJson(MODELS_ITEM.resolve("manual_composter.json"), "{\"parent\": \"cropmanager:block/manual_composter_5\"}");
        System.out.println("Generated Manual Composter half-height assets.");
    }

    private static String boxAll(double x0, double y0, double z0, double x1, double y1, double z1, String tex, String uv) {
        String face = "{\"texture\": \"#" + tex + "\", \"uv\": [" + uv + "]}";
        return "    {\n      \"from\": [" + x0 + ", " + y0 + ", " + z0 + "],\n      \"to\": [" + x1 + ", " + y1 + ", " + z1 + "],\n"
                + "      \"faces\": {\"up\": " + face + ", \"down\": " + face + ", \"north\": " + face
                + ", \"south\": " + face + ", \"east\": " + face + ", \"west\": " + face + "}\n    }";
    }

    private static String plankNs(double y0, double y1, double z0, double z1) {
        return "    {\n      \"from\": [3, " + y0 + ", " + z0 + "],\n      \"to\": [13, " + y1 + ", " + z1 + "],\n"
                + "      \"faces\": {\n"
                + "        \"north\": {\"texture\": \"#wood\", \"uv\": [0, 0, 16, 8]},\n"
                + "        \"south\": {\"texture\": \"#wood\", \"uv\": [0, 0, 16, 8]},\n"
                + "        \"up\": {\"texture\": \"#wood\", \"uv\": [0, 0, 16, 2]},\n"
                + "        \"down\": {\"texture\": \"#wood\", \"uv\": [0, 14, 16, 16]}\n      }\n    }";
    }

    private static String plankEw(double y0, double y1, double x0, double x1) {
        return "    {\n      \"from\": [" + x0 + ", " + y0 + ", 3],\n      \"to\": [" + x1 + ", " + y1 + ", 13],\n"
                + "      \"faces\": {\n"
                + "        \"east\": {\"texture\": \"#wood\", \"uv\": [0, 0, 16, 8]},\n"
                + "        \"west\": {\"texture\": \"#wood\", \"uv\": [0, 0, 16, 8]},\n"
                + "        \"up\": {\"texture\": \"#wood\", \"uv\": [0, 0, 16, 2]},\n"
                + "        \"down\": {\"texture\": \"#wood\", \"uv\": [0, 14, 16, 16]}\n      }\n    }";
    }

}
