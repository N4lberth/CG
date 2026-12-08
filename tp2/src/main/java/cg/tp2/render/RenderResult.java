package cg.tp2.render;

import cg.tp2.raster.RasterImage;

/**
 * Imagem gerada e o custo para gerá-la.
 *
 * @param image    imagem final, já na resolução pedida
 * @param nanos    tempo de renderização
 * @param samples  amostras avaliadas: W·H sem antialiasing, W·H·k² na
 *                 superamostragem e, na amostragem por área, pixels W·H do
 *                 fundo + pixels cuja cobertura foi calculada
 * @param settings parâmetros usados
 */
public record RenderResult(RasterImage image, long nanos, long samples, RenderSettings settings) {

    public double millis() {
        return nanos / 1e6;
    }
}
