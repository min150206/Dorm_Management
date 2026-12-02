package com.dorm.model;

import com.dorm.model.enums.RequestStatus;
import com.dorm.model.enums.RequestType;
import java.sql.Timestamp;

public class Request extends BaseEntity<Integer> {

    private String        studentId;
    private int           roomId;
    private RequestType   requestType;
    private String        title;
    private String        description;
    private RequestStatus requestStatus;
    private Timestamp     requestedTime;
    private Timestamp     resolvedTime;
    private Integer       resolvedBy;

    public Request() {
    }

    public Request(Integer requestId, String studentId, int roomId, RequestType requestType,
                   String title, String description, RequestStatus requestStatus,
                   Timestamp requestedTime, Timestamp resolvedTime, Integer resolvedBy) {
        super(requestId);
        this.studentId     = studentId;
        this.roomId        = roomId;
        this.requestType   = requestType;
        this.title         = title;
        this.description   = description;
        this.requestStatus = requestStatus;
        this.requestedTime = requestedTime;
        this.resolvedTime  = resolvedTime;
        this.resolvedBy    = resolvedBy;
    }

    public Integer       getRequestId()                                { return getId(); }
    public void          setRequestId(Integer id)                      { setId(id); }

    public String        getStudentId()                                { return studentId; }
    public void          setStudentId(String studentId)                { this.studentId = studentId; }

    public int           getRoomId()                                   { return roomId; }
    public void          setRoomId(int roomId)                         { this.roomId = roomId; }

    public RequestType   getRequestType()                              { return requestType; }
    public void          setRequestType(RequestType requestType)       { this.requestType = requestType; }

    public String        getTitle()                                    { return title; }
    public void          setTitle(String title)                        { this.title = title; }

    public String        getDescription()                              { return description; }
    public void          setDescription(String description)            { this.description = description; }

    public RequestStatus getRequestStatus()                            { return requestStatus; }
    public void          setRequestStatus(RequestStatus requestStatus) { this.requestStatus = requestStatus; }

    public Timestamp     getRequestedTime()                            { return requestedTime; }
    public void          setRequestedTime(Timestamp requestedTime)     { this.requestedTime = requestedTime; }

    public Timestamp     getResolvedTime()                             { return resolvedTime; }
    public void          setResolvedTime(Timestamp resolvedTime)       { this.resolvedTime = resolvedTime; }

    public Integer       getResolvedBy()                               { return resolvedBy; }
    public void          setResolvedBy(Integer resolvedBy)             { this.resolvedBy = resolvedBy; }

    @Override
    public String toString() {
        return "Request{" +
                "requestId=" + getId() +
                ", studentId='" + studentId + '\'' +
                ", roomId=" + roomId +
                ", requestType=" + requestType +
                ", title='" + title + '\'' +
                ", requestStatus=" + requestStatus +
                '}';
    }
}
