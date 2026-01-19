package com.Nexustart.Naxi_chat_service.common.dto;

public enum UserStatus {
    AWAITING_OFFER,
    OFFER_ACCEPTED,  // Initial state after signing offer
    JOINED,          // Once they have their official email
    ACTIVE,       // Once Probation period is completed
    DEACTIVATED// If they leave the company
}