package ru.mirea.accesscontrol.fx.model;

public enum RequestSort {
    BY_ID("По номеру"),
    BY_STATUS("По статусу");

    private final String label;

    RequestSort(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
