
package com.Nexustart.Naxi_chat_service.request;

import java.util.List;

public record DocumentUploadMeta(
        String displayName,
        String storeId,
        List<String> allowedStatuses
) {}
