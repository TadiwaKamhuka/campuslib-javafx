package com.team.campuslib;

import javafx.application.Application;

/** Plain entry point so the packaged app starts from the classpath. */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}