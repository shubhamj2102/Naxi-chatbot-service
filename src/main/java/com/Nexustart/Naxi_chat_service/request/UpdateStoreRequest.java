package com.Nexustart.Naxi_chat_service.request;

import lombok.Data;

import java.util.List;

@Data
public class UpdateStoreRequest {
    private String storeId;
    private String storeDisplayName;
    private List<String> allowedStatus;
}
