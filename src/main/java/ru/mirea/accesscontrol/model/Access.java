package ru.mirea.accesscontrol.model;

import java.time.LocalDate;

public class Access {
    private int id;
    private int zoneId;
    private int requestId;
    private LocalDate expiresAt;


    public Access(int id, int zoneId, int requestId, LocalDate expiresAt){
        this.id = id;
        this.zoneId = zoneId;
        this.requestId = requestId;
        this.expiresAt = expiresAt;
    }

    public int getId(){
        return id;
    }
    public int getZoneId(){
        return zoneId;
    }
    public int getRequestId(){
        return requestId;
    }
    public LocalDate getExpiresAt(){
        return expiresAt;
    }

    public boolean isActive() {
        return expiresAt == null || !expiresAt.isBefore(LocalDate.now());
    }
}
