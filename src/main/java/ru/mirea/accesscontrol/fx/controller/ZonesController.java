package ru.mirea.accesscontrol.fx.controller;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import ru.mirea.accesscontrol.fx.AppContext;
import ru.mirea.accesscontrol.fx.Session;
import ru.mirea.accesscontrol.fx.util.Alerts;
import ru.mirea.accesscontrol.fx.util.Dates;
import ru.mirea.accesscontrol.model.Access;
import ru.mirea.accesscontrol.model.Zone;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ZonesController {

    @FXML
    private TableView<Zone> zoneTable;
    @FXML
    private TableColumn<Zone, String> nameColumn;
    @FXML
    private TableColumn<Zone, String> typeColumn;
    @FXML
    private TableColumn<Zone, String> myAccessColumn;
    @FXML
    private Label countLabel;

    private AppContext context;
    private Session session;
    private final ObservableList<Zone> zones = FXCollections.observableArrayList();
    private Map<Integer, Access> myAccess = Map.of();

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getName()));
        typeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getType()));
        myAccessColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(describe(myAccess.get(cell.getValue().getId()))));
        zoneTable.setItems(zones);
        zoneTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        zoneTable.setPlaceholder(new Label("Зон нет."));
    }

    public void init(AppContext context, Session session) {
        this.context = context;
        this.session = session;
        reload();
    }

    public void refresh() {
        reload();
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    private void reload() {
        try {
            myAccess = bestByZone(context.accessService().findByUserId(session.userId()));
            zones.setAll(context.zoneService().findAll());
            zoneTable.refresh();
            long withAccess = myAccess.values().stream().filter(Access::isActive).count();
            countLabel.setText("Всего зон: " + zones.size() + ", у вас есть доступ в " + withAccess);
        } catch (RuntimeException | SQLException e) {
            Alerts.error(zoneTable.getScene() == null ? null : zoneTable.getScene().getWindow(), Alerts.explain(e));
        }
    }

    private static Map<Integer, Access> bestByZone(List<Access> accesses) {
        Map<Integer, Access> best = new HashMap<>();
        for (Access access : accesses) {
            Access known = best.get(access.getZoneId());
            if (known == null || better(access, known)) {
                best.put(access.getZoneId(), access);
            }
        }
        return best;
    }

    private static String describe(Access access) {
        if (access == null) {
            return "нет";
        }
        return access.isActive()
                ? "есть, " + Dates.until(access.getExpiresAt())
                : "истёк " + Dates.format(access.getExpiresAt());
    }

    private static boolean better(Access candidate, Access known) {
        if (known.getExpiresAt() == null) {
            return false;
        }
        return candidate.getExpiresAt() == null || candidate.getExpiresAt().isAfter(known.getExpiresAt());
    }
}
