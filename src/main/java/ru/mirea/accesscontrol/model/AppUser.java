package ru.mirea.accesscontrol.model;

public class AppUser {
    private int id;
    private int roleId;
    private String fullName;

    public AppUser(int id, int roleId, String fullName){
        this.id = id;
        this.roleId = roleId;
        this.fullName = fullName;
    }

    public int getId(){
        return id;
    }

    public int getRoleId(){
        return roleId;
    }

    public String getFullName(){
        return fullName;
    }
}
