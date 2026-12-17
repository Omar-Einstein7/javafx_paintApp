package javafxdemo.enums;

/**
 * Mouse interaction tools available on the SmartPaint toolbar.
 */
public enum Tool {
    DRAW("Draw"),
    SELECT("Select"),
    MOVE("Move"),
    RESIZE("Resize"),
    RECOLOR("Recolor");

    private final String label;

    Tool(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
