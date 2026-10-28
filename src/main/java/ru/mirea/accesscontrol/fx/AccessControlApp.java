package ru.mirea.accesscontrol.fx;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ru.mirea.accesscontrol.fx.controller.LoginController;
import ru.mirea.accesscontrol.fx.controller.MainController;
import ru.mirea.accesscontrol.fx.util.Alerts;

public class AccessControlApp extends Application {

    private static final String TITLE = "Система контроля доступа";

    private AppContext context;

    @Override
    public void start(Stage primaryStage) {
        try {
            context = AppContext.create();
            showLogin(null);
        } catch (Throwable error) {
            error.printStackTrace();
            Alerts.error(null, Alerts.explain(error));
        }
    }

    private void showLogin(Stage previous) {
        try {
            FXMLLoader loader = new FXMLLoader(AccessControlApp.class.getResource("/fxml/login-view.fxml"));
            Parent root = loader.load();
            LoginController controller = loader.getController();
            Stage stage = new Stage();
            controller.init(context, session -> showMain(stage, session));

            Scene scene = new Scene(root);
            Styles.apply(scene);
            stage.setTitle("Вход — " + TITLE);
            stage.setResizable(false);
            stage.setScene(scene);
            stage.show();
            if (previous != null) {
                previous.close();
            }
        } catch (Throwable error) {
            error.printStackTrace();
            Alerts.error(previous, Alerts.explain(error));
        }
    }

    private void showMain(Stage previous, Session session) {
        try {
            FXMLLoader loader = new FXMLLoader(AccessControlApp.class.getResource("/fxml/main-view.fxml"));
            Parent root = loader.load();
            MainController controller = loader.getController();
            Stage stage = new Stage();
            controller.init(context, session, () -> showLogin(stage));

            Scene scene = new Scene(root, 1180, 760);
            Styles.apply(scene);
            stage.setMinWidth(1040);
            stage.setMinHeight(660);
            stage.setTitle(TITLE + " — " + session.user().getShortName());
            stage.setScene(scene);
            stage.show();
            previous.close();
        } catch (Throwable error) {
            error.printStackTrace();
            Alerts.error(previous, Alerts.explain(error));
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
