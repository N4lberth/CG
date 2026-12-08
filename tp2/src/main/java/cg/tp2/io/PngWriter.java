package cg.tp2.io;

import cg.tp2.raster.RasterImage;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Grava a matriz de pixels em PNG. A biblioteca (ImageIO) é usada apenas
 * para codificar o arquivo; a imagem em si foi gerada pelos nossos algoritmos.
 */
public final class PngWriter {

    private PngWriter() {
    }

    public static void write(RasterImage image, File file) throws IOException {
        BufferedImage buffered = toBufferedImage(image);
        if (!ImageIO.write(buffered, "png", file)) {
            throw new IOException("Formato PNG não suportado");
        }
    }

    public static BufferedImage toBufferedImage(RasterImage image) {
        BufferedImage buffered = new BufferedImage(image.width(), image.height(), BufferedImage.TYPE_INT_ARGB);
        buffered.setRGB(0, 0, image.width(), image.height(), image.data(), 0, image.width());
        return buffered;
    }

    /** Ampliação por vizinho mais próximo: cada pixel vira um bloco zoom × zoom (para ver o serrilhado). */
    public static RasterImage enlarge(RasterImage image, int zoom) {
        if (zoom == 1) {
            return image;
        }
        RasterImage big = new RasterImage(image.width() * zoom, image.height() * zoom, RasterImage.WHITE);
        for (int y = 0; y < big.height(); y++) {
            for (int x = 0; x < big.width(); x++) {
                big.data()[y * big.width() + x] = image.get(x / zoom, y / zoom);
            }
        }
        return big;
    }

    /** Recorte retangular da imagem. */
    public static RasterImage crop(RasterImage image, int x0, int y0, int width, int height) {
        RasterImage part = new RasterImage(width, height, RasterImage.WHITE);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (image.contains(x0 + x, y0 + y)) {
                    part.set(x, y, image.get(x0 + x, y0 + y));
                }
            }
        }
        return part;
    }
}
