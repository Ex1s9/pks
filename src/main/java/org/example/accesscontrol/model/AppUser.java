package org.example.accesscontrol.model;

public class AppUser {
    private int id;
    private int roleId;
    private String fio;

    public AppUser(int id, int roleId, String fio){
        this.id = id;
        this.roleId = roleId;
        this.fio = fio;
    }

    public int getId(){
        return id;
    }

    public int getRoleId(){
        return roleId;
    }

    public String getFio(){
        return fio;
    }
}

