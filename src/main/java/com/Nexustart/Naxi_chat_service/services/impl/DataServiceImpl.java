package com.Nexustart.Naxi_chat_service.services.impl;

import com.Nexustart.Naxi_chat_service.response.data.CreateStoreResponseBody;
import com.Nexustart.Naxi_chat_service.services.DataService;
import com.google.genai.Client;
import com.google.genai.Pager;
import com.google.genai.types.*;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.stream.StreamSupport;

@Service
public class DataServiceImpl implements DataService {

    private static final String DEFAULT_STORE_NAME = "nexusStart-onboarding-knowledge-base";
    private static final String STORE_NAME_PREFIX = "fileSearchStores/%s";
    private final Client client;

    public DataServiceImpl(Client client) {
        this.client = client;
    }

    @NotNull
    private static String getFullStoreName(String storeResourceId) {
        return String.format(STORE_NAME_PREFIX, storeResourceId);
    }

    @NotNull
    private static String getStoreId(String storeFullName) {
        return storeFullName.substring(storeFullName.lastIndexOf("/") + 1);
    }

    @Override
    public void uploadCompanyDocument(MultipartFile multipartFile, String displayName, String storeId) throws IOException {
        // 1. Create a temporary file on your system
        Path tempDir = Files.createTempDirectory("naxi_uploads");
        File tempFile = new File(tempDir.toFile(), Objects.requireNonNull(multipartFile.getOriginalFilename()));

        // 2. Transfer the uploaded bytes to this physical file
        multipartFile.transferTo(tempFile);

        // 3. Use the existing Gemini logic with the temporary path
        String storeResourceId = StringUtils.hasText(storeId) ? storeId : getOrCreateStore(DEFAULT_STORE_NAME);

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

    @Override
    public Pager<FileSearchStore> getAllStores() {
        // client.fileSearchStores.list(config) returns a List of all stores for your API Key
        return client.fileSearchStores.list(null);
    }

    private String getOrCreateStore(String storeDisplayName) {
        // 1. Get the Pager
        Pager<FileSearchStore> pager = client.fileSearchStores.list(null);

        // 2. Convert Pager (Iterable) to Stream
        return StreamSupport.stream(pager.spliterator(), false)
                .filter(s -> s.displayName().isPresent() && s.displayName().get().equals(storeDisplayName))
                .findFirst()
                .flatMap(FileSearchStore::name)
                .orElseGet(() -> createStoreInternal(storeDisplayName));
    }

    private String createStoreInternal(String displayName) {
        CreateFileSearchStoreConfig config = CreateFileSearchStoreConfig.builder()
                .displayName(displayName)
                .build();
        return client.fileSearchStores.create(config).name().orElse(null);
    }

    @Override
    public Pager<Document> getFilesByStore(String storeResourceId) {
        // client.fileSearchStores.documents.list(storeName, config)
        // 'storeResourceId' is the xxx in "fileSearchStores/xxx" string
        String storeName = getFullStoreName(storeResourceId);
        return client.fileSearchStores.documents.list(storeName, null);
    }

    @Override
    public void deleteStore(String storeResourceId) {
        // Set force=true to delete the store even if it contains documents
        DeleteFileSearchStoreConfig config = DeleteFileSearchStoreConfig.builder()
                .force(true)
                .build();
        client.fileSearchStores.delete(getFullStoreName(storeResourceId), config);
    }

    @Override
    public void deleteAllFiles(String storeId) {
        String storeFullName = getFullStoreName(storeId);
        Pager<Document> documents = client.fileSearchStores.documents.list(storeFullName, null);

        for (Document doc : documents) {
            // Reuse existing logic
            deleteDocumentByFullName(doc.name().get());
        }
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

    private void deleteDocumentByFullName(String fullDocumentName) {
        DeleteDocumentConfig config = DeleteDocumentConfig.builder().force(true).build();
        client.fileSearchStores.documents.delete(fullDocumentName, config);
    }

    @Override
    public CreateStoreResponseBody createStore(String displayName) {
        String fullPath = createStoreInternal(displayName);
        return CreateStoreResponseBody.builder()
                .storeId(getStoreId(fullPath))
                .message("Store created successfully")
                .build();
    }

    @Override
    public Document getDocument(String storeId, String documentId) {
        // 1. Reconstruct the full name: fileSearchStores/xxx/documents/yyy
        String fullDocumentName = getDocumentResourceName(storeId, documentId);

        // 2. Fetch from Gemini
        return client.fileSearchStores.documents.get(fullDocumentName, null);
    }

    @Override
    public void replaceDocumentContent(String storeId, String oldDocumentId, MultipartFile newFile, String displayName) throws IOException {
        // 1. Delete the old version
        this.deleteDocument(storeId, oldDocumentId);

        // 2. Upload the new version
        // (This will generate a NEW documentId)
        this.uploadCompanyDocument(newFile, displayName, storeId);
    }
}
