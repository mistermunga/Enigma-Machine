module xyz.ryansbeanfactory.enigmamachine {
    requires javafx.controls;
    requires javafx.fxml;


    opens xyz.ryansbeanfactory.enigmamachine to javafx.fxml;
    exports xyz.ryansbeanfactory.enigmamachine;
}