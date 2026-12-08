/**
 * Módulo da aplicação. O JavaFX só é usado pela camada de interface (pacote ui)
 * e o java.desktop só para gravar o PNG (ImageIO). Os algoritmos de
 * rasterização e antialiasing não dependem de nenhuma biblioteca gráfica.
 */
module cg.tp2 {
    requires javafx.controls;
    requires java.desktop;

    exports cg.tp2;
}
