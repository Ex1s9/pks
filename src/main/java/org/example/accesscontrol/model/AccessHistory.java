package org.example.accesscontrol.model;

import java.time.LocalDate;

public class AccessHistory {
    private int id;
    private int user_id;
    private int zone_id;
    private LocalDate granted_at;
    private LocalDate expires_at;
    private LocalDate revoked_at;

    public AccessHistory(int id, int user_id, int zone_id, LocalDate granted_at, LocalDate expires_at, LocalDate revoked_at){
        this.id = id;
        this.user_id = user_id;
        this.zone_id = zone_id;
        this.granted_at = granted_at;
        this.expires_at = expires_at;
        this.revoked_at = revoked_at;
    }
    public int getId(){
        return id;
    }
    public int getUserId(){
        return user_id;
    }
    public int getZoneId(){
        return zone_id;
    }
    public LocalDate getGrantedAt(){
        return granted_at;
    }
    public LocalDate getExpiresAt(){
        return expires_at;
    }
    public LocalDate getRevokedAt(){
        return revoked_at;
    }
}

