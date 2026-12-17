package javafxdemo.exceptions;

/**
 * Unchecked exception thrown when Move, Resize, Recolor, or Delete
 * is attempted while no shape is currently selected.
 */
public class ShapeNotSelectedException extends RuntimeException {

    public ShapeNotSelectedException(String message) {
        super(message);
    }
}
