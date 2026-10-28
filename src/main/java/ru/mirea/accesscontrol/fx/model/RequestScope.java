package ru.mirea.accesscontrol.fx.model;

public enum RequestScope {
    ALL("Все заявки"),
    AWAITING_ME("Ждут моего решения"),
    MINE("Мои заявки");

    private final String label;

    RequestScope(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
