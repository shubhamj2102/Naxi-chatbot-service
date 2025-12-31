package com.Nexustart.Naxi_chat_service.response.data;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Builder
@Getter
@Setter
public class CreateStoreResponseBody {
    private String storeId;
    private String message;
}
