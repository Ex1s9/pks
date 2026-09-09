package org.example.accesscontrol.model;

public class Zone {
    private int id;
    private String name;
    private String type;
    
    public Zone(int id, String name, String type){
        this.id = id;
        this.name = name;
        this.type = type;
    }
    public int getId(){
        return id;
    }
    public String getName(){
        return name;
    }
    public String getType(){
        return type;
    }
}
