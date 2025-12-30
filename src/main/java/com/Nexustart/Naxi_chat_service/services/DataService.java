package com.Nexustart.Naxi_chat_service.services;

import com.google.genai.Pager;
import com.google.genai.types.Document;
import com.google.genai.types.FileSearchStore;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface DataService {
    void uploadCompanyDocument(MultipartFile multipartFile, String displayName) throws IOException;

    Pager<FileSearchStore> getAllStores();

    Pager<Document> getFilesByStore(String storeResourceId);

    void deleteStore(String storeResourceId);

    void deleteAllFiles(String storeResourceId);

    void deleteDocument(String storeId, String documentId);
}
