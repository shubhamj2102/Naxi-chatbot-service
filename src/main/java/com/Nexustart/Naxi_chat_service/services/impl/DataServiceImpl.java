package com.Nexustart.Naxi_chat_service.services.impl;

import com.Nexustart.Naxi_chat_service.services.DataService;
import com.google.genai.Client;
import com.google.genai.Pager;
import com.google.genai.types.*;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

@Service
public class DataServiceImpl implements DataService {

    private static final String STORE_NAME = "nexusStart-onboarding-knowledge-base";
    private static final String STORE_NAME_PREFIX = "fileSearchStores/%s";
    private final Client client;

    public DataServiceImpl(Client client) {
        this.client = client;
    }

    @Override
    public void uploadCompanyDocument(MultipartFile multipartFile, String displayName) throws IOException {
        // 1. Create a temporary file on your system
        Path tempDir = Files.createTempDirectory("naxi_uploads");
        File tempFile = new File(tempDir.toFile(), Objects.requireNonNull(multipartFile.getOriginalFilename()));

        // 2. Transfer the uploaded bytes to this physical file
        multipartFile.transferTo(tempFile);

        // 3. Use the existing Gemini logic with the temporary path
        String storeResourceId = getOrCreateStore(STORE_NAME);

        client.fileSearchStores.uploadToFileSearchStore(
                storeResourceId,            // 1. The Google Resource ID (String)
                tempFile.getAbsolutePath(), // 2. The local path to the file (String)
                UploadToFileSearchStoreConfig.builder()
                        .displayName(displayName)
                        .build()
        );

        // 4. Cleanup: Delete the temp file after upload
        tempFile.delete();
    }

    private String getOrCreateStore(String storeName) {
        // List existing stores to see if our knowledge base is already there
        for (FileSearchStore existing : client.fileSearchStores.list(null)) {

            if(existing.displayName().isPresent()){
                var displayName=existing.displayName().get();
                if (storeName.equals(displayName)) {
                    if(existing.name().isPresent()){
                        return existing.name().get();
                    }
                }
            }

        }

        // Otherwise, create it
        CreateFileSearchStoreConfig config = CreateFileSearchStoreConfig.builder()
                .displayName(storeName)
                .build();

        FileSearchStore newStore = client.fileSearchStores.create(config);
        return newStore.name().isPresent()?newStore.name().get():null;
    }

    @Override
    public Pager<FileSearchStore> getAllStores() {
        // client.fileSearchStores.list(config) returns a List of all stores for your API Key
        return client.fileSearchStores.list(null);
    }

    @Override
    public Pager<Document> getFilesByStore(String storeResourceId) {
        // client.fileSearchStores.documents.list(storeName, config)
        // 'storeResourceId' is the xxx in "fileSearchStores/xxx" string
        String storeName = getStoreName(storeResourceId);
        return client.fileSearchStores.documents.list(storeName, null);
    }

    @Override
    public void deleteStore(String storeResourceId) {
        // Set force=true to delete the store even if it contains documents
        DeleteFileSearchStoreConfig config = DeleteFileSearchStoreConfig.builder()
                .force(true)
                .build();
        String storeName = getStoreName(storeResourceId);
        client.fileSearchStores.delete(storeName, config);
        System.out.println("Deleted entire store: " + storeResourceId);
    }

    @Override
    public void deleteAllFiles(String storeResourceId) {
        // The API doesn't have a single "delete all" method for documents.
        // We list and then delete each one.
        String storeName = getStoreName(storeResourceId);
        DeleteDocumentConfig config = DeleteDocumentConfig.builder()
                .force(true)
                .build();
        Pager<Document> documents = client.fileSearchStores.documents.list(storeName, null);

        for (Document doc : documents) {
            client.fileSearchStores.documents.delete(doc.name().get(), config);
        }
        System.out.println("All files deleted from store: " + storeResourceId);
    }

    @NotNull
    private static String getStoreName(String storeResourceId) {
        return String.format(STORE_NAME_PREFIX, storeResourceId);
    }

    @Override
    public void deleteDocument(String storeId, String documentId) {
         var documentResourceName= getDocumentResourceName(storeId, documentId);
        // Use the DeleteDocumentConfig to set force=true
        DeleteDocumentConfig config = DeleteDocumentConfig.builder()
                .force(true)
                .build();
        client.fileSearchStores.documents.delete(documentResourceName, config);
        System.out.println("Deleted document: " + documentResourceName);
    }

    @NotNull
    private static String getDocumentResourceName(String storeId, String documentId) {
        return String.format("fileSearchStores/%s/documents/%s", storeId, documentId);
    }
}
