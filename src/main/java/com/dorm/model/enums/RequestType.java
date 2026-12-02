package com.dorm.model.enums;

public enum RequestType {
    REPAIR,
    ROOM_CHANGE,
    CHECK_OUT;

    public static RequestType fromString(String value) {
        if (value == null) return null;
        try {
            return RequestType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown request type: " + value);
        }
    }
}
