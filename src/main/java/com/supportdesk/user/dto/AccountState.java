package com.supportdesk.user.dto;

/** Fresh account flags read from the database on every API request (see AccountStatusFilter). */
public record AccountState(boolean userActive, boolean companyActive, boolean mustChangePassword) {
}
