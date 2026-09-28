package ru.mirea.accesscontrol.model;

import java.time.LocalDate;

public class AccessHistory {
    private int id;
    private int userId;
    private int zoneId;
    private LocalDate grantedAt;
    private LocalDate expiresAt;
    private LocalDate revokedAt;

    public AccessHistory(int id, int userId, int zoneId, LocalDate grantedAt, LocalDate expiresAt, LocalDate revokedAt){
        this.id = id;
        this.userId = userId;
        this.zoneId = zoneId;
        this.grantedAt = grantedAt;
        this.expiresAt = expiresAt;
        this.revokedAt = revokedAt;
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
    public LocalDate getGrantedAt(){
        return grantedAt;
    }
    public LocalDate getExpiresAt(){
        return expiresAt;
    }
    public LocalDate getRevokedAt(){
        return revokedAt;
    }
}
