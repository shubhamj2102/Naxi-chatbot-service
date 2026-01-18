package com.Nexustart.Naxi_chat_service.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class AddStoreRequestBody {
    @NotBlank
    private String storeDisplayName;
    private List<String> allowedStatus;
}
