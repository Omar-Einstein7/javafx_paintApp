# SmartPaint — Assignment 2 Evidence Report

> **DRAFT NOTICE:** This file is a prepared draft assembled from the actual
> project code and test output. Rewrite it in your own words before submission.

| Field | Value |
|---|---|
| Student Name | _(fill in)_ |
| Section | _(fill in)_ |
| Code | _(fill in)_ |
| Unit | ICT - D – 313 / ICT - N – 312 — Java Programming II |
| Assignment | No. 2 — SmartPaint (JavaFX) |
| Hand-out / Hand-in | 12-12-2026 / 25-12-2026 |

**Project structure** (21 Java files):

```text
src/javafxdemo/
├── Javafxdemo.java                  (Application: BorderPane UI + mouse handlers)
├── enums/      ShapeType.java, Tool.java, ResizeCorner.java
├── exceptions/ InvalidShapeException.java, ShapeNotSelectedException.java, DrawingFileException.java
├── interfaces/ Movable.java, Resizable.java, Colorable.java, Selectable.java
├── model/      Shape.java, CircleShape.java, RectangleShape.java, LineShape.java,
│               TriangleShape.java, EllipseShape.java, TextLabel.java, Layer.java, Drawing.java
└── test/       SmartPaintTest.java  (console test runner, 20 cases)
```

---

## P5 — Core concepts: polymorphism, abstract classes, interfaces, enums

**Abstract class.** `Shape` is `abstract class Shape implements Movable, Resizable, Colorable, Selectable`. It holds the common state as protected fields and implements the common behavior once, while forcing every subclass to provide its own geometry:

```java
public abstract class Shape implements Movable, Resizable, Colorable, Selectable {
    protected int id;
    protected double x;
    protected double y;
    protected Color fillColor;
    protected Color strokeColor;
    protected double strokeWidth;
    protected boolean selected;
    // ... concrete: moveBy(dx,dy), setFill(Color), setStroke(Color), toString()
    public abstract void draw(GraphicsContext gc);
    public abstract boolean contains(double px, double py);
    public abstract void resize(double factor) throws InvalidShapeException;
    public abstract double area();
    public abstract ShapeType getType();
    // plus this project's own abstract helpers: setBoundsFromDrag(...),
    // resizeFromCorner(...), getMinX/getMinY/getMaxX/getMaxY, toFileLine()
}
```

**Interface.** A capability contract, e.g. `Resizable` declares one method and that `resize` must declare the checked exception:

```java
public interface Resizable {
    void resize(double factor) throws InvalidShapeException;
}
```

`Shape` implements all four interfaces, but a non-shape class can implement just what it supports — `TextLabel implements Movable, Colorable` (P6/M3 evidence below).

**Enum.** `ShapeType` is a fixed set of constants, each carrying a label, and acts as a factory:

```java
public enum ShapeType {
    CIRCLE("Circle"), RECTANGLE("Rectangle"), LINE("Line"), TRIANGLE("Triangle"),
    ELLIPSE("Ellipse");   // 5th shape — D3 proof below

    private final String label;
    ShapeType(String label) { this.label = label; }
    public String getLabel() { return label; }

    public Shape create(double x, double y) throws InvalidShapeException {
        switch (this) {
            case CIRCLE:  return new CircleShape(x, y, 40, ...);
            case RECTANGLE: return new RectangleShape(x, y, 90, 60, ...);
            // ...
        }
    }
}
```

**Polymorphism.** The canvas is redrawn with one loop through `Shape` references; the runtime object decides which `draw()` executes:

```java
// Polymorphic redraw: one loop calling draw(gc) on every Shape reference
for (Shape s : drawing.getShapes()) {
    s.draw(gc);
}
```

The same dynamic dispatch is used while drawing: the UI calls `activeDrawShape.setBoundsFromDrag(dragStartX, dragStartY, mx, my)` and each concrete shape sizes itself differently (center+radius, top-left+size, endpoints, …) — with no type check on the shape anywhere in the application code:

```java
// in Shape (abstract — every subclass sizes itself from the drag itself)
public abstract void setBoundsFromDrag(double x1, double y1, double x2, double y2)
        throws InvalidShapeException;
// in the UI mouse-dragged handler — purely polymorphic:
activeDrawShape.setBoundsFromDrag(dragStartX, dragStartY, mx, my);
```

---

## P6 — One abstract class, one interface, an enum, and an `ArrayList`

Evidence: the abstract `Shape` above, one interface (`Resizable`, above), the enums `ShapeType`/`Tool` (whose buttons are created by looping `values()`), and `Drawing` managing an `ArrayList<Shape>` in drawing (z-)order. `findShapeAt` searches **backwards** so the top-most shape wins:

```java
public class Drawing {
    private final ArrayList<Shape> shapes = new ArrayList<>();   // drawing order = z-order

    public Shape findShapeAt(double x, double y) {
        for (int i = shapes.size() - 1; i >= 0; i--) {           // from the end: top-most first
            Shape s = shapes.get(i);
            if (s.contains(x, y)) {
                return s;
            }
        }
        return null;
    }
}
```

Each concrete shape calls `super(...)` and overrides the abstract methods, e.g.:

```java
public class CircleShape extends Shape {
    private double radius;
    public CircleShape(double x, double y, double radius, Color fillColor, Color strokeColor, double strokeWidth)
            throws InvalidShapeException {
        super(x, y, fillColor, strokeColor, strokeWidth);
        if (!Double.isFinite(radius) || radius <= 0) {
            throw new InvalidShapeException("Circle radius must be greater than 0.");
        }
        this.radius = radius;
    }
    @Override public boolean contains(double px, double py) {
        double dx = px - x, dy = py - y;
        return (dx * dx + dy * dy) <= (radius * radius);
    }
    // draw / resize / area / getType / ... overridden the same way
}
```

**Screenshot — the four required shapes drawn on the canvas** (Ellipse is the D3 fifth shape):

![All shapes drawn on canvas](report-assets/shapes-all.png)

---

## M3 — Generic class + effective polymorphism through interfaces

**Generics.** `Layer<T extends Shape>` stores and returns shapes of one concrete type, type-safely:

```java
public class Layer<T extends Shape> {
    private final String name;
    private final ArrayList<T> shapes = new ArrayList<>();

    public T get(int index) { return shapes.get(index); }
    public List<T> getAll() {
        return Collections.unmodifiableList(shapes);
    }
    // Computes total area of all shapes in this layer using polymorphism.
    public double getTotalArea() {
        double total = 0;
        for (T shape : shapes) {
            total += shape.area();   // polymorphic call, no type check
        }
        return total;
    }
}
```

**Polymorphism through interfaces.** Operations are performed through `Movable` / `Resizable` / `Colorable` references, so the same code works for every shape (and for the non-shape `TextLabel`):

```java
Shape c = ShapeType.CIRCLE.create(50, 50);
Movable m = c;   m.moveBy(10, 20);
Resizable r = c; r.resize(2.0);
Colorable col = c; col.setFill(Color.RED);
// TextLabel label = new TextLabel("Hi", 10, 10, ...); label.moveBy(5, 5); // also works: Movable+Colorable
```

**Screenshots — select before / after move + resize + recolor:**

![Selected rectangle before](report-assets/select-before.png)

![After move, resize and recolor](report-assets/select-after.png)

---

## D3 — Extensibility justification (proof: the fifth shape, `EllipseShape`)

**Design decisions.** (1) All drawing/selection/size behavior is declared in the abstract `Shape` and the four capability interfaces, so the UI and `Drawing` only ever talk to `Shape`/interface references. (2) Creation is centralized in the `ShapeType` enum factory (`create(...)` plus file parsing in `fromFileParts(...)`), and toolbar buttons are generated by looping `ShapeType.values()` — a new constant automatically creates a new working toolbar button. (3) Saving is one polymorphic method per shape (`toFileLine()`), and `Drawing` parses lines back through the enum, so `Drawing` needs zero changes for a new shape. Because of (1)–(3), a new shape needs only a new subclass and small enum additions — nothing else is structurally touched. That is the maintainability/reusability claim, proved by `EllipseShape` below.

**Files changed to add the fifth shape (`EllipseShape`) — complete list:**

| # | File | Change |
|---|---|---|
| 1 | `src/javafxdemo/model/EllipseShape.java` | **NEW** — subclass implementing all abstract methods, calling `super(...)` |
| 2 | `src/javafxdemo/enums/ShapeType.java` | **MODIFIED** — added `ELLIPSE("Ellipse")` constant; added the `ELLIPSE` case in `create(x, y)`; added the `ELLIPSE` case in `fromFileParts(parts)` |

No changes were required in `Shape.java`, the interfaces, `Drawing.java`, or `Javafxdemo.java` (the test suite's TC1 assertion was extended to include the new type). The ellipse in the P6 screenshot (labelled "Ellipse (5th shape, D3)") is the visual proof: it was drawn, selected, moved, resized, recolored and saved without any UI or `Drawing` changes.

---

## P7 — Exception hierarchy and try/catch/finally

**Hierarchy** (checked = must be caught or declared; unchecked = `RuntimeException`):

```text
Throwable
├── Exception (checked)
│   ├── InvalidShapeException      — size <= 0, or resize factor outside 0.1–10.0
│   └── DrawingFileException       — wraps IOException / NumberFormatException with (message, cause)
└── RuntimeException (unchecked)
    └── ShapeNotSelectedException  — Move/Resize/Recolor/Delete with nothing selected
```

**try/catch/finally in every event handler.** The handler pattern is always: do the work in `try`, show the problem in the status label in `catch`, and always (in `finally`) reset the cursor and redraw so the window never freezes in a half-drawn state:

```java
canvas.setOnMousePressed(e -> {
    try {
        // ... tool logic; may throw InvalidShapeException / ShapeNotSelectedException ...
    } catch (InvalidShapeException | ShapeNotSelectedException | NumberFormatException ex) {
        setStatusError("Error: " + ex.getMessage());
    } finally {
        canvas.setCursor(Cursor.DEFAULT);
        redrawCanvas();
    }
});
```

So `try` runs the risky code, `catch` converts the failure into a readable status-bar message, and `finally` guarantees cleanup/redraw on **every** path — success, handled error, or unexpected path.

---

## P8 — Exception handling in handlers and input validation

Two places matter most. (1) The event handlers above catch the custom exceptions and the `NumberFormatException` from the resize-factor text field (`applyResizeToSelected` parses the field inside its own try/catch and rethrows as a `NumberFormatException` with a friendly message, which the handler then shows). The field starts empty with a "Factor" prompt, so pressing Resize without typing a value shows that message instead of silently applying a preset multiplier — the amount applied is always the amount the user typed. (2) Constructors and `resize(...)` validate arguments through `validateFactor`:

```java
protected void validateFactor(double factor) throws InvalidShapeException {
    if (!Double.isFinite(factor) || factor < 0.1 || factor > 10.0) {
        throw new InvalidShapeException("Resize factor must be between 0.1 and 10.0 (got " + factor + ")");
    }
}
```

**Screenshot — wrong-input error shown in the (red) status bar while the drawing stays intact:**

![Error shown in status bar](report-assets/error-status.png)

---

## M4 — Custom exceptions and chaining in Save/Open

The three custom exceptions (see P7 hierarchy) chain the original cause where it matters, so no diagnostic information is lost:

```java
public class DrawingFileException extends Exception {
    public DrawingFileException(String message) { super(message); }
    public DrawingFileException(String message, Throwable cause) { super(message, cause); }
}
```

Save uses try-with-resources, so the writer is always closed; Open parses line-by-line and **chains** the parsing failure, skipping the bad line instead of crashing:

```java
try (PrintWriter out = new PrintWriter(file)) {
    for (Shape s : shapes) {
        out.println(s.toFileLine());
    }
} catch (IOException e) {
    throw new DrawingFileException("Failed to save drawing to " + file.getName(), e);
}
```

```java
private Shape parseShapeLine(String line, int lineNumber) throws DrawingFileException {
    String[] parts = line.split(";");
    try {
        ShapeType type = ShapeType.valueOf(parts[0].trim().toUpperCase());
        return type.fromFileParts(parts);
    } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException | InvalidShapeException e) {
        throw new DrawingFileException("Damaged shape data on line " + lineNumber + ": " + line, e);
    }
}
```

**Console evidence** (real output from `SmartPaintTest` TC7 — message *and* cause are both available):

```text
Corrupted line 2 -> getMessage(): Damaged shape data on line 2: CIRCLE;120;BAD_NUMBER;40;#FF0000;#000000;2.0
Corrupted line 2 -> getCause(): java.lang.NumberFormatException: For input string: "BAD_NUMBER"
[PASS] TC7 Damaged file skips bad line & reports line 2
```

---

## D4 — Test results and evaluation of graceful error handling

### Test plan (executed by `javafxdemo.test.SmartPaintTest` — 20 cases, all passing)

| # | Input | Expected Result | Actual Result | Pass/Fail | Screenshot / Evidence |
|---|---|---|---|---|---|
| TC1 | `ShapeType.create(100,100)` for every type | 5 correct shapes created | All 5 types created (`Ellipse` incl.) | PASS | `shapes-all.png` |
| TC2 | Two overlapping circles; `findShapeAt(102,102)` | Top-most (last drawn) returned | Top circle returned | PASS | `shapes-all.png` |
| TC3 | `moveBy` / `resize(2)` / `setFill` via interfaces + `TextLabel` | Position, radius 80, blue fill | All applied via interface refs | PASS | `select-after.png` |
| TC4 | `Layer<CircleShape>` with r=25 circle | Size 1, area π·25² | Correct | PASS | Console output |
| TC5 | **ERROR:** radius −5; `resize(15)` | `InvalidShapeException` both times | Both caught | PASS | `error-status.png` |
| TC6 | **ERROR:** Delete with nothing selected | `ShapeNotSelectedException` | Caught | PASS | `error-status.png` |
| TC7 | **ERROR:** file with bad line 2 | Bad line skipped, line 2 reported, no crash | 2 shapes loaded, "Line 2" reported | PASS | Console (M4) |
| TC8 | **ERROR:** open missing file | `DrawingFileException` with `IOException` cause | Cause is `IOException` | PASS | Console output |
| TC9 | Drag rectangle reverse (200,150)→(50,50) | x=50, y=50, 150×100 | Correct | PASS | `shapes-all.png` |
| TC10 | Save → load round-trip | 2 shapes restored in drawn order | Correct | PASS | Console output |
| TC11 | 20×20 rect + r=10 circle; probes inside/outside | Inside hits, outside misses (`contains` exact); move/resize/recolor work | Correct | PASS | `select-before.png` |
| TC12 | Tiny drags (4×3 rect, r=3 circle, 3×4 line) | Exact dragged sizes, zero size rejected | Correct | PASS | `shapes-all.png` |
| TC13 | `resize(0.1)` twice on r=20 circle, then `resize(2)` | 0.1 allowed → r=2; next 0.1 rejected, size kept; grow to r=4 | Correct | PASS | `error-status.png` |
| TC14 | **ERROR:** `resize(NaN)`, `resize(∞)`, `resize(0)`, `resize(-1)`, `NaN` constructor | All rejected, shape unchanged and finite | Correct | PASS | `error-status.png` |
| TC15 | Move/resize/drag past canvas edges; resize larger than canvas | Shape shifted back inside (1240×620); oversize resize rejected, size unchanged | Correct | PASS | `shapes-all.png` |
| TC16 | Drag top-right then bottom-left corner handles (rect, circle); drag corner to (99999,−99999) | Only grabbed corner moves, opposite fixed; dragged corner clamped to canvas corner (1240,0) | Correct | PASS | `select-before.png` |
| TC17 | Corner-drag ellipse, triangle, line | Opposite corner/endpoint fixed in all three | Correct | PASS | `shapes-all.png` |
| TC18 | `resize(2)` on rectangle/line; `resize(0.5)` on circle | All grow/shrink around their CENTER (rect 100×80→200×160 at (50,60); line endpoints (50,75)–(250,175)) | Correct | PASS | Console output |
| TC19 | Drag-draw circle/rectangle/line ending far outside the canvas | Circle radius capped at 310 (diameter = canvas height) and shifted inside; rect/line clamped to the full canvas, nothing outside | Correct | PASS | Console output |
| TC20 | Thin vertical line: probe 12px/20px away; grab near top endpoint; pull it up | 12px hits (line tolerance 15px), 20px misses; endpoint grab returns TOP_LEFT; pulling moves that end to y=20, other end fixed at 570 | Correct | PASS | Console output |

### Evaluation (graceful handling + resource cleanup)

The program is designed so that the failure modes named in the scenario — wrong input, empty selection, damaged file — become **status-bar messages, never crashes**. Invalid sizes/factors raise `InvalidShapeException` at the model boundary (constructors and `validateFactor`), missing selection raises `ShapeNotSelectedException` before any operation touches a null shape, and a damaged save line is reported with its line number (status bar + console `getMessage()`/`getCause()`) while the rest of the file still loads. Every mouse handler follows the same `try/catch/finally` shape, and the `finally` block **always** resets the cursor and redraws, so the UI recovers its normal state even after an error.

Resource cleanup is handled by **try-with-resources** (`PrintWriter` on save, `BufferedReader` on open) rather than manual `close()` calls: the stream is closed automatically when the block exits, including when `toFileLine()` or parsing throws midway — the exact failure in Q8. The `finally` blocks are reserved for non-resource cleanup (cursor + redraw), which is the correct division: try-with-resources for resources, `finally` for state that must be restored on every path.

Resizable-specific evaluation: factor-based resizing (toolbar Resize button or Enter in the Factor field) is anchored at the shape's **center for every shape type** — rectangle and line included — so the button, the typed factor and drag-resizing all grow/shrink the shape in the same place (TC18); clicking a shape with the Resize tool only selects it and never resizes by itself. The Resize tool drag computes each step's factor from the mouse distance ratio and **clamps it into the valid [0.1, 10.0] range** before calling `resize(...)`; if a step would shrink the shape below the 2 px floor, the caught `InvalidShapeException` is shown in the status bar but the drag itself is *not* cancelled and the mouse distance keeps being tracked, so dragging outward again grows the shape immediately instead of freezing. `validateFactor` also rejects `NaN`/`Infinity` explicitly — comparisons with `NaN` are all false, so without that check a `NaN` factor would silently corrupt a shape's size to `NaN`. A related lesson from testing: the selection box is drawn with a **solid** stroke, not dashed, because JavaFX's dashed-stroke renderer (`Dasher`) crashes with `ArrayIndexOutOfBoundsException` on extreme geometry (reproduced with a 10¹⁵ px dashed rectangle) and freezes the render thread; no dashed stroke is used anywhere in the application. Thin lines (whose corner handles overlap on a zero-width bounding box) additionally accept direct endpoint grabs within 12px of either end, and a 15px hit tolerance in `LineShape.contains`, so a 2px student-drawn line stays selectable and resizable (TC20). Corner handles on a selected shape additionally resize in anchored fashion — only the grabbed corner (and its two edges) follow the mouse while the opposite corner stays fixed, in both the Select and Resize tools, with the dragged corner clamped inside the canvas (TC16–TC17). All size-changing operations also keep shapes inside the 1240×620 drawing area: drag coordinates are clamped to the canvas, `moveBy`/`resize`/drag-sizing shift the shape back inside if it crosses an edge, and a resize whose result would be larger than the canvas itself is rejected with a status message instead of drawing outside the canvas (TC15); drag-drawn circles additionally cap the radius at half the canvas height so the diameter always fits (TC19). Finally, selection uses the exact `contains(...)` test required by 1.4, so very small shapes (a few pixels) are genuinely hard to click — an accepted trade-off to stay literal to the specification, worth discussing live.

---

## Appendix A — UML class diagram (text form)

```text
                         ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐
                         │   Movable    │  │  Resizable   │  │  Colorable   │  │  Selectable  │
                         │  <<interface>>│  │  <<interface>>│  │  <<interface>>│  │  <<interface>>│
                         └──────▲───────┘  └──────▲───────┘  └──────▲───────┘  └──────▲───────┘
                                │                 │                 │                 │
                                └─────────────────┴────────┬────────┴─────────────────┘
                                                           │ implements
                                                    ┌──────┴───────┐
                                                    │     Shape    │  <<abstract>>
                                                    │ #id #x #y    │
                                                    │ #fillColor   │
                                                    │ #strokeColor │
                                                    │ #strokeWidth │
                                                    │ #selected    │
                                                    ├──────────────┤
                                                    │ +moveBy      │
                                                    │ +setFill     │
                                                    │ +setStroke   │
                                                    │ +toString    │
                                                    ├──────────────┤
                                                    │ +draw*       │
                                                    │ +contains*   │
                                                    │ +resize*     │
                                                    │ +resizeFromCorner* │
                                                    │ +setBoundsFromDrag* │
                                                    │ +area*       │
                                                    │ +getType*    │
                                                    │ +toFileLine* │
                                                    └──────┬───────┘
              ┌───────────────┬───────────────┬────────────┼───────────┬────────────────┐
        CircleShape   RectangleShape   LineShape   TriangleShape   EllipseShape
          (extends Shape — five concrete subclasses; EllipseShape is the D3 fifth shape)

  TextLabel ──implements──> Movable, Colorable        (non-shape class, P6)
  Layer<T extends Shape> ──stores──> ArrayList<T>      (generic class, M3)
  Drawing ──has──> ArrayList<Shape> (z-order)          (add/remove/clear/getSelected/findShapeAt)
  ShapeType (enum: CIRCLE, RECTANGLE, LINE, TRIANGLE, ELLIPSE)
      - label, constructor, getLabel(), create(x,y), fromFileParts(parts)
  Tool (enum: DRAW, SELECT, MOVE, RESIZE, RECOLOR) — toolbar buttons via values() loop
  ResizeCorner (enum, bonus): TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT

  Exceptions:
  Throwable
   ├─ Exception (checked)
   │   ├─ InvalidShapeException        (size <= 0 / factor outside 0.1-10)
   │   └─ DrawingFileException(msg) / DrawingFileException(msg, cause)
   └─ RuntimeException (unchecked)
       └─ ShapeNotSelectedException    (operation with nothing selected)
```

## Appendix B — Scope note

This submission implements the requirements in sections 1.1–1.9 of the brief (plus the safety guards evaluated in D4: finite-factor rejection, the non-cancelling Resize-tool drag, and canvas-bounds clamping). One deliberate bonus is retained at the author's request and is **not** used as criteria evidence: anchored corner-handle resizing (`ResizeCorner` / `resizeFromCorner(...)`) in the Select and Resize tools. All other experimental painter features (freehand, eraser, undo/redo, duplicate, PNG export, keyboard shortcuts) were removed before submission.
