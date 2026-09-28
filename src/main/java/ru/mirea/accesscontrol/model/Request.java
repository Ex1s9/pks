package ru.mirea.accesscontrol.model;

public class Request {
    private int id;
    private RequestStatus status;
    private int recipientId;
    private int requesterId;

    public Request(int id, RequestStatus status, int recipientId, int requesterId){
        this.id = id;
        this.status = status;
        this.recipientId = recipientId;
        this.requesterId = requesterId;
    }

    public int getId(){
        return id;
    }
    public RequestStatus getStatus(){
        return status;
    }
    public int getRecipientId(){
        return recipientId;
    }
    public int getRequesterId(){
        return requesterId;
    }
}
