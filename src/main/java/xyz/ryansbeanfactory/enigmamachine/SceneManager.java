package xyz.ryansbeanfactory.enigmamachine;

import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import xyz.ryansbeanfactory.enigmamachine.internals.EnigmaMachine;
import xyz.ryansbeanfactory.enigmamachine.splash.SplashScreen;
import xyz.ryansbeanfactory.enigmamachine.ui.MachineInterface;

public class SceneManager {

    private final EnigmaMachineApplication application;
    private static SceneManager instance;

    private SceneManager() {
        application = EnigmaMachineApplication.getInstance();
    }

    public static SceneManager getInstance() {
        return instance = instance == null ?
                new SceneManager() :
                instance;
    }

    private void configureStage(Stage stage) {
        stage.setMaximized(true);
        stage.setResizable(false);
    }

    public void showLanding() {
        Stage stage = application.getPrimaryStage();
        configureStage(stage);

        SplashScreen splash = new SplashScreen();
        Scene scene = new Scene(splash);

        stage.setScene(scene);
        stage.show();
    }

    public void showMachine() {
        Stage stage = application.getPrimaryStage();
        configureStage(stage);

        MachineInterface machine = new MachineInterface(new EnigmaMachine());
        Scene scene = new Scene(machine);
        stage.setScene(scene);
        stage.show();
    }
}
