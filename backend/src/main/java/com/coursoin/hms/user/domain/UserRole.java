package com.coursoin.hms.user.domain;

public enum UserRole {
    ADMINISTRATOR,
    DOCTOR,
    RECEPTIONIST,
    PATIENT;

    public String authority() {
        return "ROLE_" + name();
    }
}