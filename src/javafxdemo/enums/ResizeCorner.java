package javafxdemo.enums;

/**
 * The four corners of a selected shape's selection box. When the user
 * drags one corner handle, only that corner moves and the opposite
 * corner stays fixed (like in real Paint programs).
 */
public enum ResizeCorner {
    TOP_LEFT("top-left"),
    TOP_RIGHT("top-right"),
    BOTTOM_LEFT("bottom-left"),
    BOTTOM_RIGHT("bottom-right");

    private final String label;

    ResizeCorner(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
