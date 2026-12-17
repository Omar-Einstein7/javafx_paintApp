package javafxdemo.exceptions;

/**
 * Checked exception thrown when a shape is given non-positive dimensions
 * or a resize factor outside the valid range [0.1, 10.0].
 */
public class InvalidShapeException extends Exception {

    public InvalidShapeException(String message) {
        super(message);
    }
}
