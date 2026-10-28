package ru.mirea.accesscontrol.fx;

import javafx.scene.Parent;
import javafx.scene.Scene;

public final class Styles {

    private static final String APP = resource("/css/app.css");

    private Styles() {
    }

    public static void apply(Scene scene) {
        if (!scene.getStylesheets().contains(APP)) {
            scene.getStylesheets().add(APP);
        }
    }

    public static void apply(Parent root) {
        if (!root.getStylesheets().contains(APP)) {
            root.getStylesheets().add(APP);
        }
    }

    private static String resource(String path) {
        var url = Styles.class.getResource(path);
        if (url == null) {
            throw new IllegalStateException("Не найден ресурс " + path);
        }
        return url.toExternalForm();
    }
}
