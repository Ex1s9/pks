package ru.mirea.accesscontrol.fx.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import ru.mirea.accesscontrol.fx.AppContext;
import ru.mirea.accesscontrol.fx.Session;

public class MainController {

    @FXML
    private Label userNameLabel;
    @FXML
    private Label roleBadge;
    @FXML
    private Label roleHintLabel;
    @FXML
    private TabPane tabs;
    @FXML
    private Tab requestsTab;
    @FXML
    private Tab usersTab;
    @FXML
    private Tab zonesTab;
    @FXML
    private RequestsController requestsController;
    @FXML
    private UsersController usersController;
    @FXML
    private ZonesController zonesController;

    private Runnable onLogout;

    public void init(AppContext context, Session session, Runnable onLogout) {
        this.onLogout = onLogout;
        userNameLabel.setText(session.user().getFullName());
        roleBadge.setText(session.roleName());
        if (session.admin()) {
            roleBadge.getStyleClass().add("role-badge-admin");
            roleHintLabel.setText("Вы администратор. Заявки, где вы указаны согласующим, подсвечены: "
                    + "возьмите их в работу, затем согласуйте или отклоните. "
                    + "При согласовании доступ в зоны выдаётся автоматически. "
                    + "На вкладке «Пользователи» можно менять роли.");
        } else {
            roleHintLabel.setText("Здесь можно подать заявку на доступ в зону и следить за её статусом. "
                    + "Заявку рассматривает администратор, которого вы выберете согласующим. "
                    + "Пока заявку не согласовали, её можно отменить.");
        }

        requestsController.init(context, session);
        usersController.init(context, session);
        zonesController.init(context, session);

        tabs.getSelectionModel().selectedItemProperty().addListener((obs, previous, tab) -> {
            if (tab == requestsTab) {
                requestsController.refresh();
            } else if (tab == usersTab) {
                usersController.refresh();
            } else if (tab == zonesTab) {
                zonesController.refresh();
            }
        });
    }

    @FXML
    private void onLogout() {
        onLogout.run();
    }
}
