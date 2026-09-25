package org.example.accesscontrol.model;

import java.time.LocalDate;

public class Access {
    private int id;
    private int user_id;
    private int zone_id;
    private int request_id;
    private LocalDate expires_at;


    public Access(int id, int user_id, int zone_id, int request_id, LocalDate expires_at){
        this.id = id;
        this.user_id = user_id;
        this.zone_id = zone_id;
        this.request_id = request_id;
        this.expires_at = expires_at;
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
    public int getRequestId(){
        return request_id;
    }
    public LocalDate getExpiresAt(){
        return expires_at;
    }
}
