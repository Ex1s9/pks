package org.example.accesscontrol.model;

public class RequestZone {
    private int zone_id;
    private int request_id;

    public RequestZone(int zone_id, int request_id){
        this.zone_id = zone_id;
        this.request_id = request_id;
    }
    public  int getZoneId(){
        return zone_id;
    }
    public int getRequestId(){
        return request_id;
    }

}

