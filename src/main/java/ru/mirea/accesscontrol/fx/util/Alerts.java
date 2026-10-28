package ru.mirea.accesscontrol.fx.util;

import javafx.event.ActionEvent;
import javafx.fxml.LoadException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;
import ru.mirea.accesscontrol.fx.StatusText;
import ru.mirea.accesscontrol.fx.Styles;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

public final class Alerts {

    private static final int DEFAULT_ACCESS_DAYS = 90;

    private Alerts() {
    }

    public static void error(Window owner, String message) {
        show(owner, Alert.AlertType.ERROR, "Ошибка", null, message);
    }

    public static void info(Window owner, String title, String message) {
        show(owner, Alert.AlertType.INFORMATION, title, null, message);
    }

    public static boolean confirmDelete(Window owner, String message) {
        return confirm(owner, "Удаление заявки", message, "Удалить");
    }

    public static boolean confirm(Window owner, String header, String message, String actionLabel) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle("Подтверждение");
        alert.setHeaderText(header);
        alert.setContentText(message);
        ButtonType action = new ButtonType(actionLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Назад", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(action, cancel);
        Styles.apply(alert.getDialogPane());
        return alert.showAndWait().orElse(cancel) == action;
    }

    public static Optional<Approval> askApproval(Window owner, String summary) {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("Согласование заявки");
        dialog.setHeaderText(summary);

        DatePicker datePicker = new DatePicker(LocalDate.now().plusDays(DEFAULT_ACCESS_DAYS));
        datePicker.setConverter(Dates.converter());
        datePicker.setPromptText("ДД.ММ.ГГГГ");
        datePicker.setMaxWidth(Double.MAX_VALUE);
        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isBefore(LocalDate.now()));
            }
        });
        CheckBox unlimited = new CheckBox("Бессрочный доступ");
        datePicker.disableProperty().bind(unlimited.selectedProperty());

        Label error = new Label();
        error.getStyleClass().add("error-banner");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);

        Label hint = new Label("После согласования заявитель сразу получит доступ во все зоны из заявки.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        VBox content = new VBox(8, hint, new Label("Доступ действует до"), datePicker, unlimited, error);
        content.setPrefWidth(420);
        dialog.getDialogPane().setContent(content);

        ButtonType approve = new ButtonType("Согласовать", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Назад", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(approve, cancel);
        Styles.apply(dialog.getDialogPane());

        dialog.getDialogPane().lookupButton(approve).addEventFilter(ActionEvent.ACTION, event -> {
            if (unlimited.isSelected()) {
                return;
            }
            LocalDate date = parseTyped(datePicker);
            String problem = date == null
                    ? "Укажите дату в формате ДД.ММ.ГГГГ или отметьте «Бессрочный доступ»."
                    : date.isBefore(LocalDate.now()) ? "Дата уже прошла. Выберите сегодняшнюю или более позднюю." : null;
            if (problem != null) {
                error.setText(problem);
                error.setVisible(true);
                error.setManaged(true);
                dialog.getDialogPane().getScene().getWindow().sizeToScene();
                event.consume();
            }
        });

        if (dialog.showAndWait().orElse(cancel) != approve) {
            return Optional.empty();
        }
        return Optional.of(new Approval(unlimited.isSelected() ? null : parseTyped(datePicker)));
    }

    private static LocalDate parseTyped(DatePicker picker) {
        String typed = picker.getEditor().getText();
        LocalDate parsed = picker.getConverter().fromString(typed);
        return parsed != null || (typed != null && !typed.isBlank()) ? parsed : picker.getValue();
    }

    public record Approval(LocalDate expiresAt) {
    }

    public static String explain(Throwable error) {
        if (error instanceof ExceptionInInitializerError initializer && initializer.getCause() != null) {
            return explain(initializer.getCause());
        }
        if (error instanceof LoadException && error.getCause() != null) {
            return explain(error.getCause());
        }
        if (error instanceof IllegalStateException && error.getMessage() != null) {
            return error.getMessage();
        }
        if (error instanceof BusinessException || error instanceof EntityNotFoundException) {
            String translated = translate(error.getMessage());
            return translated != null ? translated : error.getMessage();
        }
        if (error instanceof SQLException) {
            return "Не удалось обратиться к базе данных. Проверьте, что PostgreSQL запущен, а в database.properties указаны верные адрес, пользователь и пароль.";
        }
        if (error.getCause() != null && error.getCause() != error) {
            return explain(error.getCause());
        }
        return "Не удалось выполнить операцию. Попробуйте ещё раз.";
    }

    private static String translate(String message) {
        if (message == null || message.isBlank()) {
            return "Операция отклонена.";
        }
        if (message.contains("Requester and recipient cannot be the same")) {
            return "Заявитель и согласующий должны быть разными людьми.";
        }
        if (message.contains("Recipient must be an administrator")) {
            return "Согласующим может быть только пользователь с ролью «Администратор».";
        }
        if (message.contains("At least one zone is required")) {
            return "Выберите хотя бы одну зону.";
        }
        if (message.contains("Only the requester can cancel")) {
            return "Отменить заявку может только её автор.";
        }
        if (message.contains("Only the assigned approver")) {
            return "Взять в работу, согласовать или отклонить заявку может только согласующий, указанный в ней.";
        }
        if (message.contains("Only an administrator can process")) {
            return "Обрабатывать заявки могут только администраторы.";
        }
        if (message.contains("Only the requester or an administrator can delete")) {
            return "Удалить заявку может только её автор или администратор.";
        }
        if (message.contains("Only an administrator can change roles")) {
            return "Менять роли пользователей может только администратор.";
        }
        if (message.contains("cannot change their own role")) {
            return "Свою роль изменить нельзя. Попросите другого администратора.";
        }
        if (message.contains("User already has this role")) {
            return "У пользователя уже эта роль.";
        }
        if (message.contains("open requests to approve")) {
            return "У пользователя остались незавершённые заявки, где он согласующий. "
                    + "Сначала их нужно согласовать или отклонить.";
        }
        if (message.contains("Expires at date is in the past")) {
            return "Дата окончания доступа уже прошла. Выберите сегодняшнюю или более позднюю дату.";
        }
        if (message.contains("Active access already exists")) {
            return "У пользователя уже есть действующий доступ в эту зону.";
        }
        if (message.contains("Access can be granted only for an approved request")) {
            return "Доступ выдаётся только по согласованной заявке.";
        }
        if (message.contains("cannot be deleted") && message.contains("status")) {
            return "Эту заявку удалить нельзя. Удаляются только заявки со статусом «Новая», «Отклонена» или «Отменена».";
        }
        if (message.contains("already has issued access")) {
            return "У заявки уже есть выданный доступ, поэтому её нельзя удалить.";
        }
        if (message.startsWith("Cannot change request status from ")) {
            String rest = message.substring("Cannot change request status from ".length());
            String[] parts = rest.split(" to ");
            if (parts.length == 2) {
                return "Нельзя изменить статус с «" + StatusText.ofName(parts[0])
                        + "» на «" + StatusText.ofName(parts[1]) + "». Возможно, заявку уже обработали — обновите список.";
            }
        }
        if (message.startsWith("Request status is already ")) {
            String status = message.substring("Request status is already ".length());
            return "Статус уже «" + StatusText.ofName(status) + "». Обновите список.";
        }
        if (message.contains("not found")) {
            return "Запись не найдена. Обновите список и попробуйте снова.";
        }
        return null;
    }

    private static void show(Window owner, Alert.AlertType type, String title, String header, String message) {
        Alert alert = new Alert(type);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        Styles.apply(alert.getDialogPane());
        alert.showAndWait();
    }
}
