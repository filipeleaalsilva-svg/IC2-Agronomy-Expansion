package br.cropmanager;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/**
 * Static compatibility guard for Minecraft 1.12.2 dual-runtime support:
 * Forge (Java 8) and CleanroomMC (Java 21+/25 · LWJGL3).
 */
public final class CleanroomCompatibilityTest {
    private static final Path MAIN_SRC = Paths.get("src", "main", "java");

    private static final Pattern RESTRICTED_JDK_PATTERN = Pattern.compile(
            "(?m)^\\s*import\\s+(?:sun\\.misc\\.Unsafe|com\\.sun\\.|jdk\\.internal\\.)"
                    + "|sun\\.misc\\.Unsafe"
                    + "|getDeclaredField\\(\\s*\"modifiers\"\\s*\\)"
    );

    private static final Pattern CLIENT_OR_LWJGL_IMPORT = Pattern.compile(
            "(?m)^\\s*import\\s+(?:static\\s+)?(?:net\\.minecraft\\.client\\.|org\\.lwjgl\\.)"
    );

    private static final Pattern SIDE_ONLY_CLIENT = Pattern.compile(
            "@SideOnly\\s*\\(\\s*Side\\.CLIENT\\s*\\)"
    );

    private static List<Path> listMainJavaFiles() throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(MAIN_SRC)) {
            stream.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".java"))
                    .forEach(files::add);
        }
        return files;
    }

    private static boolean isPureCommonOrServerClass(Path file) {
        String name = file.getFileName().toString();
        return name.endsWith("Tile.java")
                || name.endsWith("Container.java")
                || name.endsWith("Packet.java")
                || name.endsWith("Message.java")
                || name.endsWith("Structure.java")
                || name.endsWith("Config.java")
                || name.endsWith("Data.java")
                || name.endsWith("Recipe.java")
                || name.endsWith("Crop.java");
    }

    private static boolean isExplicitClientPackageOrProxy(Path file) {
        String normalized = file.toString().replace('\\', '/');
        String name = file.getFileName().toString();
        return normalized.contains("/client/")
                || normalized.contains("/jei/")
                || name.equals("ClientProxy.java")
                || name.endsWith("Gui.java")
                || name.endsWith("Renderer.java")
                || name.endsWith("Model.java")
                || name.endsWith("Widgets.java")
                || name.equals("AreaPreview.java")
                || name.equals("FarmButton.java")
                || name.equals("FarmGuiStyle.java")
                || name.equals("ThemeToggleButton.java");
    }

    @Test
    public void noForbiddenJdkInternalsOrFieldModifiersReflection() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : listMainJavaFiles()) {
            String src = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (RESTRICTED_JDK_PATTERN.matcher(src).find()) {
                violations.add(MAIN_SRC.relativize(file).toString());
            }
        }
        assertTrue("CleanroomMC Java 21+ incompatible API usage found in: " + violations, violations.isEmpty());
    }

    @Test
    public void commonServerClassesNeverImportClientOrLwjgl() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : listMainJavaFiles()) {
            if (!isPureCommonOrServerClass(file)) continue;
            String src = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (CLIENT_OR_LWJGL_IMPORT.matcher(src).find()) {
                violations.add(MAIN_SRC.relativize(file).toString());
            }
        }
        assertTrue("Server/common classes must not import net.minecraft.client.* or org.lwjgl.*: " + violations,
                violations.isEmpty());
    }

    @Test
    public void everyFileImportingClientOrLwjglIsSideOnlyIsolated() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : listMainJavaFiles()) {
            if (isExplicitClientPackageOrProxy(file)) continue;
            String src = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (CLIENT_OR_LWJGL_IMPORT.matcher(src).find() && !SIDE_ONLY_CLIENT.matcher(src).find()) {
                violations.add(MAIN_SRC.relativize(file).toString());
            }
        }
        assertTrue("Files importing client/LWJGL APIs outside client/jei packages must guard with @SideOnly(Side.CLIENT): "
                + violations, violations.isEmpty());
    }
}
