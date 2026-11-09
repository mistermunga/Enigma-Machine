package xyz.ryansbeanfactory.enigmamachine.ui.plugboard;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import xyz.ryansbeanfactory.enigmamachine.internals.EnigmaMachine;
import xyz.ryansbeanfactory.enigmamachine.internals.plugboard.Plugboard.Connection;

import java.util.Objects;

public final class PlugboardPanel extends VBox {

    public PlugboardPanel(EnigmaMachine machine) {

        Objects.requireNonNull(machine);

        setSpacing(8);

        Label status = new Label();
        status.setMinHeight(Region.USE_PREF_SIZE);

        // Created before the ListView so its list listener runs first
        // and wire colours are assigned before the cells ask for them.
        PlugboardBoard board = new PlugboardBoard(machine, status::setText);
        VBox.setVgrow(board, Priority.ALWAYS);
        board.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Button clear = new Button("Clear all");
        clear.setFocusTraversable(false);
        clear.setOnAction(event -> {
            machine.clearPlugboard();
            status.setText("");
        });

        HBox statusRow = new HBox(12, clear, status);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        ListView<Connection> list =
                new ListView<>(machine.getPlugboardConnections());
        list.setPrefHeight(110);
        list.setFocusTraversable(false);
        list.setPlaceholder(new Label("No plugs"));
        list.setCellFactory(view -> new ListCell<>() {

            @Override
            protected void updateItem(Connection connection, boolean empty) {
                super.updateItem(connection, empty);

                if (empty || connection == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                Circle swatch = new Circle(6, board.colorOf(connection));

                Label pair = new Label(
                        letter(connection.a()) + " \u2194 " + letter(connection.b())
                );

                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                Button remove = new Button("\u2715");
                remove.setFocusTraversable(false);
                remove.setOnAction(event ->
                        machine.disconnectPlugs(connection.a(), connection.b())
                );

                HBox row = new HBox(8, swatch, pair, spacer, remove);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(0, 4, 0, 4));

                setText(null);
                setGraphic(row);
            }
        });

        getChildren().addAll(new Label("Plugboard"), board, statusRow, list);
    }

    private static char letter(int contact) {
        return (char) ('A' + contact - 1);
    }
}