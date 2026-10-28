package ru.mirea.accesscontrol.fx;

import ru.mirea.accesscontrol.model.RequestStatus;

public final class StatusText {

    private StatusText() {
    }

    public static String of(RequestStatus status) {
        return switch (status) {
            case NEW -> "Новая";
            case IN_PROGRESS -> "В работе";
            case APPROVED -> "Согласована";
            case REJECTED -> "Отклонена";
            case CANCELLED -> "Отменена";
        };
    }

    public static String ofName(String name) {
        try {
            return of(RequestStatus.valueOf(name.trim()));
        } catch (IllegalArgumentException | NullPointerException e) {
            return name == null ? "" : name;
        }
    }

    public static String styleClass(RequestStatus status) {
        return switch (status) {
            case NEW -> "status-new";
            case IN_PROGRESS -> "status-progress";
            case APPROVED -> "status-approved";
            case REJECTED -> "status-rejected";
            case CANCELLED -> "status-cancelled";
        };
    }
}
