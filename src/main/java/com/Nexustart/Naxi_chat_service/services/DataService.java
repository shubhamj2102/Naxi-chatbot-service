package com.Nexustart.Naxi_chat_service.services;

import com.Nexustart.Naxi_chat_service.request.AddStoreRequestBody;
import com.Nexustart.Naxi_chat_service.request.DocumentUploadMeta;
import com.Nexustart.Naxi_chat_service.request.UpdateStoreRequest;
import com.Nexustart.Naxi_chat_service.response.data.CreateStoreResponseBody;
import com.Nexustart.Naxi_chat_service.response.data.GetAllStoreResponseBody;
import com.google.genai.Pager;
import com.google.genai.types.Document;
import com.google.genai.types.FileSearchStore;
import org.apache.coyote.BadRequestException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

public interface DataService {

    void uploadCompanyDocument(String storeId,MultipartFile multipartFile, DocumentUploadMeta documentUploadMeta) throws IOException;

    GetAllStoreResponseBody getAllStores();

    Pager<Document> getFilesByStore(String storeResourceId);

    void deleteStore(String storeResourceId);


    @Transactional
    void updateStore(UpdateStoreRequest updateRequest);

    void deleteAllFiles(String storeResourceId);

    void deleteDocument(String storeId, String documentId);
    CreateStoreResponseBody createStore(AddStoreRequestBody addStoreRequestBody) throws BadRequestException;

    Document getDocument(String storeId, String documentId);

    void replaceDocumentContent(String storeId, String oldDocumentId, MultipartFile newFile, DocumentUploadMeta meta) throws IOException;
}
