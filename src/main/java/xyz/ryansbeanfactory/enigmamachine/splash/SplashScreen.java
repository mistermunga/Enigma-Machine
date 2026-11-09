package xyz.ryansbeanfactory.enigmamachine.splash;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

@Deprecated
public class SplashScreen extends VBox {

    public SplashScreen() {
        showSplashScreen();
    }

    private void showSplashScreen() {
        Label temp = new Label("The machine is still under construction; but it launched without issues.");
        this.getChildren().add(temp);
    }
}
