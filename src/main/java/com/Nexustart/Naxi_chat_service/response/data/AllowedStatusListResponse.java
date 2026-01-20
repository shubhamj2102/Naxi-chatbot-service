package com.Nexustart.Naxi_chat_service.response.data;

import com.Nexustart.Naxi_chat_service.common.dto.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllowedStatusListResponse {
    private List<String> allowedStatuses;
}
