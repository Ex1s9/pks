package ru.mirea.accesscontrol.fx.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import ru.mirea.accesscontrol.service.StatisticsService;

import java.util.Locale;

public class StatisticsController {

    @FXML
    private Label usersValue;
    @FXML
    private Label zonesValue;
    @FXML
    private Label requestsValue;
    @FXML
    private Label newValue;
    @FXML
    private Label inProgressValue;
    @FXML
    private Label approvedValue;
    @FXML
    private Label rejectedValue;
    @FXML
    private Label cancelledValue;
    @FXML
    private Label accessesValue;
    @FXML
    private Label activeValue;
    @FXML
    private Label shareValue;

    public void show(StatisticsService.Snapshot stats) {
        usersValue.setText(Integer.toString(stats.users()));
        zonesValue.setText(Integer.toString(stats.zones()));
        requestsValue.setText(Integer.toString(stats.requests()));
        newValue.setText(Long.toString(stats.newRequests()));
        inProgressValue.setText(Long.toString(stats.inProgress()));
        approvedValue.setText(Long.toString(stats.approved()));
        rejectedValue.setText(Long.toString(stats.rejected()));
        cancelledValue.setText(Long.toString(stats.cancelled()));
        accessesValue.setText(Integer.toString(stats.accesses()));
        activeValue.setText(Long.toString(stats.activeAccesses()));
        shareValue.setText(String.format(Locale.forLanguageTag("ru"), "%.1f%%", stats.approvedShare()));
    }
}
