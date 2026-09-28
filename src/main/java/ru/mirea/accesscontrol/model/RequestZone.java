package ru.mirea.accesscontrol.model;

public class RequestZone {
    private int zoneId;
    private int requestId;

    public RequestZone(int zoneId, int requestId){
        this.zoneId = zoneId;
        this.requestId = requestId;
    }
    public int getZoneId(){
        return zoneId;
    }
    public int getRequestId(){
        return requestId;
    }

}
