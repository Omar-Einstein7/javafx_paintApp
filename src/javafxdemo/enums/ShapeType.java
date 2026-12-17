package javafxdemo.enums;

import javafx.scene.paint.Color;
import javafxdemo.exceptions.InvalidShapeException;
import javafxdemo.model.CircleShape;
import javafxdemo.model.EllipseShape;
import javafxdemo.model.LineShape;
import javafxdemo.model.RectangleShape;
import javafxdemo.model.Shape;
import javafxdemo.model.TriangleShape;

/**
 * Enum of supported shape types. Each constant holds a display label
 * and acts as a factory for creating new shapes and parsing saved lines.
 */
public enum ShapeType {
    CIRCLE("Circle"),
    RECTANGLE("Rectangle"),
    LINE("Line"),
    TRIANGLE("Triangle"),
    ELLIPSE("Ellipse"); // 5th shape added for extensibility (Requirement 1.8 / D3)

    private final String label;

    ShapeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Creates a default-sized Shape centered/anchored at (x, y).
     */
    public Shape create(double x, double y) throws InvalidShapeException {
        Color defaultFill = Color.LIGHTSKYBLUE;
        Color defaultStroke = Color.DARKBLUE;
        double defaultStrokeWidth = 2.0;

        switch (this) {
            case CIRCLE:
                return new CircleShape(x, y, 40, defaultFill, defaultStroke, defaultStrokeWidth);
            case RECTANGLE:
                return new RectangleShape(x, y, 90, 60, defaultFill, defaultStroke, defaultStrokeWidth);
            case LINE:
                return new LineShape(x, y, 80, 40, defaultFill, defaultStroke, defaultStrokeWidth);
            case TRIANGLE:
                return new TriangleShape(x, y, 80, 70, defaultFill, defaultStroke, defaultStrokeWidth);
            case ELLIPSE:
                return new EllipseShape(x, y, 55, 35, defaultFill, defaultStroke, defaultStrokeWidth);
            default:
                throw new InvalidShapeException("Unknown shape type: " + this);
        }
    }

    /**
     * Reconstructs a Shape instance from tokenized file fields.
     * Keeping parsing inside ShapeType ensures Drawing needs zero changes
     * when a new shape constant and subclass are added.
     */
    public Shape fromFileParts(String[] parts) throws InvalidShapeException {
        double x = Double.parseDouble(parts[1].trim());
        double y = Double.parseDouble(parts[2].trim());

        if (this == CIRCLE) {
            double radius = Double.parseDouble(parts[3].trim());
            Color fill = Color.web(parts[4].trim());
            Color stroke = Color.web(parts[5].trim());
            double strokeWidth = Double.parseDouble(parts[6].trim());
            return new CircleShape(x, y, radius, fill, stroke, strokeWidth);
        }

        double p1 = Double.parseDouble(parts[3].trim());
        double p2 = Double.parseDouble(parts[4].trim());
        Color fill = Color.web(parts[5].trim());
        Color stroke = Color.web(parts[6].trim());
        double strokeWidth = Double.parseDouble(parts[7].trim());

        switch (this) {
            case RECTANGLE:
                return new RectangleShape(x, y, p1, p2, fill, stroke, strokeWidth);
            case LINE:
                return new LineShape(x, y, p1, p2, fill, stroke, strokeWidth);
            case TRIANGLE:
                return new TriangleShape(x, y, p1, p2, fill, stroke, strokeWidth);
            case ELLIPSE:
                return new EllipseShape(x, y, p1, p2, fill, stroke, strokeWidth);
            default:
                throw new InvalidShapeException("Unsupported shape type in file: " + this);
        }
    }
}
