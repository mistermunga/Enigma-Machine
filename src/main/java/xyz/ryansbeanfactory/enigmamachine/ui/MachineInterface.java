package xyz.ryansbeanfactory.enigmamachine.ui;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.value.ObservableStringValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import xyz.ryansbeanfactory.enigmamachine.internals.EnigmaMachine;
import xyz.ryansbeanfactory.enigmamachine.ui.keyboard.InputKeyboard;
import xyz.ryansbeanfactory.enigmamachine.ui.keyboard.OutputLightboard;
import xyz.ryansbeanfactory.enigmamachine.ui.plugboard.PlugboardPanel;

import java.util.Objects;

/**
 * Top-level view of the machine: setup (rotors, rings, plugboard),
 * transcripts, lightboard and keyboard.
 *
 * Setup controls are disabled once a message has started and are
 * re-enabled by "New message".
 */
public final class MachineInterface extends VBox {

    private static final ObservableList<Character> LETTERS =
            FXCollections.observableArrayList();

    static {
        for (char c = 'A'; c <= 'Z'; c++) {
            LETTERS.add(c);
        }
    }

    private final EnigmaMachine machine;
    private final OutputLightboard lightboard = new OutputLightboard();
    private final InputKeyboard keyboard;

    public MachineInterface(EnigmaMachine machine) {

        var styleResource = "/xyz/ryansbeanfactory/enigmamachine/styles.css";

        this.getStylesheets().add(
                Objects.requireNonNull(
                        getClass().getResource(styleResource),
                        "Could not find stylesheet: " + styleResource
                ).toExternalForm()
        );

        this.machine = Objects.requireNonNull(machine);
        this.keyboard = new InputKeyboard(machine::press);

        setSpacing(14);
        setPadding(new Insets(16));

        BooleanBinding messageStarted =
                machine.keystrokeCountProperty().greaterThan(0);

        HBox setup = new HBox(32, buildRotorPanel(), new PlugboardPanel(machine));
        setup.setAlignment(Pos.TOP_CENTER);
        setup.disableProperty().bind(messageStarted);

        Label lockedNote = new Label(
                "Setup is locked while a message is in progress. "
                        + "Use \"New message\" to change it."
        );
        lockedNote.visibleProperty().bind(messageStarted);
        lockedNote.managedProperty().bind(messageStarted);

        HBox transcripts = new HBox(
                12,
                buildTranscript("Input", machine.inputTextProperty()),
                buildTranscript("Output", machine.outputTextProperty())
        );

        getChildren().addAll(
                setup,
                lockedNote,
                transcripts,
                buildControls(),
                lightboard,
                keyboard
        );

        setup.getChildren().forEach(n -> n.getStyleClass().add("island"));
        transcripts.getChildren().forEach(n -> n.getStyleClass().add("island"));
        lightboard.getStyleClass().add("island");
        keyboard.getStyleClass().add("island");
        lightboard.setMaxWidth(460);
        keyboard.setMaxWidth(460);

        // Lamp follows keystrokes. lastKeystroke fires on every press,
        // including repeats of the same lamp, and is null after a clear.
        machine.lastKeystrokeProperty().addListener((obs, old, keystroke) -> {
            if (keystroke == null) {
                lightboard.clear();
            } else {
                lightboard.showSignal(keystroke.output());
            }
        });
    }

    // ------------------------------------------------------------------
    // Rotors
    // ------------------------------------------------------------------

    private Node buildRotorPanel() {

        HBox columns = new HBox(
                18,
                rotorColumn("I", 0,
                        machine.leftWindowLetterProperty(),
                        machine.leftRingProperty()),
                rotorColumn("II", 1,
                        machine.middleWindowLetterProperty(),
                        machine.middleRingProperty()),
                rotorColumn("III", 2,
                        machine.rightWindowLetterProperty(),
                        machine.rightRingProperty())
        );
        columns.setAlignment(Pos.CENTER);

        VBox panel = new VBox(8, new Label("Rotors"), columns);
        panel.setAlignment(Pos.TOP_CENTER);
        return panel;
    }

    private Node rotorColumn(
            String name,
            int index,
            ObservableStringValue windowLetter,
            ReadOnlyIntegerProperty ring
    ) {

        Button up = new Button("\u25B2");
        up.setFocusTraversable(false);
        up.setOnAction(event -> turn(index, 1));

        Label window = new Label();
        window.textProperty().bind(windowLetter);
        window.getStyleClass().add("enigma-window");
        window.setStyle(
                "-fx-font-family: monospace;"
                        + "-fx-font-size: 32px;"
                        + "-fx-font-weight: bold;"
        );

        Button down = new Button("\u25BC");
        down.setFocusTraversable(false);
        down.setOnAction(event -> turn(index, -1));

        ComboBox<Character> ringBox = new ComboBox<>(LETTERS);
        ringBox.setFocusTraversable(false);
        ringBox.setValue(contactToLetter(ring.get()));

        // Property -> combo. The combo's action then calls the machine
        // with an unchanged value, which does not fire anything further.
        ring.addListener((obs, old, value) ->
                ringBox.setValue(contactToLetter(value.intValue()))
        );

        // Combo -> machine.
        ringBox.setOnAction(event -> {
            Character selected = ringBox.getValue();
            if (selected != null) {
                setRing(index, selected - 'A' + 1);
            }
        });

        VBox column = new VBox(
                4,
                new Label(name),
                up,
                window,
                down,
                new Label("Ring"),
                ringBox
        );
        column.setAlignment(Pos.CENTER);
        return column;
    }

    /** Moves one rotor and makes the new orientation the starting one. */
    private void turn(int rotor, int delta) {
        int[] positions = machine.getWindowPositions();
        positions[rotor] = Math.floorMod(positions[rotor] - 1 + delta, 26) + 1;
        machine.setStartingPositions(
                positions[0], positions[1], positions[2]
        );
    }

    private void setRing(int rotor, int value) {
        int[] rings = machine.getRingSettings();
        rings[rotor] = value;
        machine.setRingSettings(rings[0], rings[1], rings[2]);
    }

    // ------------------------------------------------------------------
    // Transcripts and controls
    // ------------------------------------------------------------------

    private Node buildTranscript(String title, ReadOnlyStringProperty source) {

        Label text = new Label();
        text.setWrapText(true);
        text.setStyle("-fx-font-family: monospace; -fx-font-size: 16px;");
        text.textProperty().bind(
                Bindings.createStringBinding(
                        () -> groupsOfFive(source.get()),
                        source
                )
        );

        ScrollPane scroll = new ScrollPane(text);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(80);
        scroll.setFocusTraversable(false);

        // Keep the newest letters visible.
        text.textProperty().addListener((obs, old, value) ->
                Platform.runLater(() -> scroll.setVvalue(1.0))
        );

        VBox box = new VBox(4, new Label(title), scroll);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private Node buildControls() {

        Button newMessage = new Button("New message");
        newMessage.setFocusTraversable(false);
        newMessage.setOnAction(event -> machine.resetMessage());

        Button copyOutput = new Button("Copy output");
        copyOutput.setFocusTraversable(false);
        copyOutput.setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(machine.outputTextProperty().get());
            Clipboard.getSystemClipboard().setContent(content);
        });

        HBox controls = new HBox(8, newMessage, copyOutput);
        controls.setAlignment(Pos.CENTER);
        return controls;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static String groupsOfFive(String text) {

        StringBuilder grouped =
                new StringBuilder(text.length() + text.length() / 5);

        for (int i = 0; i < text.length(); i++) {
            if (i > 0 && i % 5 == 0) {
                grouped.append(' ');
            }
            grouped.append(text.charAt(i));
        }

        return grouped.toString();
    }

    private static char contactToLetter(int contact) {
        return (char) ('A' + contact - 1);
    }
}