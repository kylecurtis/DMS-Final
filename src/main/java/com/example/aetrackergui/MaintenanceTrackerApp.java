/* =============================================================================================
MAINTENANCE TRACKER APP:
    - Creates the EquipmentManager and the main window, then shows the window
    - Started by Main.java
============================================================================================= */
package com.example.aetrackergui;

import javafx.application.Application;
import javafx.stage.Stage;

public class MaintenanceTrackerApp extends Application {

    // Private
    // =========================================================================================
    private final EquipmentManager manager = new EquipmentManager();

    // Public
    // =========================================================================================

    // Called by JavaFX when the program opens (JavaFX requires void)
    @Override
    public void start(Stage stage) {
        MainWindow window = new MainWindow(manager, stage);

        stage.setTitle("Aerospace Equipment Maintenance Tracker");
        stage.setScene(window.buildScene());
        stage.setMinWidth(900);
        stage.setMinHeight(500);
        stage.show();
    }
}
