package org.example.accesscontrol.model;

public class RoleZone {
    private int zone_id;
    private int role_id;

    public RoleZone(int zone_id){
        this.zone_id = zone_id;
    }

    public RoleZone(int role_id, int zone_id){
        this.role_id = role_id;
        this.zone_id = zone_id;
    }

    public int getRoleId(){
        return role_id;
    }
    public int getZoneId(){
        return zone_id;
    }
}
