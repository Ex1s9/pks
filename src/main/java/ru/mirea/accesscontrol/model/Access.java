package ru.mirea.accesscontrol.model;

import java.time.LocalDate;

public class Access {
    private int id;
    private int userId;
    private int zoneId;
    private int requestId;
    private LocalDate expiresAt;


    public Access(int id, int userId, int zoneId, int requestId, LocalDate expiresAt){
        this.id = id;
        this.userId = userId;
        this.zoneId = zoneId;
        this.requestId = requestId;
        this.expiresAt = expiresAt;
    }

    public int getId(){
        return id;
    }
    public int getUserId(){
        return userId;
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
}
