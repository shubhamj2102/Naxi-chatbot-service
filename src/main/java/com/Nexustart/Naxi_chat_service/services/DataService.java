package com.Nexustart.Naxi_chat_service.services;

import com.Nexustart.Naxi_chat_service.request.DocumentUploadMeta;
import com.Nexustart.Naxi_chat_service.response.data.CreateStoreResponseBody;
import com.google.genai.Pager;
import com.google.genai.types.Document;
import com.google.genai.types.FileSearchStore;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

public interface DataService {

    void uploadCompanyDocument(MultipartFile multipartFile, String displayName, String storeId,
                               Collection<String> allowedStatuses

    ) throws IOException;

    List<FileSearchStore> getAllStores();

    Pager<Document> getFilesByStore(String storeResourceId);

    void deleteStore(String storeResourceId);

    void deleteAllFiles(String storeResourceId);

    void deleteDocument(String storeId, String documentId);
    CreateStoreResponseBody createStore(String displayName);

    Document getDocument(String storeId, String documentId);

    void replaceDocumentContent(String storeId, String oldDocumentId, MultipartFile newFile, DocumentUploadMeta meta) throws IOException;
}
