package ru.mirea.accesscontrol.model;

public class RoleZone {
    private int zoneId;
    private int roleId;

    public RoleZone(int zoneId){
        this.zoneId = zoneId;
    }

    public RoleZone(int roleId, int zoneId){
        this.roleId = roleId;
        this.zoneId = zoneId;
    }

    public int getRoleId(){
        return roleId;
    }
    public int getZoneId(){
        return zoneId;
    }
}
