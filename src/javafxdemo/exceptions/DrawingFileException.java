package javafxdemo.exceptions;

/**
 * Checked exception used during Save and Open operations.
 * Supports exception chaining via (String message, Throwable cause)
 * to preserve the underlying IOException or NumberFormatException.
 */
public class DrawingFileException extends Exception {

    public DrawingFileException(String message) {
        super(message);
    }

    public DrawingFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
