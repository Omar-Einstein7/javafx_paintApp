package javafxdemo.model;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.DrawingFileException;
import javafxdemo.exceptions.InvalidShapeException;

/**
 * Manages the collection of shapes in z-order (drawing order)
 * and handles saving/loading drawings with try-with-resources.
 */
public class Drawing {

    private final ArrayList<Shape> shapes = new ArrayList<>();

    public void add(Shape shape) {
        if (shape != null) {
            shapes.add(shape);
        }
    }

    public boolean remove(Shape shape) {
        return shapes.remove(shape);
    }

    public void clear() {
        shapes.clear();
    }

    public ArrayList<Shape> getShapes() {
        return shapes;
    }

    public Shape getSelected() {
        for (Shape s : shapes) {
            if (s.isSelected()) {
                return s;
            }
        }
        return null;
    }

    public void selectShape(Shape target) {
        for (Shape s : shapes) {
            s.setSelected(s == target);
        }
    }

    /**
     * Searches backwards from the end of the ArrayList so the top-most
     * (most recently drawn) shape that contains (x, y) is selected first.
     * Searching from the end matters: shapes drawn later are on top.
     */
    public Shape findShapeAt(double x, double y) {
        for (int i = shapes.size() - 1; i >= 0; i--) {
            Shape s = shapes.get(i);
            if (s.contains(x, y)) {
                return s;
            }
        }
        return null;
    }

    /**
     * Saves all shapes to a text file (one shape per line) using try-with-resources.
     */
    public void saveToFile(File file) throws DrawingFileException {
        try (PrintWriter out = new PrintWriter(file)) {
            for (Shape s : shapes) {
                out.println(s.toFileLine());
            }
        } catch (IOException e) {
            throw new DrawingFileException("Failed to save drawing to " + file.getName(), e);
        }
    }

    /**
     * Loads shapes from a text file using try-with-resources.
     * Damaged lines are skipped and logged (with line number, getMessage(), and getCause())
     * so the application never crashes when opening a partially corrupted file.
     */
    public List<String> loadFromFile(File file) throws DrawingFileException {
        List<String> warnings = new ArrayList<>();
        ArrayList<Shape> loadedShapes = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                try {
                    Shape shape = parseShapeLine(line, lineNumber);
                    shape.clampInsideCanvas();
                    loadedShapes.add(shape);
                } catch (DrawingFileException lineEx) {
                    System.err.println("Corrupted line " + lineNumber + " -> getMessage(): " + lineEx.getMessage());
                    System.err.println("Corrupted line " + lineNumber + " -> getCause(): " + lineEx.getCause());
                    warnings.add("Line " + lineNumber);
                }
            }
        } catch (IOException e) {
            throw new DrawingFileException("Failed to open drawing file: " + file.getName(), e);
        }

        shapes.clear();
        shapes.addAll(loadedShapes);
        return warnings;
    }

    private Shape parseShapeLine(String line, int lineNumber) throws DrawingFileException {
        String[] parts = line.split(";");
        try {
            ShapeType type = ShapeType.valueOf(parts[0].trim().toUpperCase());
            return type.fromFileParts(parts);
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException | InvalidShapeException e) {
            throw new DrawingFileException("Damaged shape data on line " + lineNumber + ": " + line, e);
        }
    }
}
