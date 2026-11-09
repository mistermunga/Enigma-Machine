package xyz.ryansbeanfactory.enigmamachine.ui.plugboard;

import javafx.collections.ListChangeListener;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import xyz.ryansbeanfactory.enigmamachine.internals.EnigmaMachine;
import xyz.ryansbeanfactory.enigmamachine.internals.plugboard.Plugboard.Connection;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Sockets laid out like the keyboard. Drag from a free socket to another
 * free socket to wire them. Click a plugged socket to remove its wire.
 * Wires mirror EnigmaMachine's plugboard list; this class never holds
 * wiring state of its own.
 */
final class PlugboardBoard extends Pane {

    private static final String[] ROWS = {
            "QWERTZUIO",
            "ASDFGHJK",
            "PYXCVBNML"
    };

    // One colour per possible connection (10).
    private static final Color[] PALETTE = {
            Color.web("#e74c3c"), Color.web("#3498db"),
            Color.web("#2ecc71"), Color.web("#f1c40f"),
            Color.web("#9b59b6"), Color.web("#e67e22"),
            Color.web("#1abc9c"), Color.web("#ec407a"),
            Color.web("#8d6e63"), Color.web("#b0bec5")
    };

    private static final PseudoClass PLUGGED =
            PseudoClass.getPseudoClass("plugged");
    private static final PseudoClass PENDING =
            PseudoClass.getPseudoClass("pending");

    private final EnigmaMachine machine;
    private final Consumer<String> status;

    private final Socket[] sockets = new Socket[27];
    private final Map<Connection, Wire> wires = new HashMap<>();
    private final Map<Connection, Color> colors = new HashMap<>();

    private final Group wireLayer = new Group();
    private final Line preview = new Line();

    private double socketDiameter;

    // Gesture state. 0 = none.
    private int dragFrom;
    private int pendingRemove;

    PlugboardBoard(EnigmaMachine machine, Consumer<String> status) {

        this.machine = Objects.requireNonNull(machine);
        this.status = Objects.requireNonNull(status);

        getStyleClass().add("enigma-plugboard");
        setPrefSize(576, 216);
        setMinSize(360, 135);

        for (int row = 0; row < ROWS.length; row++) {
            int offset = row == 1 ? 1 : 0;
            for (int i = 0; i < ROWS[row].length(); i++) {
                Socket socket = new Socket(ROWS[row].charAt(i), offset + i * 2, row);
                sockets[socket.contact] = socket;
                getChildren().add(socket);
            }
        }

        wireLayer.setMouseTransparent(true);

        preview.setMouseTransparent(true);
        preview.setVisible(false);
        preview.setStrokeLineCap(StrokeLineCap.ROUND);
        preview.setOpacity(0.7);

        // Added after the sockets so wires draw on top.
        getChildren().addAll(wireLayer, preview);

        machine.getPlugboardConnections()
                .addListener((ListChangeListener<Connection>) change -> sync());
        sync();

        addEventHandler(MouseEvent.MOUSE_PRESSED, this::onPressed);
        addEventHandler(MouseEvent.MOUSE_DRAGGED, this::onDragged);
        addEventHandler(MouseEvent.MOUSE_RELEASED, this::onReleased);
    }

    /** Colour assigned to a connection. Stable until it is removed. */
    Color colorOf(Connection connection) {
        Color color = colors.get(connection);
        if (color == null) {
            color = nextFreeColor();
            colors.put(connection, color);
        }
        return color;
    }

    // ------------------------------------------------------------------
    // Gestures
    // ------------------------------------------------------------------

    private void onPressed(MouseEvent event) {

        if (event.getButton() != MouseButton.PRIMARY) {
            return;
        }

        dragFrom = 0;
        pendingRemove = 0;

        Socket socket = socketAt(event.getX(), event.getY());

        if (socket == null) {
            return;
        }

        if (isPlugged(socket.contact)) {
            // Removal happens on release, if still over the same socket.
            pendingRemove = socket.contact;
            return;
        }

        dragFrom = socket.contact;
        socket.pseudoClassStateChanged(PENDING, true);

        preview.setStroke(nextFreeColor());
        preview.setStrokeWidth(wireWidth());
        preview.setStartX(socket.cx);
        preview.setStartY(socket.cy);
        preview.setEndX(event.getX());
        preview.setEndY(event.getY());
        preview.setVisible(true);

        status.accept("");
    }

    private void onDragged(MouseEvent event) {
        if (dragFrom != 0) {
            preview.setEndX(event.getX());
            preview.setEndY(event.getY());
        }
    }

    private void onReleased(MouseEvent event) {

        if (event.getButton() != MouseButton.PRIMARY) {
            return;
        }

        Socket target = socketAt(event.getX(), event.getY());

        if (dragFrom != 0) {

            int from = dragFrom;
            dragFrom = 0;

            sockets[from].pseudoClassStateChanged(PENDING, false);
            preview.setVisible(false);

            if (target != null && target.contact != from) {
                tryConnect(from, target.contact);
            }

        } else if (pendingRemove != 0) {

            int contact = pendingRemove;
            pendingRemove = 0;

            if (target != null && target.contact == contact) {
                machine.disconnectPlugs(
                        contact, machine.getPlugPartner(contact)
                );
                status.accept("");
            }
        }
    }

    private void tryConnect(int from, int to) {

        if (isPlugged(to)) {
            status.accept("That letter is already plugged.");
        } else if (machine.getPlugboardConnections().size()
                >= EnigmaMachine.MAX_PLUGBOARD_CONNECTIONS) {
            status.accept("Plugboard is full ("
                    + EnigmaMachine.MAX_PLUGBOARD_CONNECTIONS + ").");
        } else {
            machine.connectPlugs(from, to);
            status.accept("");
        }
    }

    // ------------------------------------------------------------------
    // Sync and layout
    // ------------------------------------------------------------------

    private void sync() {

        List<Connection> current = machine.getPlugboardConnections();

        colors.keySet().retainAll(current);
        wires.keySet().retainAll(current);

        for (Connection connection : current) {
            Color color = colorOf(connection);
            wires.computeIfAbsent(connection, key -> new Wire(color));
        }

        wireLayer.getChildren().setAll(
                wires.values().stream().map(wire -> wire.node).toList()
        );

        for (int contact = 1; contact <= 26; contact++) {
            sockets[contact].pseudoClassStateChanged(
                    PLUGGED, isPlugged(contact)
            );
        }

        requestLayout();
    }

    @Override
    protected void layoutChildren() {

        double cellW = getWidth() / 18.0;
        double cellH = getHeight() / 3.0;

        double diameter = Math.min(cellW * 2, cellH) * 0.78;

        if (diameter != socketDiameter) {
            socketDiameter = diameter;
            Font font = Font.font("monospace", FontWeight.BOLD, diameter * 0.4);
            for (int contact = 1; contact <= 26; contact++) {
                sockets[contact].setFont(font);
            }
        }

        for (int contact = 1; contact <= 26; contact++) {
            Socket socket = sockets[contact];
            socket.cx = (socket.column + 1) * cellW;
            socket.cy = (socket.row + 0.5) * cellH;
            socket.resizeRelocate(
                    socket.cx - diameter / 2,
                    socket.cy - diameter / 2,
                    diameter,
                    diameter
            );
        }

        for (Map.Entry<Connection, Wire> entry : wires.entrySet()) {
            Connection c = entry.getKey();
            entry.getValue().update(
                    sockets[c.a()], sockets[c.b()], wireWidth()
            );
        }

        if (dragFrom != 0) {
            preview.setStrokeWidth(wireWidth());
            preview.setStartX(sockets[dragFrom].cx);
            preview.setStartY(sockets[dragFrom].cy);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private boolean isPlugged(int contact) {
        return machine.getPlugPartner(contact) != contact;
    }

    private double wireWidth() {
        return Math.max(2, socketDiameter * 0.12);
    }

    private Socket socketAt(double x, double y) {

        double reach = socketDiameter / 2 * 1.2;

        for (int contact = 1; contact <= 26; contact++) {
            Socket socket = sockets[contact];
            double dx = x - socket.cx;
            double dy = y - socket.cy;
            if (dx * dx + dy * dy <= reach * reach) {
                return socket;
            }
        }

        return null;
    }

    private Color nextFreeColor() {

        Collection<Color> used = colors.values();

        for (Color color : PALETTE) {
            if (!used.contains(color)) {
                return color;
            }
        }

        return PALETTE[0];
    }

    // ------------------------------------------------------------------
    // Nodes
    // ------------------------------------------------------------------

    private static final class Socket extends Label {

        final int contact;
        final int column;
        final int row;

        double cx;
        double cy;

        Socket(char letter, int column, int row) {
            super(String.valueOf(letter));

            this.contact = letter - 'A' + 1;
            this.column = column;
            this.row = row;

            setAlignment(Pos.CENTER);
            setFocusTraversable(false);
            getStyleClass().add("enigma-socket");
            setAccessibleText("Plugboard socket " + letter);
        }
    }

    private static final class Wire {

        final Line line = new Line();
        final Circle endA = new Circle();
        final Circle endB = new Circle();
        final Group node = new Group(line, endA, endB);

        Wire(Color color) {
            line.setStroke(color);
            line.setStrokeLineCap(StrokeLineCap.ROUND);
            endA.setFill(color);
            endB.setFill(color);
        }

        void update(Socket a, Socket b, double width) {

            line.setStrokeWidth(width);
            line.setStartX(a.cx);
            line.setStartY(a.cy);
            line.setEndX(b.cx);
            line.setEndY(b.cy);

            endA.setCenterX(a.cx);
            endA.setCenterY(a.cy);
            endA.setRadius(width * 1.6);

            endB.setCenterX(b.cx);
            endB.setCenterY(b.cy);
            endB.setRadius(width * 1.6);
        }
    }
}