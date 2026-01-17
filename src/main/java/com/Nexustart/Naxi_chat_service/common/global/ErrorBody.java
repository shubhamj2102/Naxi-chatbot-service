package com.Nexustart.Naxi_chat_service.common.global;

public record ErrorBody(
        String errorCode,
        String title,
        String description
) {}
