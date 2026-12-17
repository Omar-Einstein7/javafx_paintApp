package javafxdemo.interfaces;

import javafxdemo.exceptions.InvalidShapeException;

/**
 * Capability interface for any object that can be scaled by a positive factor.
 */
public interface Resizable {
    void resize(double factor) throws InvalidShapeException;
}
