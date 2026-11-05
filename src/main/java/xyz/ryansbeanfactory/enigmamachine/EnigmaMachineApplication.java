package xyz.ryansbeanfactory.enigmamachine;

import javafx.application.Application;
import javafx.stage.Stage;

public class EnigmaMachineApplication extends Application {

    private static EnigmaMachineApplication instance;
    private Stage primaryStage;

    static {
        System.setProperty("file.encoding", "UTF-8");
    }

    public static EnigmaMachineApplication getInstance() {
        return instance;
    }

    public Stage getPrimaryStage() {
        return primaryStage;
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        instance = this;
        this.primaryStage = primaryStage;

        SceneManager.getInstance().showLanding();
    }
}
