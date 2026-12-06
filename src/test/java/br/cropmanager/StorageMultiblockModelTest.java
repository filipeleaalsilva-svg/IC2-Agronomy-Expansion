package br.cropmanager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public final class StorageMultiblockModelTest {
    private static final Path ASSETS = Paths.get("src/main/resources/assets/cropmanager");
    private static final double EPSILON = 0.0001;

    @Test public void reservoirFitsFiveLevelsAndKeepsIndependentFrontGauges() throws IOException {
        List<double[][]> glass = verifyModel("agricultural_reservoir", 5, 2.1875);
        assertEquals(2, glass.size());
        boolean left = false, right = false;
        for (double[][] pane : glass) {
            double min = pane[0][0], max = min;
            for (double[] point : pane) {
                min = Math.min(min, point[0]);
                max = Math.max(max, point[0]);
            }
            left |= max < 0.5;
            right |= min > 0.5;
        }
        assertTrue("Each fluid must have its own pane across the renderer split", left && right);
    }

    @Test public void industrialTankFitsFiveLevelsAndKeepsItsGauge() throws IOException {
        assertEquals(1, verifyModel("fluid_tank", 5, 2.1875).size());
    }

    @Test public void siloFitsSevenLevelsAndKeepsItsGauge() throws IOException {
        assertFalse(verifyModel("agricultural_silo", 7, 2.075).isEmpty());
    }

    private static List<double[][]> verifyModel(String name, int height, double frontLimit) throws IOException {
        Path model = ASSETS.resolve("models/block");
        Set<String> materials = new HashSet<>(), textured = new HashSet<>();
        String material = "";
        for (String line : Files.readAllLines(model.resolve(name + ".mtl"))) {
            String[] fields = line.trim().split("\\s+");
            if ("newmtl".equals(fields[0])) {
                material = fields[1];
                assertTrue("Duplicate material in " + name, materials.add(material));
            } else if ("map_Kd".equals(fields[0])) {
                String[] sprite = fields[1].split(":", 2);
                assertEquals("cropmanager", sprite[0]);
                assertTrue("Missing texture " + fields[1], Files.isRegularFile(ASSETS.resolve("textures/" + sprite[1] + ".png")));
                textured.add(material);
            }
        }

        List<double[]> vertices = new ArrayList<>();
        List<double[][]> glass = new ArrayList<>();
        double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        int coordinates = 0, faces = 0;
        material = "";
        for (String line : Files.readAllLines(model.resolve(name + ".obj"))) {
            String[] fields = line.trim().split("\\s+");
            switch (fields[0]) {
                case "v":
                    double[] point = {Double.parseDouble(fields[1]), Double.parseDouble(fields[2]), Double.parseDouble(fields[3])};
                    assertTrue(name + " width: " + line, point[0] >= -1 - EPSILON && point[0] <= 2 + EPSILON);
                    assertTrue(name + " depth: " + line, point[2] >= -1 - EPSILON && point[2] <= frontLimit + EPSILON);
                    minY = Math.min(minY, point[1]);
                    maxY = Math.max(maxY, point[1]);
                    vertices.add(point);
                    break;
                case "vt":
                    coordinates++;
                    break;
                case "usemtl":
                    material = fields[1];
                    assertTrue("Renderer needs a textured material in " + name, textured.contains(material));
                    break;
                case "f":
                    assertEquals("Renderer needs a quad in " + name, 5, fields.length);
                    double[][] face = new double[4][];
                    for (int i = 0; i < face.length; i++) {
                        String[] index = fields[i + 1].split("/");
                        face[i] = vertices.get(Integer.parseInt(index[0]) - 1);
                        int uv = Integer.parseInt(index[1]);
                        assertTrue("Invalid texture index in " + name, uv >= 1 && uv <= coordinates);
                    }
                    if ("glass".equals(material)) glass.add(face);
                    faces++;
                    break;
                default:
                    break;
            }
        }
        assertTrue(faces > 0);
        assertEquals(0, minY, EPSILON);
        assertEquals(height, maxY, EPSILON);
        return glass;
    }
}
