package org.example.accesscontrol.model;

public class AppUser {
    private int id;
    private int role_id;
    private String fio;

    public AppUser(int id, int role_id, String fio){
        this.id = id;
        this.role_id = role_id;
        this.fio = fio;
    }

    public int getId(){
        return id;
    }

    public int getRoleId(){
        return role_id;
    }

    public String getFio(){
        return fio;
    }
}

