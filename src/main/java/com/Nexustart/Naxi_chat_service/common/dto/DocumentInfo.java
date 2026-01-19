package com.Nexustart.Naxi_chat_service.common.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DocumentInfo {

    private String documentId;
    private String storeId;
    private String displayName;
    private String state;
    private long sizeBytes;
    private String createTime;
    private String updateTime;
}
