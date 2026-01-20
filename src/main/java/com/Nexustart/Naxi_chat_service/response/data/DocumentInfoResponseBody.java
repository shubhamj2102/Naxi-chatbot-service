package com.Nexustart.Naxi_chat_service.response.data;

import com.Nexustart.Naxi_chat_service.common.dto.DocumentInfo;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Builder
@Data
public class DocumentInfoResponseBody {

    private List<DocumentInfo> documents;
}
