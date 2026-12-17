package javafxdemo.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Generic layer container bounded to Shape or any Shape subclass.
 * Demonstrates bounded type parameters (<T extends Shape>) so layer items
 * can be stored type-safely and queried polymorphically.
 */
public class Layer<T extends Shape> {

    private final String name;
    private final ArrayList<T> shapes = new ArrayList<>();

    public Layer(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void add(T shape) {
        if (shape != null) {
            shapes.add(shape);
        }
    }

    public boolean remove(T shape) {
        return shapes.remove(shape);
    }

    public T get(int index) {
        return shapes.get(index);
    }

    public List<T> getAll() {
        return Collections.unmodifiableList(shapes);
    }

    public int size() {
        return shapes.size();
    }

    public void clear() {
        shapes.clear();
    }

    /**
     * Computes total area of all shapes in this layer using polymorphism.
     */
    public double getTotalArea() {
        double total = 0;
        for (T shape : shapes) {
            total += shape.area();
        }
        return total;
    }
}
