import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class MakeGuideBookTexture {
    public static void main(String[] args) throws Exception {
        int w = 512, h = 512;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        // 1. Double-page book background at (0, 0, 290, 180)
        // Outer leather binding (dark forest/olive leather inspired by reference manual)
        g.setColor(new Color(0x1C, 0x1A, 0x14));
        g.fillRoundRect(0, 0, 290, 180, 10, 10);
        g.setColor(new Color(0x36, 0x31, 0x22));
        g.fillRoundRect(2, 2, 286, 176, 8, 8);
        g.setColor(new Color(0x28, 0x24, 0x19));
        g.drawRoundRect(3, 3, 283, 173, 7, 7);

        // Subtle dark corner clasps on cover
        g.setColor(new Color(0x52, 0x47, 0x2F));
        g.fillRect(2, 2, 10, 3); g.fillRect(2, 2, 3, 10);
        g.fillRect(278, 2, 10, 3); g.fillRect(285, 2, 3, 10);
        g.fillRect(2, 175, 10, 3); g.fillRect(2, 168, 3, 10);
        g.fillRect(278, 175, 10, 3); g.fillRect(285, 168, 3, 10);

        // Paper stack edges beneath pages
        g.setColor(new Color(0xC8, 0xBD, 0x9F));
        g.fillRoundRect(6, 7, 278, 167, 4, 4);
        g.setColor(new Color(0xDC, 0xD2, 0xB6));
        g.fillRoundRect(7, 6, 276, 166, 4, 4);

        // Left page parchment (8, 7, 134, 164)
        g.setColor(new Color(0xF6, 0xF0, 0xDC));
        g.fillRect(8, 7, 134, 164);

        // Right page parchment (148, 7, 134, 164)
        g.setColor(new Color(0xF4, 0xEE, 0xD9));
        g.fillRect(148, 7, 134, 164);

        // Soft page edge shading near cover
        g.setColor(new Color(0xE8, 0xDF, 0xC6));
        g.fillRect(8, 7, 2, 164);
        g.fillRect(280, 7, 2, 164);
        g.fillRect(8, 7, 274, 2);
        g.fillRect(8, 169, 274, 2);

        // Center spine crease & shadow (140..150)
        g.setColor(new Color(0xE5, 0xDC, 0xC2));
        g.fillRect(140, 7, 2, 164);
        g.fillRect(148, 7, 2, 164);
        g.setColor(new Color(0xD4, 0xC8, 0xAA));
        g.fillRect(142, 7, 2, 164);
        g.fillRect(146, 7, 2, 164);
        g.setColor(new Color(0xBE, 0xB0, 0x8F));
        g.fillRect(144, 7, 2, 164);

        // Stitched binding loops down the center spine (inspired by Engineer's Decor manual)
        for (int sy = 14; sy <= 162; sy += 10) {
            g.setColor(new Color(0x4E, 0x35, 0x1C));
            g.fillRect(143, sy, 4, 2);
            g.fillRect(144, sy + 2, 2, 4);
            g.setColor(new Color(0x7A, 0x57, 0x30));
            g.fillRect(144, sy, 2, 2);
            g.setColor(new Color(0x36, 0x24, 0x12));
            g.fillRect(143, sy + 5, 4, 1);
        }

        // Ornamental corner flourishes on outer corners of pages
        drawCornerFlourish(g, 11, 10, 1, 1);
        drawCornerFlourish(g, 11, 167, 1, -1);
        drawCornerFlourish(g, 278, 10, -1, 1);
        drawCornerFlourish(g, 278, 167, -1, -1);

        // 2. Crafting Grid template at (300, 0, 114, 54)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                drawSlot(g, 300 + col * 18, row * 18);
            }
        }
        drawArrow(g, 360, 19);
        drawBigSlot(g, 388, 14);

        // 3. Title ribbon banner at (0, 200, 142, 28) — brown/gold leather ribbon with pointed tip
        // Fold shadow on far left
        g.setColor(new Color(0x2B, 0x1D, 0x06));
        int[] foldX = {0, 7, 7};
        int[] foldY = {225, 225, 228};
        g.fillPolygon(foldX, foldY, 3);
        // Main ribbon body
        int[] ribX = {0, 130, 141, 130, 0};
        int[] ribY = {200, 200, 212, 225, 225};
        g.setColor(new Color(0x4A, 0x34, 0x09));
        g.fillPolygon(ribX, ribY, 5);
        // Inner border highlight
        g.setColor(new Color(0x69, 0x4C, 0x10));
        g.drawLine(1, 201, 129, 201);
        g.drawLine(1, 223, 129, 223);
        // Outer dark outline
        g.setColor(new Color(0x2A, 0x1C, 0x05));
        g.drawPolygon(ribX, ribY, 5);

        // 4. Ornamental horizontal divider at (0, 236, 118, 7)
        drawDivider(g, 0, 236, 118);

        g.dispose();

        File out = new File("src/main/resources/assets/cropmanager/textures/gui/guide_book.png");
        ImageIO.write(img, "PNG", out);
        System.out.println("Generated guide book texture: " + out.getAbsolutePath());
    }

    private static void drawCornerFlourish(Graphics2D g, int x, int y, int dx, int dy) {
        Color border = new Color(0xC8, 0xBC, 0x9C);
        Color accent = new Color(0xD8, 0xCE, 0xB2);
        g.setColor(border);
        for (int i = 0; i < 8; i++) {
            g.fillRect(x + i * dx, y, 1, 1);
            g.fillRect(x, y + i * dy, 1, 1);
        }
        g.setColor(accent);
        g.fillRect(x + 2 * dx, y + 2 * dy, 1, 1);
        g.fillRect(x + 3 * dx, y + 2 * dy, 1, 1);
        g.fillRect(x + 2 * dx, y + 3 * dy, 1, 1);
    }

    private static void drawDivider(Graphics2D g, int x, int y, int w) {
        int mid = x + w / 2;
        g.setColor(new Color(0xB8, 0xAC, 0x90));
        g.fillRect(x + 2, y + 3, w - 4, 1);
        g.setColor(new Color(0xD2, 0xC8, 0xAE));
        g.fillRect(x + 4, y + 2, w - 8, 1);
        g.fillRect(x + 4, y + 4, w - 8, 1);
        // Center diamond ornament
        g.setColor(new Color(0x9A, 0x8D, 0x72));
        g.fillRect(mid - 2, y + 3, 5, 1);
        g.fillRect(mid - 1, y + 2, 3, 3);
        g.fillRect(mid, y + 1, 1, 5);
        g.setColor(new Color(0xF4, 0xEE, 0xD9));
        g.fillRect(mid, y + 3, 1, 1);
    }

    private static void drawSlot(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x8B, 0x8B, 0x8B));
        g.fillRect(x, y, 18, 18);
        g.setColor(new Color(0x52, 0x52, 0x52));
        g.fillRect(x, y, 17, 1);
        g.fillRect(x, y, 1, 17);
        g.setColor(new Color(0xE8, 0xE8, 0xE8));
        g.fillRect(x + 1, y + 17, 17, 1);
        g.fillRect(x + 17, y + 1, 1, 17);
        g.setColor(new Color(0xC6, 0xC6, 0xC6));
        g.fillRect(x + 1, y + 1, 16, 16);
    }

    private static void drawBigSlot(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x8B, 0x8B, 0x8B));
        g.fillRect(x, y, 26, 26);
        g.setColor(new Color(0x52, 0x52, 0x52));
        g.fillRect(x, y, 25, 2);
        g.fillRect(x, y, 2, 25);
        g.setColor(new Color(0xE8, 0xE8, 0xE8));
        g.fillRect(x + 2, y + 24, 24, 2);
        g.fillRect(x + 24, y + 2, 2, 24);
        g.setColor(new Color(0xC6, 0xC6, 0xC6));
        g.fillRect(x + 2, y + 2, 22, 22);
    }

    private static void drawArrow(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x6E, 0x6E, 0x6E));
        g.fillRect(x, y + 5, 13, 4);
        int[] xp = {x + 13, x + 21, x + 13};
        int[] yp = {y, y + 7, y + 14};
        g.fillPolygon(xp, yp, 3);
    }
}
