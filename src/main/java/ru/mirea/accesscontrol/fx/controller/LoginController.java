package ru.mirea.accesscontrol.fx.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import ru.mirea.accesscontrol.fx.AppContext;
import ru.mirea.accesscontrol.fx.Session;
import ru.mirea.accesscontrol.model.AppUser;
import ru.mirea.accesscontrol.model.Role;
import ru.mirea.accesscontrol.service.RoleService;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class LoginController {

    @FXML
    private ComboBox<AppUser> userBox;
    @FXML
    private Label roleHint;
    @FXML
    private Label adminsLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private Button loginButton;

    private Map<Integer, Role> roles = Map.of();
    private Consumer<Session> onLogin;

    @FXML
    private void initialize() {
        userBox.setCellFactory(list -> userCell());
        userBox.setButtonCell(userCell());
        userBox.valueProperty().addListener((obs, previous, user) -> showRoleHint(user));
        loginButton.disableProperty().bind(userBox.valueProperty().isNull());
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        roleHint.setText("");
    }

    public void init(AppContext context, Consumer<Session> onLogin) throws SQLException {
        this.onLogin = onLogin;
        Map<Integer, Role> loaded = new HashMap<>();
        for (Role role : context.roleService().findAll()) {
            loaded.put(role.getId(), role);
        }
        roles = loaded;

        List<AppUser> users = new ArrayList<>(context.userService().findAll());
        users.sort(Comparator.comparing(AppUser::getFullName));
        userBox.getItems().setAll(users);

        List<AppUser> admins = context.userService().findAdmins();
        if (admins.isEmpty()) {
            adminsLabel.getStyleClass().setAll("label", "warning-banner");
            adminsLabel.setText("В базе нет ни одного администратора, поэтому согласовывать заявки некому. "
                    + "Назначьте роль «" + RoleService.ADMIN_ROLE_NAME + "» через консольное меню "
                    + "или загрузите тестовые данные из src/database/seed.sql.");
        } else {
            List<String> names = new ArrayList<>();
            for (AppUser admin : admins) {
                names.add(admin.getShortName());
            }
            adminsLabel.setText("Согласовывать заявки могут только администраторы: " + String.join(", ", names));
        }

        if (users.isEmpty()) {
            showError("В базе нет пользователей. Загрузите тестовые данные из src/database/seed.sql.");
        }
    }

    @FXML
    private void onLogin() {
        AppUser user = userBox.getValue();
        if (user == null) {
            showError("Выберите пользователя из списка.");
            return;
        }
        onLogin.accept(new Session(user, roleName(user), isAdmin(user)));
    }

    @FXML
    private void onExit() {
        Platform.exit();
    }

    private void showRoleHint(AppUser user) {
        if (user == null) {
            roleHint.setText("");
            return;
        }
        roleHint.setText(isAdmin(user)
                ? "Администратор: рассматривает заявки, где он согласующий, видит все заявки и управляет ролями."
                : "Роль «" + roleName(user) + "»: подаёт заявки на доступ и следит за их статусом.");
    }

    private boolean isAdmin(AppUser user) {
        return RoleService.ADMIN_ROLE_NAME.equals(roleName(user));
    }

    private String roleName(AppUser user) {
        Role role = roles.get(user.getRoleId());
        return role == null ? "без роли" : role.getName();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private ListCell<AppUser> userCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(AppUser user, boolean empty) {
                super.updateItem(user, empty);
                setText(empty || user == null ? "" : user.getFullName() + " — " + roleName(user));
            }
        };
    }
}
