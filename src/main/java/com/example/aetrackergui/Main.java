/* =============================================================================================
MAIN:
    - Starts the program (also the entry point for the .jar)
    - Separate from MaintenanceTrackerApp because a .jar can't start from a class
      that extends Application
    - main() is the only static method in the project (Java requires it)
============================================================================================= */
package com.example.aetrackergui;

import javafx.application.Application;

public class Main {
    public static void main(String[] args) {
        Application.launch(MaintenanceTrackerApp.class, args);
    }
}
