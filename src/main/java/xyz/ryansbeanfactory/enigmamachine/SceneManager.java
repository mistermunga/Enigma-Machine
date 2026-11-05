package xyz.ryansbeanfactory.enigmamachine;

import javafx.stage.Screen;
import javafx.stage.Stage;

public class SceneManager {

    private final EnigmaMachineApplication application;
    private static SceneManager instance;

    private SceneManager() {
        application = EnigmaMachineApplication.getInstance();
    }

    private static SceneManager getInstance() {
        return instance = instance == null ?
                new SceneManager() :
                instance;
    }

    private void configureStage(Stage stage) {
        var bounds = Screen.getPrimary().getVisualBounds();

        stage.setX(bounds.getMinX());
        stage.setY(bounds.getMinY());
        stage.setWidth(bounds.getWidth());
        stage.setHeight(bounds.getHeight());

        stage.setResizable(false);
    }

    public void showLanding() {
        Stage stage = application.getPrimaryStage();
        configureStage(stage);
    }
}
