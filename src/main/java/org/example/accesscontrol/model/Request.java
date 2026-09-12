package org.example.accesscontrol.model;

public class Request {
    private int id;
    private String status;
    private int to_who;
    private int from_who;

    public Request(int id, String status, int to_who, int from_who){
        this.id = id;
        this.status = status;
        this.to_who = to_who;
        this.from_who = from_who;
    }

    public int getId(){
        return id;
    }
    public String getStatus(){
        return status;
    }
    public int getTo_who(){
        return to_who;
    }
    public int getFrom_who(){
        return from_who;
    }
}
