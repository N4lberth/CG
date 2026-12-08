package cg.tp2.algorithms.antialiasing;

import cg.tp2.raster.RasterImage;

/**
 * Antialiasing por SUPERAMOSTRAGEM (supersampling, SSAA).
 *
 * <p>A cena é rasterizada normalmente (amostragem pontual, sem antialiasing),
 * mas numa imagem k vezes maior em cada eixo: cada pixel final passa a ter
 * uma grade regular de k × k amostras. Em seguida a imagem grande é reduzida
 * para o tamanho final: a cor de cada pixel é a média (simples ou ponderada,
 * conforme o {@link DownsampleFilter}) das amostras.
 *
 * <p>Se uma borda cobre, por exemplo, 6 de 16 amostras de um pixel (k = 4),
 * o pixel recebe 6/16 da cor da primitiva: a borda deixa de ser binária e
 * ganha tons intermediários. Quanto maior k, mais níveis de intensidade
 * (k² + 1) e melhor a aproximação da área coberta, mas o custo cresce com k².
 *
 * <p>A redução é feita em duas passadas (o filtro é separável): primeiro na
 * horizontal (kW × kH → W × kH), depois na vertical (W × kH → W × H).
 */
public final class Supersampling {

    private Supersampling() {
    }

    /**
     * Reduz uma imagem superamostrada pelo fator k.
     *
     * @param high   imagem com dimensões (k·W) × (k·H)
     * @param factor fator de superamostragem k (amostras por eixo)
     */
    public static RasterImage downsample(RasterImage high, int factor, DownsampleFilter filter) {
        if (high.width() % factor != 0 || high.height() % factor != 0) {
            throw new IllegalArgumentException("Dimensões não são múltiplas do fator");
        }
        int width = high.width() / factor;
        int height = high.height() / factor;
        Kernel kernel = new Kernel(factor, filter);

        // Passada horizontal: para cada linha de amostras, combina as colunas
        int highHeight = high.height();
        float[] mid = new float[width * highHeight * 4]; // ARGB intercalado
        int[] src = high.data();
        for (int y = 0; y < highHeight; y++) {
            int rowOffset = y * high.width();
            for (int x = 0; x < width; x++) {
                float a = 0, r = 0, g = 0, b = 0;
                int base = x * factor;
                for (int t = 0; t < kernel.weights.length; t++) {
                    int sx = clamp(base + kernel.firstOffset + t, high.width());
                    int c = src[rowOffset + sx];
                    float w = kernel.weights[t];
                    a += w * (c >>> 24);
                    r += w * ((c >> 16) & 0xFF);
                    g += w * ((c >> 8) & 0xFF);
                    b += w * (c & 0xFF);
                }
                int m = (y * width + x) * 4;
                mid[m] = a;
                mid[m + 1] = r;
                mid[m + 2] = g;
                mid[m + 3] = b;
            }
        }

        // Passada vertical: combina as linhas
        RasterImage result = new RasterImage(width, height, RasterImage.TRANSPARENT);
        int[] dst = result.data();
        for (int y = 0; y < height; y++) {
            int base = y * factor;
            for (int x = 0; x < width; x++) {
                float a = 0, r = 0, g = 0, b = 0;
                for (int t = 0; t < kernel.weights.length; t++) {
                    int sy = clamp(base + kernel.firstOffset + t, highHeight);
                    int m = (sy * width + x) * 4;
                    float w = kernel.weights[t];
                    a += w * mid[m];
                    r += w * mid[m + 1];
                    g += w * mid[m + 2];
                    b += w * mid[m + 3];
                }
                dst[y * width + x] = (toByte(a) << 24) | (toByte(r) << 16) | (toByte(g) << 8) | toByte(b);
            }
        }
        return result;
    }

    /**
     * Pesos 1D do filtro, iguais para todos os pixels (a grade de amostras se
     * repete). A amostra t (relativa ao 1º subpixel do pixel) tem centro em
     * (t + 0,5)/k e está a d = (t + 0,5)/k − 0,5 do centro do pixel.
     * Os pesos são normalizados para somar 1 (média ponderada).
     */
    static final class Kernel {
        final int firstOffset;
        final float[] weights;

        Kernel(int factor, DownsampleFilter filter) {
            int reach = (int) Math.ceil((filter.radius() - 0.5) * factor); // amostras além do pixel
            firstOffset = -reach;
            double[] raw = new double[factor + 2 * reach];
            double sum = 0;
            for (int t = 0; t < raw.length; t++) {
                double d = (firstOffset + t + 0.5) / factor - 0.5;
                raw[t] = filter.weight(d);
                sum += raw[t];
            }
            weights = new float[raw.length];
            for (int t = 0; t < raw.length; t++) {
                weights[t] = (float) (raw[t] / sum);
            }
        }
    }

    /** Borda da imagem: repete a última amostra. */
    private static int clamp(int index, int size) {
        return index < 0 ? 0 : (index >= size ? size - 1 : index);
    }

    private static int toByte(float value) {
        int v = Math.round(value);
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
