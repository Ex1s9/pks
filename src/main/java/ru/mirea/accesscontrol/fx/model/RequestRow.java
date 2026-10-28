package ru.mirea.accesscontrol.fx.model;

import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;

import java.util.List;

public final class RequestRow {

    private final int id;
    private final RequestStatus status;
    private final String statusLabel;
    private final String requesterName;
    private final String recipientName;
    private final String zoneNames;
    private final List<Integer> zoneIds;
    private final int requesterId;
    private final int recipientId;
    private final boolean recipientAdmin;

    public RequestRow(
            int id,
            RequestStatus status,
            String statusLabel,
            String requesterName,
            String recipientName,
            String zoneNames,
            List<Integer> zoneIds,
            int requesterId,
            int recipientId,
            boolean recipientAdmin
    ) {
        this.id = id;
        this.status = status;
        this.statusLabel = statusLabel;
        this.requesterName = requesterName;
        this.recipientName = recipientName;
        this.zoneNames = zoneNames;
        this.zoneIds = List.copyOf(zoneIds);
        this.requesterId = requesterId;
        this.recipientId = recipientId;
        this.recipientAdmin = recipientAdmin;
    }

    public int getId() {
        return id;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getZoneNames() {
        return zoneNames;
    }

    public List<Integer> getZoneIds() {
        return zoneIds;
    }

    public int getRequesterId() {
        return requesterId;
    }

    public int getRecipientId() {
        return recipientId;
    }

    public boolean isRecipientAdmin() {
        return recipientAdmin;
    }

    public Request toRequest() {
        return new Request(id, status, recipientId, requesterId);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RequestRow row && row.id == id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}
