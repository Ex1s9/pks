package ru.mirea.accesscontrol.fx.controller;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.stage.Window;
import ru.mirea.accesscontrol.fx.AppContext;
import ru.mirea.accesscontrol.fx.Session;
import ru.mirea.accesscontrol.fx.Styles;
import ru.mirea.accesscontrol.fx.util.Alerts;
import ru.mirea.accesscontrol.model.AppUser;
import ru.mirea.accesscontrol.model.Role;
import ru.mirea.accesscontrol.service.RoleService;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class UsersController {

    @FXML
    private TableView<AppUser> userTable;
    @FXML
    private TableColumn<AppUser, String> nameColumn;
    @FXML
    private TableColumn<AppUser, String> roleColumn;
    @FXML
    private TableColumn<AppUser, String> approverColumn;
    @FXML
    private Label countLabel;
    @FXML
    private Label adminsWarning;
    @FXML
    private Button changeRoleButton;

    private AppContext context;
    private Session session;
    private final ObservableList<AppUser> users = FXCollections.observableArrayList();
    private Map<Integer, Role> roles = Map.of();

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(nameOf(cell.getValue())));
        roleColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(roleName(cell.getValue())));
        approverColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(isAdmin(cell.getValue()) ? "да" : "—"));
        userTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(AppUser user, boolean empty) {
                super.updateItem(user, empty);
                getStyleClass().remove("row-admin");
                if (!empty && user != null && isAdmin(user)) {
                    getStyleClass().add("row-admin");
                }
            }
        });
        userTable.setItems(users);
        userTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        userTable.setPlaceholder(new Label("Пользователей нет."));
        userTable.getSelectionModel().selectedItemProperty().addListener((obs, previous, user) -> updateButton(user));
        adminsWarning.setVisible(false);
        adminsWarning.setManaged(false);
    }

    public void init(AppContext context, Session session) {
        this.context = context;
        this.session = session;
        changeRoleButton.setVisible(session.admin());
        changeRoleButton.setManaged(session.admin());
        reload(-1);
    }

    public void refresh() {
        AppUser selected = userTable.getSelectionModel().getSelectedItem();
        reload(selected == null ? -1 : selected.getId());
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    @FXML
    private void onChangeRole() {
        AppUser user = userTable.getSelectionModel().getSelectedItem();
        if (user == null) {
            return;
        }
        List<Role> choices = new ArrayList<>(roles.values());
        choices.sort((a, b) -> Integer.compare(a.getId(), b.getId()));
        ChoiceDialog<Role> dialog = new ChoiceDialog<>(roles.get(user.getRoleId()), choices);
        if (window() != null) {
            dialog.initOwner(window());
        }
        dialog.setTitle("Изменение роли");
        dialog.setHeaderText(user.getFullName() + "\nСейчас: " + roleName(user));
        dialog.setContentText("Новая роль:");
        Styles.apply(dialog.getDialogPane());
        Optional<Role> picked = dialog.showAndWait();
        if (picked.isEmpty() || picked.get().getId() == user.getRoleId()) {
            return;
        }
        try {
            context.userService().changeRole(user.getId(), picked.get().getId(), session.userId());
            reload(user.getId());
        } catch (RuntimeException | SQLException e) {
            Alerts.error(window(), Alerts.explain(e));
        }
    }

    private void reload(int selectId) {
        try {
            Map<Integer, Role> loaded = new HashMap<>();
            for (Role role : context.roleService().findAll()) {
                loaded.put(role.getId(), role);
            }
            roles = loaded;
            users.setAll(context.userService().findAll());
            long admins = users.stream().filter(this::isAdmin).count();
            countLabel.setText("Всего: " + users.size() + ", из них администраторов: " + admins);
            boolean noAdmins = admins == 0;
            adminsWarning.setText("Нет ни одного администратора — согласовывать заявки некому. "
                    + "Назначьте роль «" + RoleService.ADMIN_ROLE_NAME + "» через консольное меню "
                    + "или загрузите тестовые данные из src/database/seed.sql.");
            adminsWarning.setVisible(noAdmins);
            adminsWarning.setManaged(noAdmins);
            userTable.refresh();
            userTable.getSelectionModel().clearSelection();
            for (AppUser user : users) {
                if (user.getId() == selectId) {
                    userTable.getSelectionModel().select(user);
                }
            }
            updateButton(userTable.getSelectionModel().getSelectedItem());
        } catch (RuntimeException | SQLException e) {
            Alerts.error(window(), Alerts.explain(e));
        }
    }

    private void updateButton(AppUser user) {
        boolean disabled = user == null || session == null || user.getId() == session.userId();
        changeRoleButton.setDisable(disabled);
        changeRoleButton.setText(user != null && session != null && user.getId() == session.userId()
                ? "Свою роль изменить нельзя"
                : "Изменить роль");
    }

    private String nameOf(AppUser user) {
        return session != null && user.getId() == session.userId() ? user.getFullName() + " (вы)" : user.getFullName();
    }

    private boolean isAdmin(AppUser user) {
        return RoleService.ADMIN_ROLE_NAME.equals(roleName(user));
    }

    private String roleName(AppUser user) {
        Role role = roles.get(user.getRoleId());
        return role == null ? "роль не найдена" : role.getName();
    }

    private Window window() {
        return userTable.getScene() == null ? null : userTable.getScene().getWindow();
    }
}
