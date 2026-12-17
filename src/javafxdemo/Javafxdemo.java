package javafxdemo;

import java.io.File;
import java.util.EnumMap;
import java.util.Map;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafxdemo.enums.ResizeCorner;
import javafxdemo.enums.ShapeType;
import javafxdemo.enums.Tool;
import javafxdemo.exceptions.DrawingFileException;
import javafxdemo.exceptions.InvalidShapeException;
import javafxdemo.exceptions.ShapeNotSelectedException;
import javafxdemo.interfaces.Colorable;
import javafxdemo.interfaces.Movable;
import javafxdemo.interfaces.Resizable;
import javafxdemo.model.Drawing;
import javafxdemo.model.Shape;

public class Javafxdemo extends Application {

    private final Drawing drawing = new Drawing();

    private ShapeType currentShapeType = ShapeType.CIRCLE;
    private Tool currentTool = Tool.DRAW;

    private final Map<ShapeType, Button> shapeButtons = new EnumMap<>(ShapeType.class);
    private final Map<Tool, Button> toolButtons = new EnumMap<>(Tool.class);

    private Canvas canvas;
    private Label statusLabel;
    private ColorPicker fillPicker;
    private ColorPicker strokePicker;
    private TextField resizeField;

    private double dragStartX;
    private double dragStartY;
    private double lastMouseX;
    private double lastMouseY;
    private double lastResizeDist;

    private boolean isDrawingDrag = false;
    private boolean isMovingDrag = false;
    private boolean isResizingDrag = false;
    private boolean isSyncingPickers = false;
    private Shape activeDrawShape = null;
    // Non-null only while dragging a corner handle: that corner moves,
    // the opposite corner stays fixed. Null = uniform resize by drag distance.
    private ResizeCorner activeResizeCorner = null;

    @Override
    public void start(Stage stage) {
        HBox toolbar = buildToolbar(stage);

        // Center Canvas inside a clean workspace holder
        canvas = new Canvas(Shape.CANVAS_WIDTH, Shape.CANVAS_HEIGHT);
        StackPane canvasHolder = new StackPane(canvas);
        canvasHolder.setPadding(new Insets(10));
        canvasHolder.setStyle("-fx-background-color: #e5e7eb;");

        // Bottom Status Label
        statusLabel = new Label("Ready. Drag on the canvas to draw a shape at your desired size, or click for default size.");
        statusLabel.setPadding(new Insets(7, 12, 7, 12));
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setStyle("-fx-background-color: #f3f4f6; -fx-border-color: #d1d5db; -fx-font-size: 12px;");

        setupMouseHandlers();

        BorderPane root = new BorderPane();
        root.setTop(toolbar);
        root.setCenter(canvasHolder);
        root.setBottom(statusLabel);

        updateToolbarStyles();
        redrawCanvas();

        Scene scene = new Scene(root, 1320, 730);
        stage.setTitle("SmartPaint - Interactive Paint");
        stage.setScene(scene);
        stage.show();
    }

    private HBox buildToolbar(Stage stage) {
        HBox toolbar = new HBox(5);
        toolbar.setPadding(new Insets(7, 10, 7, 10));
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #cbd5e1;");

        // Shape buttons created by looping over ShapeType.values()
        for (ShapeType type : ShapeType.values()) {
            Button btn = new Button(type.getLabel());
            btn.setOnAction(e -> {
                try {
                    currentShapeType = type;
                    currentTool = Tool.DRAW;
                    updateToolbarStyles();
                    setStatusInfo("Shape: " + type.getLabel() + " | Drag on canvas to draw custom size.");
                } catch (Exception ex) {
                    setStatusError("Error: " + ex.getMessage());
                } finally {
                    canvas.setCursor(Cursor.DEFAULT);
                    redrawCanvas();
                }
            });
            shapeButtons.put(type, btn);
            toolbar.getChildren().add(btn);
        }

        toolbar.getChildren().add(new Separator());

        // Tool buttons created by looping over Tool.values()
        for (Tool tool : Tool.values()) {
            Button btn = new Button(tool.getLabel());
            btn.setOnAction(e -> {
                try {
                    currentTool = tool;
                    updateToolbarStyles();
                    setStatusInfo("Tool: " + tool.getLabel());
                } catch (Exception ex) {
                    setStatusError("Error: " + ex.getMessage());
                } finally {
                    canvas.setCursor(Cursor.DEFAULT);
                    redrawCanvas();
                }
            });
            toolButtons.put(tool, btn);
            toolbar.getChildren().add(btn);
        }

        toolbar.getChildren().add(new Separator());

        // Fill and Outline ColorPickers
        fillPicker = new ColorPicker(Color.LIGHTSKYBLUE);
        fillPicker.setStyle("-fx-color-label-visible: false;");
        fillPicker.setPrefWidth(44);
        fillPicker.setOnAction(e -> applyColorToSelectedIfAny());

        strokePicker = new ColorPicker(Color.DARKBLUE);
        strokePicker.setStyle("-fx-color-label-visible: false;");
        strokePicker.setPrefWidth(44);
        strokePicker.setOnAction(e -> applyColorToSelectedIfAny());

        // Resize factor TextField + button. The field starts EMPTY on
        // purpose: pressing Resize without typing a factor shows a
        // message instead of silently applying a preset multiplier.
        resizeField = new TextField();
        resizeField.setPrefWidth(46);
        resizeField.setPromptText("Factor");
        resizeField.setOnAction(e -> handleResizeButton());

        Button resizeBtn = new Button("Resize");
        resizeBtn.setOnAction(e -> handleResizeButton());

        Button deleteBtn = new Button("Delete");
        deleteBtn.setOnAction(e -> handleDeleteButton());

        Button saveBtn = new Button("Save");
        saveBtn.setOnAction(e -> handleSaveButton(stage));

        Button openBtn = new Button("Open");
        openBtn.setOnAction(e -> handleOpenButton(stage));

        toolbar.getChildren().addAll(
                new Label("Fill"), fillPicker,
                new Label("Line"), strokePicker,
                new Separator(),
                new Label("Factor"), resizeField, resizeBtn,
                new Separator(),
                deleteBtn, saveBtn, openBtn
        );

        return toolbar;
    }

    private void updateToolbarStyles() {
        String activeStyle = "-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 5 9;";
        String normalStyle = "-fx-background-color: #ffffff; -fx-text-fill: #1e293b; -fx-border-color: #cbd5e1; -fx-border-radius: 3; -fx-background-radius: 3; -fx-padding: 5 9;";

        for (Map.Entry<ShapeType, Button> entry : shapeButtons.entrySet()) {
            boolean isActive = (currentTool == Tool.DRAW && entry.getKey() == currentShapeType);
            entry.getValue().setStyle(isActive ? activeStyle : normalStyle);
        }

        for (Map.Entry<Tool, Button> entry : toolButtons.entrySet()) {
            boolean isActive = (entry.getKey() == currentTool);
            entry.getValue().setStyle(isActive ? activeStyle : normalStyle);
        }
    }

    private void setupMouseHandlers() {
        canvas.setOnMouseMoved(e -> {
            if (!isDrawingDrag && !isMovingDrag && !isResizingDrag) {
                Shape selected = drawing.getSelected();
                if (selected != null && selected.isOnResizeHandle(e.getX(), e.getY())) {
                    canvas.setCursor(Cursor.NW_RESIZE);
                } else if (currentTool == Tool.DRAW) {
                    canvas.setCursor(Cursor.CROSSHAIR);
                } else if (drawing.findShapeAt(e.getX(), e.getY()) != null) {
                    // Hovering a shape: it can be clicked/dragged
                    canvas.setCursor(Cursor.MOVE);
                } else {
                    canvas.setCursor(Cursor.DEFAULT);
                }
            }
        });

        canvas.setOnMousePressed(e -> {
            try {
                double mx = e.getX();
                double my = e.getY();
                dragStartX = mx;
                dragStartY = my;
                lastMouseX = mx;
                lastMouseY = my;

                switch (currentTool) {
                    case DRAW:
                        activeDrawShape = currentShapeType.create(mx, my);
                        activeDrawShape.setFill(fillPicker.getValue());
                        activeDrawShape.setStroke(strokePicker.getValue());
                        activeDrawShape.clampInsideCanvas();
                        drawing.add(activeDrawShape);
                        drawing.selectShape(activeDrawShape);
                        isDrawingDrag = true;
                        canvas.setCursor(Cursor.CROSSHAIR);
                        setStatusInfo("Drawing " + activeDrawShape.getType().getLabel() + " (drag to set size)");
                        break;

                    case SELECT:
                        Shape currentSelected = drawing.getSelected();
                        ResizeCorner grabbedCorner = (currentSelected == null) ? null : currentSelected.getHandleAt(mx, my);
                        if (grabbedCorner != null) {
                            activeResizeCorner = grabbedCorner;
                            isResizingDrag = true;
                            canvas.setCursor(Cursor.NW_RESIZE);
                            setStatusInfo("Drag the " + grabbedCorner.getLabel() + " corner to resize (opposite corner stays fixed)");
                            break;
                        }
                        Shape found = drawing.findShapeAt(mx, my);
                        drawing.selectShape(found);
                        if (found != null) {
                            syncPickersWithShape(found);
                            setStatusInfo("Selected: " + found + " | Area: " + String.format("%.1f", found.area()));
                        } else {
                            setStatusInfo("No shape at (" + (int) mx + ", " + (int) my + ").");
                        }
                        break;

                    case MOVE:
                        Shape hitMove = drawing.findShapeAt(mx, my);
                        if (hitMove != null) {
                            drawing.selectShape(hitMove);
                            syncPickersWithShape(hitMove);
                        }
                        Shape toMove = drawing.getSelected();
                        if (toMove == null) {
                            throw new ShapeNotSelectedException("Select a shape first before moving.");
                        }
                        isMovingDrag = true;
                        canvas.setCursor(Cursor.MOVE);
                        setStatusInfo("Moving " + toMove);
                        break;

                    case RESIZE:
                        Shape hitResize = drawing.findShapeAt(mx, my);
                        if (hitResize != null) {
                            drawing.selectShape(hitResize);
                            syncPickersWithShape(hitResize);
                        }
                        Shape toResize = drawing.getSelected();
                        if (toResize == null) {
                            throw new ShapeNotSelectedException("Select a shape first before resizing.");
                        }
                        isResizingDrag = true;
                        canvas.setCursor(Cursor.NW_RESIZE);
                        ResizeCorner resizeGrabbedCorner = toResize.getHandleAt(mx, my);
                        if (resizeGrabbedCorner != null) {
                            // Grabbed a corner handle: only that corner moves
                            activeResizeCorner = resizeGrabbedCorner;
                            setStatusInfo("Drag the " + resizeGrabbedCorner.getLabel() + " corner to resize " + toResize.getType().getLabel() + " (opposite corner stays fixed)");
                        } else {
                            // Grabbed the shape body: uniform resize by drag distance
                            lastResizeDist = Math.max(10.0, Math.hypot(mx - toResize.getCenterX(), my - toResize.getCenterY()));
                            setStatusInfo("Drag outward to grow / inward to shrink " + toResize.getType().getLabel() + " (clicking only selects it)");
                        }
                        break;

                    case RECOLOR:
                        Shape hitRecolor = drawing.findShapeAt(mx, my);
                        if (hitRecolor != null) {
                            drawing.selectShape(hitRecolor);
                        }
                        Shape selected = drawing.getSelected();
                        if (selected == null) {
                            throw new ShapeNotSelectedException("Select a shape first before recoloring.");
                        }
                        Colorable colorable = selected;
                        colorable.setFill(fillPicker.getValue());
                        colorable.setStroke(strokePicker.getValue());
                        setStatusInfo("Recolored " + selected);
                        break;
                }
            } catch (InvalidShapeException | ShapeNotSelectedException | NumberFormatException ex) {
                isDrawingDrag = false;
                isMovingDrag = false;
                isResizingDrag = false;
                activeResizeCorner = null;
                setStatusError("Error: " + ex.getMessage());
            } finally {
                if (!isDrawingDrag && !isMovingDrag && !isResizingDrag) {
                    canvas.setCursor(Cursor.DEFAULT);
                }
                redrawCanvas();
            }
        });

        canvas.setOnMouseDragged(e -> {
            try {
                double mx = e.getX();
                double my = e.getY();

                if (isDrawingDrag && activeDrawShape != null) {
                    if (Math.hypot(mx - dragStartX, my - dragStartY) >= 5.0) {
                        activeDrawShape.setBoundsFromDrag(dragStartX, dragStartY, mx, my);
                        int w = (int) (activeDrawShape.getMaxX() - activeDrawShape.getMinX());
                        int h = (int) (activeDrawShape.getMaxY() - activeDrawShape.getMinY());
                        setStatusInfo("Drawing " + activeDrawShape.getType().getLabel()
                                + " | Size: " + w + " x " + h
                                + " | Area: " + String.format("%.1f", activeDrawShape.area()));
                    }
                } else if (isMovingDrag) {
                    Shape selected = drawing.getSelected();
                    if (selected == null) {
                        throw new ShapeNotSelectedException("No shape selected to move.");
                    }
                    double dx = mx - lastMouseX;
                    double dy = my - lastMouseY;
                    Movable movable = selected;
                    movable.moveBy(dx, dy);
                    lastMouseX = mx;
                    lastMouseY = my;
                    setStatusInfo("Moved " + selected);
                } else if (isResizingDrag && activeResizeCorner != null) {
                    // Corner-handle drag: only the grabbed corner follows the mouse
                    Shape selected = drawing.getSelected();
                    if (selected == null) {
                        throw new ShapeNotSelectedException("No shape selected to resize.");
                    }
                    try {
                        selected.resizeFromCorner(activeResizeCorner, mx, my);
                    } catch (InvalidShapeException ex) {
                        // Never cancel the drag because of a size error:
                        // show the reason and keep dragging
                        // (the finally block below redraws the canvas)
                        setStatusError("Error: " + ex.getMessage());
                        return;
                    }
                    int w = (int) (selected.getMaxX() - selected.getMinX());
                    int h = (int) (selected.getMaxY() - selected.getMinY());
                    setStatusInfo("Resized " + selected.getType().getLabel() + " from " + activeResizeCorner.getLabel()
                            + " corner | Size: " + w + " x " + h
                            + " | Area: " + String.format("%.1f", selected.area()));
                } else if (isResizingDrag) {
                    Shape selected = drawing.getSelected();
                    if (selected == null) {
                        throw new ShapeNotSelectedException("No shape selected to resize.");
                    }
                    double newDist = Math.hypot(mx - selected.getCenterX(), my - selected.getCenterY());
                    if (newDist >= 5.0 && lastResizeDist > 0) {
                        double factor = newDist / lastResizeDist;
                        // Keep the factor inside the valid range instead of failing
                        factor = Math.max(0.1, Math.min(10.0, factor));
                        if (Math.abs(factor - 1.0) > 0.01) {
                            try {
                                Resizable resizable = selected;
                                resizable.resize(factor);
                                int w = (int) (selected.getMaxX() - selected.getMinX());
                                int h = (int) (selected.getMaxY() - selected.getMinY());
                                setStatusInfo("Resized " + selected.getType().getLabel()
                                        + " | Size: " + w + " x " + h
                                        + " | Area: " + String.format("%.1f", selected.area()));
                            } catch (InvalidShapeException ex) {
                                // Minimum size reached: show the reason but KEEP the
                                // drag alive, so dragging outward again grows the
                                // shape right away (no freeze, no re-click needed)
                                setStatusError("Error: " + ex.getMessage());
                            }
                        }
                        // Always track the mouse, even after an error above,
                        // so the next move is relative to the current position
                        lastResizeDist = newDist;
                    }
                }
            } catch (InvalidShapeException | ShapeNotSelectedException | NumberFormatException ex) {
                isDrawingDrag = false;
                isMovingDrag = false;
                isResizingDrag = false;
                activeResizeCorner = null;
                setStatusError("Error: " + ex.getMessage());
            } finally {
                if (!isDrawingDrag && !isMovingDrag && !isResizingDrag) {
                    canvas.setCursor(Cursor.DEFAULT);
                }
                redrawCanvas();
            }
        });

        canvas.setOnMouseReleased(e -> {
            try {
                finishDrawingDrag();
                // NOTE: releasing the mouse without dragging does NOT resize.
                // Clicking a shape with the Resize tool only selects it;
                // resizing happens while dragging, or via the Factor field
                // + Resize button.
            } catch (InvalidShapeException | ShapeNotSelectedException | NumberFormatException ex) {
                setStatusError("Error: " + ex.getMessage());
            } finally {
                isDrawingDrag = false;
                isMovingDrag = false;
                isResizingDrag = false;
                activeDrawShape = null;
                activeResizeCorner = null;
                canvas.setCursor(Cursor.DEFAULT);
                redrawCanvas();
            }
        });
    }

    // Runs when the mouse is released after drawing a shape: validates the
    // created size (a zero-width AND zero-height shape is invalid) and
    // reports the finished shape in the status bar.
    private void finishDrawingDrag() throws InvalidShapeException {
        if (isDrawingDrag && activeDrawShape != null) {
            int w = (int) (activeDrawShape.getMaxX() - activeDrawShape.getMinX());
            int h = (int) (activeDrawShape.getMaxY() - activeDrawShape.getMinY());
            if (w <= 0 && h <= 0) {
                throw new InvalidShapeException("Created shape has zero size.");
            }
            setStatusInfo("Created " + activeDrawShape + " | Size: " + w + " x " + h
                    + " | Area: " + String.format("%.1f", activeDrawShape.area()));
        }
    }

    private void syncPickersWithShape(Shape shape) {
        isSyncingPickers = true;
        try {
            fillPicker.setValue(shape.getFillColor());
            strokePicker.setValue(shape.getStrokeColor());
        } finally {
            isSyncingPickers = false;
        }
    }

    private void applyColorToSelectedIfAny() {
        if (isSyncingPickers) {
            return;
        }
        try {
            Shape selected = drawing.getSelected();
            if (selected != null) {
                Colorable colorable = selected;
                colorable.setFill(fillPicker.getValue());
                colorable.setStroke(strokePicker.getValue());
                setStatusInfo("Updated style for " + selected);
            }
        } catch (Exception ex) {
            setStatusError("Error: " + ex.getMessage());
        } finally {
            canvas.setCursor(Cursor.DEFAULT);
            redrawCanvas();
        }
    }

    private void handleResizeButton() {
        try {
            applyResizeToSelected();
        } catch (InvalidShapeException | ShapeNotSelectedException | NumberFormatException ex) {
            setStatusError("Error: " + ex.getMessage());
        } finally {
            canvas.setCursor(Cursor.DEFAULT);
            redrawCanvas();
        }
    }

    private void applyResizeToSelected() throws InvalidShapeException {
        Shape selected = drawing.getSelected();
        if (selected == null) {
            throw new ShapeNotSelectedException("Select a shape first before resizing.");
        }
        double factor;
        String factorText = resizeField.getText().trim();
        if (factorText.isEmpty()) {
            throw new NumberFormatException("Type a resize factor first (e.g. 1.5), then press Resize.");
        }
        try {
            factor = Double.parseDouble(factorText);
        } catch (NumberFormatException ex) {
            throw new NumberFormatException("Resize factor must be a valid number (got '" + resizeField.getText() + "').");
        }
        Resizable resizable = selected;
        resizable.resize(factor);
        int w = (int) (selected.getMaxX() - selected.getMinX());
        int h = (int) (selected.getMaxY() - selected.getMinY());
        setStatusInfo("Resized " + selected + " by " + factor + " | Size: " + w + " x " + h
                + " | Area: " + String.format("%.1f", selected.area()));
    }

    private void handleDeleteButton() {
        try {
            Shape selected = drawing.getSelected();
            if (selected == null) {
                throw new ShapeNotSelectedException("Select a shape first before deleting.");
            }
            drawing.remove(selected);
            setStatusInfo("Deleted " + selected);
        } catch (ShapeNotSelectedException ex) {
            setStatusError("Error: " + ex.getMessage());
        } finally {
            canvas.setCursor(Cursor.DEFAULT);
            redrawCanvas();
        }
    }

    private void handleSaveButton(Stage stage) {
        try {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Drawing");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
            File file = chooser.showSaveDialog(stage);
            if (file != null) {
                drawing.saveToFile(file);
                setStatusInfo("Saved " + drawing.getShapes().size() + " shape(s) to " + file.getName());
            }
        } catch (DrawingFileException ex) {
            setStatusError("Save error: " + ex.getMessage());
            System.err.println("getMessage(): " + ex.getMessage());
            System.err.println("getCause(): " + ex.getCause());
        } finally {
            canvas.setCursor(Cursor.DEFAULT);
            redrawCanvas();
        }
    }

    private void handleOpenButton(Stage stage) {
        try {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Open Drawing");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
            File file = chooser.showOpenDialog(stage);
            if (file != null) {
                java.util.List<String> warnings = drawing.loadFromFile(file);
                if (warnings.isEmpty()) {
                    setStatusInfo("Loaded " + drawing.getShapes().size() + " shape(s) from " + file.getName());
                } else {
                    setStatusError("Loaded with " + warnings.size() + " damaged line(s) skipped: " + String.join(" | ", warnings));
                }
            }
        } catch (DrawingFileException ex) {
            setStatusError("Open error: " + ex.getMessage());
            System.err.println("getMessage(): " + ex.getMessage());
            System.err.println("getCause(): " + ex.getCause());
        } finally {
            canvas.setCursor(Cursor.DEFAULT);
            redrawCanvas();
        }
    }

    private void setStatusInfo(String message) {
        statusLabel.setStyle("-fx-background-color: #f3f4f6; -fx-border-color: #d1d5db; -fx-font-size: 12px;");
        statusLabel.setText(message);
    }

    private void setStatusError(String message) {
        statusLabel.setStyle("-fx-background-color: #fef2f2; -fx-border-color: #fecaca; -fx-text-fill: #b91c1c; -fx-font-weight: bold; -fx-font-size: 12px;");
        statusLabel.setText(message);
    }

    // Polymorphic redraw: one loop calling draw(gc) on every Shape reference
    private void redrawCanvas() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineWidth(1);
        gc.strokeRect(0.5, 0.5, canvas.getWidth() - 1, canvas.getHeight() - 1);

        for (Shape s : drawing.getShapes()) {
            s.draw(gc);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
