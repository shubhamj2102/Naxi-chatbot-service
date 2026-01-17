package com.Nexustart.Naxi_chat_service.services.impl;

import com.Nexustart.Naxi_chat_service.request.DocumentUploadMeta;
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.StreamSupport;

@Service
public class DataServiceImpl implements DataService {

    private static final String DEFAULT_STORE_NAME = "nexusStart-onboarding-knowledge-base";
    private static final String STORE_NAME_PREFIX = "fileSearchStores/%s";

    private static final String DEFAULT_PUBLIC_ROLE = "PUBLIC";
    private static final String DEFAULT_ANY_STATUS  = "ANY";
    public static final String FILE_SEARCH_STORES = "fileSearchStores/";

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
    public void uploadCompanyDocument(
            MultipartFile multipartFile,
            String displayName,
            String storeId,
            Collection<String> allowedStatuses
    ) throws IOException {

        // ====== Constants for defaults ======

        // ====== 1) Create a temp file safely ======
        // Use a random temp file; don't rely on original filename for disk I/O
        Path tempDir = Files.createTempDirectory("naxi_uploads_");
        String ext = "";
        String originalName = multipartFile.getOriginalFilename();
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.')); // keep extension if present
        }
        Path tempPath = Files.createTempFile(tempDir, "doc_", ext);
        File tempFile = tempPath.toFile();

        try {
            // ====== 2) Transfer bytes ======
            multipartFile.transferTo(tempFile);

            // ====== 3) Pick or create the store ======
            String storeResourceId = StringUtils.hasText(storeId)
                    ? FILE_SEARCH_STORES +storeId
                    : getOrCreateStore(DEFAULT_STORE_NAME); // e.g., "fileSearchStores/xxxx"

            // ====== 4) Build metadata list (ALWAYS include defaults) ======


            // allowed_status: use provided list or default ["ANY"]
            List<String> statuses = (allowedStatuses != null && !allowedStatuses.isEmpty())
                    ? List.copyOf(allowedStatuses)
                    : List.of(DEFAULT_ANY_STATUS);



            // ====== 5) Best-effort MIME type ======
            String mimeType = multipartFile.getContentType();
            if (!org.springframework.util.StringUtils.hasText(mimeType)) {
                try {
                    mimeType = Files.probeContentType(tempPath);
                } catch (Exception ignored) {}
            }

            // ====== 6) Build upload config (display name + metadata + mime) ======
            String effectiveDisplayName =
                    StringUtils.hasText(displayName)
                            ? displayName
                            : (StringUtils.hasText(originalName) ? originalName : tempFile.getName());

            UploadToFileSearchStoreConfig.Builder cfg = UploadToFileSearchStoreConfig.builder()
                    .displayName(effectiveDisplayName);

            for (String status : statuses) {
                cfg.customMetadata(
                        CustomMetadata.builder()
                                .key("allowed_status")
                                .stringValue(status) // Use stringValue for better compatibility with current filters
                                .build()
                );
            }

            if (StringUtils.hasText(mimeType)) {
                cfg.mimeType(mimeType);
            }

            // ====== 7) Upload ======
            client.fileSearchStores.uploadToFileSearchStore(
                    storeResourceId,
                    tempFile.getAbsolutePath(),
                    cfg.build()
            );

        } finally {
            // ====== 8) Cleanup ======
            try { Files.deleteIfExists(tempPath); } catch (Exception ignored) {}
            try { Files.deleteIfExists(tempDir); } catch (Exception ignored) {}
        }
    }


    @Override
    public List<FileSearchStore> getAllStores() {
        ListFileSearchStoresConfig config = ListFileSearchStoresConfig.builder().pageSize(20).build();
         Pager<FileSearchStore> pager = client.fileSearchStores.list(config);
        List<FileSearchStore> all = new ArrayList<>();
        for (FileSearchStore s : pager) {
            all.add(s);
        }
        return all;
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
    public void replaceDocumentContent(String storeId, String oldDocumentId, MultipartFile newFile, DocumentUploadMeta meta) throws IOException {
        // 1. Delete the old version
        this.deleteDocument(storeId, oldDocumentId);

        // Normalize lists
        List<String> allowedStatuses = meta.allowedStatuses() == null ? List.of() : meta.allowedStatuses();
        // 2. Upload the new version
        // (This will generate a NEW documentId)
        this.uploadCompanyDocument(newFile, meta.displayName(),storeId,allowedStatuses);
    }
}
