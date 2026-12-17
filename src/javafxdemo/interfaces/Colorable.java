package javafxdemo.interfaces;

import javafx.scene.paint.Color;

/**
 * Capability interface for objects that support fill and stroke colors.
 */
public interface Colorable {
    void setFill(Color fill);
    void setStroke(Color stroke);
}
