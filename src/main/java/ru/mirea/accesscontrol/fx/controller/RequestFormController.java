package ru.mirea.accesscontrol.fx.controller;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.stage.Stage;
import javafx.stage.Window;
import ru.mirea.accesscontrol.fx.AppContext;
import ru.mirea.accesscontrol.fx.Session;
import ru.mirea.accesscontrol.fx.util.Alerts;
import ru.mirea.accesscontrol.fx.util.Dates;
import ru.mirea.accesscontrol.model.Access;
import ru.mirea.accesscontrol.model.AppUser;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.model.Zone;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RequestFormController {

    @FXML
    private Label errorLabel;
    @FXML
    private ComboBox<AppUser> requesterBox;
    @FXML
    private Label requesterHint;
    @FXML
    private ComboBox<AppUser> recipientBox;
    @FXML
    private Label recipientHint;
    @FXML
    private ListView<Zone> zoneList;
    @FXML
    private Label zonesHint;
    @FXML
    private Button saveButton;

    private AppContext context;
    private Request savedRequest;
    private List<AppUser> admins = List.of();
    private final Map<Integer, BooleanProperty> zoneSelected = new HashMap<>();
    private Map<Integer, Access> activeByZone = Map.of();

    @FXML
    private void initialize() {
        requesterBox.setCellFactory(list -> userCell());
        requesterBox.setButtonCell(userCell());
        recipientBox.setCellFactory(list -> userCell());
        recipientBox.setButtonCell(userCell());
        requesterBox.valueProperty().addListener((obs, previous, user) -> onRequesterChanged());
        hideError();
    }

    public boolean prepare(AppContext context, Session session, Window owner) throws SQLException {
        this.context = context;
        List<Zone> zones = context.zoneService().findAll();
        admins = context.userService().findAdmins();
        if (zones.isEmpty()) {
            Alerts.error(owner, "В базе нет ни одной зоны, поэтому заявку подать нельзя.");
            return false;
        }
        if (admins.isEmpty()) {
            Alerts.error(owner, "В системе нет ни одного администратора, поэтому согласовать заявку некому. "
                    + "Назначьте роль «Администратор» хотя бы одному пользователю.");
            return false;
        }

        showZones(zones);
        if (session.admin()) {
            List<AppUser> users = new ArrayList<>(context.userService().findAll());
            users.sort(Comparator.comparing(AppUser::getFullName));
            requesterBox.getItems().setAll(users);
            requesterHint.setText("Как администратор вы можете подать заявку от имени любого пользователя.");
        } else {
            requesterBox.getItems().setAll(session.user());
            requesterBox.setDisable(true);
            requesterHint.setText("Заявку можно подать только от своего имени.");
        }
        for (AppUser user : requesterBox.getItems()) {
            if (user.getId() == session.userId()) {
                requesterBox.setValue(user);
            }
        }
        return true;
    }

    public Request getSavedRequest() {
        return savedRequest;
    }

    @FXML
    private void onSave() {
        clearMarks();
        String validationError = validate();
        if (validationError != null) {
            showError(validationError);
            return;
        }
        try {
            savedRequest = context.requestService().create(
                    new Request(0, RequestStatus.NEW, recipientBox.getValue().getId(), requesterBox.getValue().getId()),
                    selectedZoneIds()
            );
            close();
        } catch (RuntimeException | SQLException e) {
            showError(Alerts.explain(e));
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void onRequesterChanged() {
        AppUser requester = requesterBox.getValue();
        refreshRecipients(requester);
        refreshActiveAccess(requester);
    }

    private void refreshRecipients(AppUser requester) {
        AppUser previous = recipientBox.getValue();
        List<AppUser> candidates = new ArrayList<>();
        for (AppUser admin : admins) {
            if (requester == null || admin.getId() != requester.getId()) {
                candidates.add(admin);
            }
        }
        recipientBox.getItems().setAll(candidates);
        recipientBox.setValue(null);
        for (AppUser candidate : candidates) {
            if (previous != null && candidate.getId() == previous.getId()) {
                recipientBox.setValue(candidate);
            }
        }
        if (recipientBox.getValue() == null && candidates.size() == 1) {
            recipientBox.setValue(candidates.getFirst());
        }

        if (candidates.isEmpty()) {
            recipientHint.setText("Нет другого администратора, который мог бы согласовать эту заявку: "
                    + "свою заявку администратор согласовать не может.");
        } else {
            recipientHint.setText("В списке только администраторы — только они могут согласовывать заявки.");
        }
        recipientBox.setDisable(candidates.isEmpty());
        saveButton.setDisable(candidates.isEmpty());
    }

    private void refreshActiveAccess(AppUser requester) {
        Map<Integer, Access> active = new HashMap<>();
        if (requester != null) {
            try {
                for (Access access : context.accessService().findByUserId(requester.getId())) {
                    if (!access.isActive()) {
                        continue;
                    }
                    Access known = active.get(access.getZoneId());
                    if (known == null || lastsLonger(access, known)) {
                        active.put(access.getZoneId(), access);
                    }
                }
            } catch (RuntimeException | SQLException e) {
                showError("Не удалось загрузить текущие доступы заявителя: " + Alerts.explain(e));
            }
        }
        activeByZone = active;
        zonesHint.setText(active.isEmpty()
                ? "Отметьте одну или несколько зон."
                : "Отметьте одну или несколько зон. В зоны с пометкой «доступ уже есть» заявку подавать не нужно.");
        zoneList.refresh();
    }

    private static boolean lastsLonger(Access candidate, Access known) {
        if (known.getExpiresAt() == null) {
            return false;
        }
        return candidate.getExpiresAt() == null || candidate.getExpiresAt().isAfter(known.getExpiresAt());
    }

    private String validate() {
        boolean requesterMissing = requesterBox.getValue() == null;
        boolean recipientMissing = recipientBox.getValue() == null;
        List<Integer> zoneIds = selectedZoneIds();
        mark(requesterBox, requesterMissing);
        mark(recipientBox, recipientMissing);
        mark(zoneList, zoneIds.isEmpty());
        if (requesterMissing) {
            return "Выберите заявителя — человека, которому нужен доступ.";
        }
        if (recipientMissing) {
            return "Выберите согласующего — администратора, который рассмотрит заявку.";
        }
        if (requesterBox.getValue().getId() == recipientBox.getValue().getId()) {
            mark(requesterBox, true);
            mark(recipientBox, true);
            return "Заявитель и согласующий должны быть разными людьми.";
        }
        if (zoneIds.isEmpty()) {
            return "Отметьте хотя бы одну зону.";
        }
        if (activeByZone.keySet().containsAll(zoneIds)) {
            mark(zoneList, true);
            return "У заявителя уже есть действующий доступ во все отмеченные зоны. Выберите другие зоны.";
        }
        return null;
    }

    private void showZones(List<Zone> zones) {
        zoneSelected.clear();
        for (Zone zone : zones) {
            zoneSelected.put(zone.getId(), new SimpleBooleanProperty(false));
        }
        zoneList.setCellFactory(list -> new CheckBoxListCell<>(zone -> zoneSelected.get(zone.getId())) {
            @Override
            public void updateItem(Zone zone, boolean empty) {
                super.updateItem(zone, empty);
                if (empty || zone == null) {
                    setText(null);
                    return;
                }
                String text = zone.getName() + " (" + zone.getType() + ")";
                Access active = activeByZone.get(zone.getId());
                if (active != null) {
                    text += " — доступ уже есть, " + Dates.until(active.getExpiresAt());
                }
                setText(text);
            }
        });
        zoneList.getItems().setAll(zones);
    }

    private List<Integer> selectedZoneIds() {
        List<Integer> zoneIds = new ArrayList<>();
        for (Zone zone : zoneList.getItems()) {
            BooleanProperty selected = zoneSelected.get(zone.getId());
            if (selected != null && selected.get()) {
                zoneIds.add(zone.getId());
            }
        }
        return zoneIds;
    }

    private ListCell<AppUser> userCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(AppUser user, boolean empty) {
                super.updateItem(user, empty);
                setText(empty || user == null ? "" : user.getFullName());
            }
        };
    }

    private void mark(Control control, boolean invalid) {
        if (invalid) {
            if (!control.getStyleClass().contains("field-error")) {
                control.getStyleClass().add("field-error");
            }
        } else {
            control.getStyleClass().remove("field-error");
        }
    }

    private void clearMarks() {
        mark(requesterBox, false);
        mark(recipientBox, false);
        mark(zoneList, false);
        hideError();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        if (errorLabel.getScene() != null) {
            errorLabel.getScene().getWindow().sizeToScene();
        }
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private void close() {
        ((Stage) saveButton.getScene().getWindow()).close();
    }
}
