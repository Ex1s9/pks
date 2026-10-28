package ru.mirea.accesscontrol.fx.controller;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import ru.mirea.accesscontrol.fx.AppContext;
import ru.mirea.accesscontrol.fx.Session;
import ru.mirea.accesscontrol.fx.StatusText;
import ru.mirea.accesscontrol.fx.Styles;
import ru.mirea.accesscontrol.fx.model.RequestRow;
import ru.mirea.accesscontrol.fx.model.RequestScope;
import ru.mirea.accesscontrol.fx.model.RequestSort;
import ru.mirea.accesscontrol.fx.util.Alerts;
import ru.mirea.accesscontrol.fx.util.Dates;
import ru.mirea.accesscontrol.model.Access;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.model.Zone;
import ru.mirea.accesscontrol.service.StatisticsService;
import ru.mirea.accesscontrol.util.ExcelExporter;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RequestsController {

    private static final String NO_SELECTION =
            "Выберите заявку в таблице, чтобы увидеть подробности и доступные действия.";

    @FXML
    private Label scopeLabel;
    @FXML
    private ComboBox<RequestScope> scopeFilter;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<StatusChoice> statusFilter;
    @FXML
    private ComboBox<ZoneChoice> zoneFilter;
    @FXML
    private ComboBox<RequestSort> sortBox;
    @FXML
    private Label countLabel;
    @FXML
    private Label attentionLabel;
    @FXML
    private TableView<RequestRow> requestTable;
    @FXML
    private TableColumn<RequestRow, Integer> idColumn;
    @FXML
    private TableColumn<RequestRow, RequestStatus> statusColumn;
    @FXML
    private TableColumn<RequestRow, String> requesterColumn;
    @FXML
    private TableColumn<RequestRow, String> recipientColumn;
    @FXML
    private TableColumn<RequestRow, String> zonesColumn;
    @FXML
    private Label nextStepLabel;
    @FXML
    private TextArea detailsArea;
    @FXML
    private Button takeButton;
    @FXML
    private Button approveButton;
    @FXML
    private Button rejectButton;
    @FXML
    private Separator adminSeparator;
    @FXML
    private Button cancelButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Button statisticsButton;

    private AppContext context;
    private Session session;
    private final ObservableList<RequestRow> master = FXCollections.observableArrayList();
    private FilteredList<RequestRow> filtered;
    private Map<Integer, Zone> zonesById = Map.of();

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getId()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getStatus()));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(RequestStatus status, boolean empty) {
                super.updateItem(status, empty);
                getStyleClass().removeAll(
                        "status-new", "status-progress", "status-approved", "status-rejected", "status-cancelled");
                if (empty || status == null) {
                    setText("");
                    return;
                }
                setText(StatusText.of(status));
                getStyleClass().add(StatusText.styleClass(status));
            }
        });
        requesterColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getRequesterName()));
        recipientColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getRecipientName()));
        zonesColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getZoneNames()));

        requestTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(RequestRow row, boolean empty) {
                super.updateItem(row, empty);
                getStyleClass().remove("row-attention");
                if (!empty && row != null && awaitsDecision(row)) {
                    getStyleClass().add("row-attention");
                }
            }
        });

        filtered = new FilteredList<>(master, row -> true);
        SortedList<RequestRow> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(requestTable.comparatorProperty());
        requestTable.setItems(sorted);
        requestTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        requestTable.getSelectionModel().selectedItemProperty().addListener((obs, previous, row) -> showSelection(row));

        statusFilter.getItems().add(StatusChoice.all());
        for (RequestStatus status : RequestStatus.values()) {
            statusFilter.getItems().add(new StatusChoice(status));
        }
        statusFilter.setValue(statusFilter.getItems().getFirst());
        sortBox.getItems().setAll(RequestSort.values());
        sortBox.setValue(RequestSort.BY_ID);
        scopeFilter.getItems().setAll(RequestScope.values());
        scopeFilter.setValue(RequestScope.ALL);

        searchField.textProperty().addListener((obs, previous, value) -> applyFilter());
        scopeFilter.valueProperty().addListener((obs, previous, value) -> applyFilter());
        statusFilter.valueProperty().addListener((obs, previous, value) -> applyFilter());
        zoneFilter.valueProperty().addListener((obs, previous, value) -> applyFilter());
        sortBox.valueProperty().addListener((obs, previous, value) -> applySort());
        filtered.addListener((ListChangeListener<RequestRow>) change -> updateCount());
        showSelection(null);
    }

    public void init(AppContext context, Session session) {
        this.context = context;
        this.session = session;
        boolean admin = session.admin();
        show(scopeLabel, admin);
        show(scopeFilter, admin);
        show(takeButton, admin);
        show(approveButton, admin);
        show(rejectButton, admin);
        show(adminSeparator, admin);
        show(statisticsButton, admin);
        reload(-1);
    }

    public void refresh() {
        RequestRow selected = requestTable.getSelectionModel().getSelectedItem();
        reload(selected == null ? -1 : selected.getId());
    }

    @FXML
    private void onAdd() {
        Request saved = showForm();
        if (saved != null) {
            reload(saved.getId());
            reportIfHidden(saved.getId());
        }
    }

    @FXML
    private void onTake() {
        RequestRow selected = selected();
        if (selected == null) {
            return;
        }
        perform(selected.getId(), () ->
                context.requestService().changeStatus(selected.getId(), RequestStatus.IN_PROGRESS, session.userId()));
    }

    @FXML
    private void onApprove() {
        RequestRow selected = selected();
        if (selected == null) {
            return;
        }
        var approval = Alerts.askApproval(window(),
                "Заявка №" + selected.getId() + " от " + selected.getRequesterName()
                        + "\nЗоны: " + selected.getZoneNames());
        if (approval.isEmpty()) {
            return;
        }
        LocalDate expiresAt = approval.get().expiresAt();
        List<Integer> alreadyActive;
        try {
            alreadyActive = context.accessService().approveRequest(selected.getId(), session.userId(), expiresAt);
        } catch (RuntimeException | SQLException e) {
            Alerts.error(window(), Alerts.explain(e));
            reload(selected.getId());
            return;
        }
        reload(selected.getId());
        Alerts.info(window(), "Заявка согласована", approvalSummary(selected, expiresAt, alreadyActive));
    }

    @FXML
    private void onReject() {
        RequestRow selected = selected();
        if (selected == null) {
            return;
        }
        boolean confirmed = Alerts.confirm(
                window(),
                "Отклонить заявку №" + selected.getId() + "?",
                "Заявитель: " + selected.getRequesterName() + "\nЗоны: " + selected.getZoneNames()
                        + "\n\nДоступ выдан не будет. Отменить это действие нельзя.",
                "Отклонить"
        );
        if (confirmed) {
            perform(selected.getId(), () ->
                    context.requestService().changeStatus(selected.getId(), RequestStatus.REJECTED, session.userId()));
        }
    }

    @FXML
    private void onCancelRequest() {
        RequestRow selected = selected();
        if (selected == null) {
            return;
        }
        boolean confirmed = Alerts.confirm(
                window(),
                "Отменить заявку №" + selected.getId() + "?",
                "Зоны: " + selected.getZoneNames()
                        + "\n\nОтменённую заявку нельзя вернуть в работу. Если доступ снова понадобится, подайте новую.",
                "Отменить заявку"
        );
        if (confirmed) {
            perform(selected.getId(), () ->
                    context.requestService().changeStatus(selected.getId(), RequestStatus.CANCELLED, session.userId()));
        }
    }

    @FXML
    private void onDelete() {
        RequestRow selected = selected();
        if (selected == null) {
            return;
        }
        boolean confirmed = Alerts.confirmDelete(
                window(),
                "Удалить заявку №" + selected.getId() + " из списка?\n"
                        + selected.getRequesterName() + " → " + selected.getRecipientName() + "\n"
                        + "Зоны: " + selected.getZoneNames()
        );
        if (confirmed) {
            perform(-1, () -> context.requestService().delete(selected.getId(), session.userId()));
        }
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    @FXML
    private void onResetFilters() {
        searchField.clear();
        scopeFilter.setValue(RequestScope.ALL);
        statusFilter.setValue(statusFilter.getItems().getFirst());
        zoneFilter.setValue(zoneFilter.getItems().isEmpty() ? null : zoneFilter.getItems().getFirst());
    }

    @FXML
    private void onStatistics() {
        try {
            StatisticsService.Snapshot stats = context.statisticsService().collect();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/statistics-view.fxml"));
            Parent root = loader.load();
            StatisticsController statisticsController = loader.getController();
            statisticsController.show(stats);
            Stage stage = new Stage();
            stage.initOwner(window());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setTitle("Статистика");
            stage.setResizable(false);
            Scene scene = new Scene(root);
            Styles.apply(scene);
            stage.setScene(scene);
            stage.showAndWait();
        } catch (IOException | SQLException e) {
            Alerts.error(window(), Alerts.explain(e));
        }
    }

    @FXML
    private void onExport() {
        if (requestTable.getItems().isEmpty()) {
            Alerts.error(window(), "В таблице нет строк для экспорта. Измените поиск или фильтры.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Экспорт заявок");
        chooser.setInitialFileName("заявки.xlsx");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Книга Excel (*.xlsx)", "*.xlsx"));
        var file = chooser.showSaveDialog(window());
        if (file == null) {
            return;
        }
        Path path = file.toPath();
        if (!path.getFileName().toString().toLowerCase().endsWith(".xlsx")) {
            path = path.resolveSibling(path.getFileName().toString() + ".xlsx");
        }
        List<List<String>> rows = new ArrayList<>();
        for (RequestRow row : requestTable.getItems()) {
            rows.add(List.of(
                    Integer.toString(row.getId()),
                    row.getStatusLabel(),
                    row.getRequesterName(),
                    row.getRecipientName(),
                    row.getZoneNames()
            ));
        }
        try {
            Path saved = ExcelExporter.exportVisibleRequests(path, rows);
            Alerts.info(window(), "Экспорт", "Строк сохранено: " + rows.size() + ".\nФайл: " + saved);
        } catch (IOException e) {
            Alerts.error(window(), "Не удалось записать файл. Возможно, он открыт в Excel. "
                    + "Закройте его или выберите другое имя.");
        }
    }

    private void perform(int selectAfter, Action action) {
        try {
            action.run();
        } catch (RuntimeException | SQLException e) {
            Alerts.error(window(), Alerts.explain(e));
        }
        reload(selectAfter);
    }

    private void reload(int selectId) {
        try {
            List<Zone> zones = context.zoneService().findAll();
            Map<Integer, Zone> loaded = new HashMap<>();
            for (Zone zone : zones) {
                loaded.put(zone.getId(), zone);
            }
            zonesById = loaded;
            refillZones(zones);
            master.setAll(context.requestViewService().load(session));
            applySort();
            applyFilter();
            selectRequest(selectId);
            updateCount();
        } catch (RuntimeException | SQLException e) {
            Alerts.error(window(), Alerts.explain(e));
        }
    }

    private void refillZones(List<Zone> zones) {
        Integer selectedId = zoneFilter.getValue() == null ? null : zoneFilter.getValue().id();
        List<ZoneChoice> choices = new ArrayList<>();
        choices.add(ZoneChoice.all());
        for (Zone zone : zones) {
            choices.add(new ZoneChoice(zone));
        }
        zoneFilter.getItems().setAll(choices);
        ZoneChoice selected = choices.getFirst();
        if (selectedId != null) {
            for (ZoneChoice choice : choices) {
                if (selectedId.equals(choice.id())) {
                    selected = choice;
                    break;
                }
            }
        }
        zoneFilter.setValue(selected);
    }

    private void applyFilter() {
        if (context == null || filtered == null) {
            return;
        }
        RequestScope scope = session.admin() && scopeFilter.getValue() != null ? scopeFilter.getValue() : RequestScope.ALL;
        RequestStatus status = statusFilter.getValue() == null ? null : statusFilter.getValue().status();
        Integer zoneId = zoneFilter.getValue() == null ? null : zoneFilter.getValue().id();
        String query = searchField.getText();
        filtered.setPredicate(row -> context.requestViewService().matches(row, session, scope, query, status, zoneId));
        updateCount();
    }

    private void applySort() {
        if (context == null || sortBox.getValue() == null || master.isEmpty()) {
            return;
        }
        requestTable.getSortOrder().clear();
        master.setAll(context.requestViewService().sort(new ArrayList<>(master), sortBox.getValue()));
    }

    private void selectRequest(int id) {
        if (id >= 0) {
            for (RequestRow row : requestTable.getItems()) {
                if (row.getId() == id) {
                    requestTable.getSelectionModel().select(row);
                    requestTable.scrollTo(row);
                    showSelection(row);
                    return;
                }
            }
        }
        requestTable.getSelectionModel().clearSelection();
        showSelection(null);
    }

    private void reportIfHidden(int id) {
        for (RequestRow row : requestTable.getItems()) {
            if (row.getId() == id) {
                return;
            }
        }
        Alerts.info(
                window(),
                "Заявка создана",
                "Заявка №" + id + " создана, но скрыта текущим поиском или фильтром. Нажмите «Сбросить», чтобы её увидеть."
        );
    }

    private void showSelection(RequestRow row) {
        updateButtons(row);
        if (row == null || context == null) {
            nextStepLabel.setText(NO_SELECTION);
            detailsArea.setText("");
            return;
        }
        nextStepLabel.setText(nextStep(row));

        StringBuilder text = new StringBuilder();
        text.append("Заявка №").append(row.getId()).append(" — ").append(row.getStatusLabel()).append('\n');
        text.append("Заявитель: ").append(row.getRequesterName()).append('\n');
        text.append("Согласующий: ").append(row.getRecipientName());
        if (!row.isRecipientAdmin()) {
            text.append(" (не администратор)");
        }
        text.append('\n');
        text.append("Зоны: ").append(row.getZoneNames()).append('\n');
        try {
            List<Access> accesses = context.accessService().findByRequestId(row.getId());
            if (accesses.isEmpty()) {
                text.append("Выданные доступы: нет");
            } else {
                text.append("Выданные доступы:");
                for (Access access : accesses) {
                    Zone zone = zonesById.get(access.getZoneId());
                    String zoneName = zone == null ? "зона №" + access.getZoneId() : zone.getName();
                    text.append("\n• ").append(zoneName).append(", ").append(Dates.until(access.getExpiresAt()));
                    if (!access.isActive()) {
                        text.append(" — срок истёк");
                    }
                }
            }
        } catch (RuntimeException | SQLException e) {
            text.append("Не удалось загрузить выданные доступы.");
        }
        detailsArea.setText(text.toString());
    }

    private String nextStep(RequestRow row) {
        boolean mine = row.getRequesterId() == session.userId();
        boolean toMe = row.getRecipientId() == session.userId();
        String recipient = row.getRecipientName();
        return switch (row.getStatus()) {
            case NEW -> {
                if (toMe && session.admin()) {
                    yield "Заявка ждёт вашего решения. Нажмите «Взять в работу», чтобы начать рассмотрение.";
                }
                if (toMe) {
                    yield "Вы указаны согласующим, но у вас нет роли администратора, поэтому обработать заявку нельзя. "
                            + "Автор может отменить её и подать заново.";
                }
                if (!row.isRecipientAdmin()) {
                    yield "Согласующий " + recipient + " не администратор, поэтому эту заявку никто не рассмотрит."
                            + (mine ? " Отмените её и подайте новую, выбрав администратора." : "");
                }
                if (mine) {
                    yield "Заявка отправлена и ждёт, пока " + recipient + " возьмёт её в работу. "
                            + "Пока её не рассмотрели, заявку можно отменить или удалить.";
                }
                yield "Заявку рассматривает другой администратор: " + recipient + ". Вы можете только просматривать её.";
            }
            case IN_PROGRESS -> {
                if (toMe && session.admin()) {
                    yield "Вы рассматриваете эту заявку. Нажмите «Согласовать» — доступ во все зоны будет выдан сразу — "
                            + "или «Отклонить».";
                }
                if (!row.isRecipientAdmin()) {
                    yield "Согласующий " + recipient + " не администратор, поэтому заявку никто не завершит."
                            + (mine ? " Отмените её и подайте новую." : "");
                }
                if (mine) {
                    yield "Заявка на рассмотрении у " + recipient + ". Её ещё можно отменить.";
                }
                yield "Заявку рассматривает " + recipient + ". Вы можете только просматривать её.";
            }
            case APPROVED -> "Заявка согласована. Выданные доступы и их сроки перечислены ниже.";
            case REJECTED -> "Заявка отклонена, доступ не выдан. Если доступ всё ещё нужен, подайте новую заявку.";
            case CANCELLED -> "Заявка отменена автором.";
        };
    }

    private void updateButtons(RequestRow row) {
        List<RequestStatus> allowed = row == null || context == null
                ? List.of()
                : context.requestService().allowedTransitions(row.toRequest(), session.userId(), session.admin());
        takeButton.setDisable(!allowed.contains(RequestStatus.IN_PROGRESS));
        approveButton.setDisable(!allowed.contains(RequestStatus.APPROVED));
        rejectButton.setDisable(!allowed.contains(RequestStatus.REJECTED));
        cancelButton.setDisable(!allowed.contains(RequestStatus.CANCELLED));
        deleteButton.setDisable(row == null || context == null
                || !context.requestService().canDelete(row.toRequest(), session.userId(), session.admin()));
    }

    private boolean awaitsDecision(RequestRow row) {
        return context != null && context.requestViewService().awaitsDecision(row, session);
    }

    private void updateCount() {
        if (countLabel == null || filtered == null || session == null) {
            return;
        }
        countLabel.setText("Показано: " + filtered.size() + " из " + master.size());

        long pending = master.stream().filter(this::awaitsDecision).count();
        long mineOpen = master.stream()
                .filter(row -> row.getRequesterId() == session.userId())
                .filter(row -> row.getStatus() == RequestStatus.NEW || row.getStatus() == RequestStatus.IN_PROGRESS)
                .count();
        if (session.admin()) {
            attentionLabel.setText(pending == 0 ? "Заявок, ждущих вашего решения, нет." : "Ждут вашего решения: " + pending);
        } else {
            attentionLabel.setText(mineOpen == 0 ? "" : "Ваших заявок на рассмотрении: " + mineOpen);
        }

        if (master.isEmpty()) {
            requestTable.setPlaceholder(new Label(session.admin()
                    ? "Заявок пока нет."
                    : "У вас пока нет заявок. Нажмите «Новая заявка», чтобы запросить доступ в зону."));
        } else {
            requestTable.setPlaceholder(new Label("Под условия поиска ничего не подходит. Нажмите «Сбросить»."));
        }
    }

    private String approvalSummary(RequestRow row, LocalDate expiresAt, List<Integer> alreadyActive) {
        List<String> granted = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Integer zoneId : row.getZoneIds()) {
            Zone zone = zonesById.get(zoneId);
            String name = zone == null ? "зона №" + zoneId : zone.getName();
            (alreadyActive.contains(zoneId) ? skipped : granted).add(name);
        }
        StringBuilder text = new StringBuilder("Заявка №" + row.getId() + " согласована.");
        if (!granted.isEmpty()) {
            text.append("\n\n").append(row.getRequesterName()).append(" получает доступ ")
                    .append(Dates.until(expiresAt)).append(":\n• ").append(String.join("\n• ", granted));
        }
        if (!skipped.isEmpty()) {
            text.append("\n\nВ эти зоны у заявителя уже есть действующий доступ, повторно он не выдавался:\n• ")
                    .append(String.join("\n• ", skipped));
        }
        return text.toString();
    }

    private Request showForm() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/request-form.fxml"));
            Parent root = loader.load();
            RequestFormController form = loader.getController();
            if (!form.prepare(context, session, window())) {
                return null;
            }
            Stage stage = new Stage();
            stage.initOwner(window());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setTitle("Новая заявка на доступ");
            stage.setResizable(false);
            Scene scene = new Scene(root);
            Styles.apply(scene);
            stage.setScene(scene);
            stage.showAndWait();
            return form.getSavedRequest();
        } catch (IOException | RuntimeException | SQLException e) {
            Alerts.error(window(), Alerts.explain(e));
            return null;
        }
    }

    private RequestRow selected() {
        return requestTable.getSelectionModel().getSelectedItem();
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private Window window() {
        if (requestTable.getScene() == null) {
            return null;
        }
        return requestTable.getScene().getWindow();
    }

    @FunctionalInterface
    private interface Action {
        void run() throws SQLException;
    }

    private record StatusChoice(RequestStatus status) {
        static StatusChoice all() {
            return new StatusChoice(null);
        }

        @Override
        public String toString() {
            return status == null ? "Все статусы" : StatusText.of(status);
        }
    }

    private record ZoneChoice(Integer id, String label) {
        ZoneChoice(Zone zone) {
            this(zone.getId(), zone.getName() + " (" + zone.getType() + ")");
        }

        static ZoneChoice all() {
            return new ZoneChoice(null, "Все зоны");
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
