package javafxdemo.interfaces;

/**
 * Capability interface for objects that track selection state.
 */
public interface Selectable {
    boolean isSelected();
    void setSelected(boolean selected);
}
