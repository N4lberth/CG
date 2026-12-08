package cg.tp2.render;

/** Técnica usada para gerar a imagem. */
public enum AntialiasingMode {
    NONE("Sem antialiasing"),
    SUPERSAMPLING("Superamostragem (SSAA)"),
    AREA("Amostragem por área");

    private final String label;

    AntialiasingMode(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
