package com.Nexustart.Naxi_chat_service.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreInfo {

    private String storeId;              // Mapped from "name" (e.g., fileSearchStores/...)
    private String displayName;          // Mapped from "displayName"
    private OffsetDateTime createdTime;  // Mapped from "createTime"
    private OffsetDateTime updatedTime;  // Mapped from "updateTime"
    private Integer activeDocumentCount; // Mapped from "activeDocumentsCount"
    private Set<String> allowedStatuses;
}