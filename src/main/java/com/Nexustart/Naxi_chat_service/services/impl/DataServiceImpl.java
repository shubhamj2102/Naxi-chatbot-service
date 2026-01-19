package com.Nexustart.Naxi_chat_service.services.impl;

import com.Nexustart.Naxi_chat_service.common.dto.DocumentInfo;
import com.Nexustart.Naxi_chat_service.common.dto.StoreInfo;
import com.Nexustart.Naxi_chat_service.common.dto.UserStatus;
import com.Nexustart.Naxi_chat_service.entity.GeminiStoreEntity;
import com.Nexustart.Naxi_chat_service.repository.GeminiStoreRepository;
import com.Nexustart.Naxi_chat_service.request.AddStoreRequestBody;
import com.Nexustart.Naxi_chat_service.request.DocumentUploadMeta;
import com.Nexustart.Naxi_chat_service.request.UpdateStoreRequest;
import com.Nexustart.Naxi_chat_service.response.data.CreateStoreResponseBody;
import com.Nexustart.Naxi_chat_service.response.data.DocumentInfoResponseBody;
import com.Nexustart.Naxi_chat_service.response.data.GetAllStoreResponseBody;
import com.Nexustart.Naxi_chat_service.response.data.AllowedStatusListResponse;
import com.Nexustart.Naxi_chat_service.services.DataService;
import com.google.genai.Client;
import com.google.genai.Pager;
import com.google.genai.types.*;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
public class DataServiceImpl implements DataService {


    private static final String STORE_NAME_PREFIX = "fileSearchStores/%s";


    private final Client client;
    private final GeminiStoreRepository geminiStoreRepository;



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
            String storeId, MultipartFile multipartFile, DocumentUploadMeta documentUploadMeta
    ) throws IOException {

        // 1. Determine Display Name: Metadata > Original Name > Default
        String originalName = multipartFile.getOriginalFilename();
        String fileDisplayName = (documentUploadMeta != null && StringUtils.hasText(documentUploadMeta.displayName()))
                ? documentUploadMeta.displayName()
                : (StringUtils.hasText(originalName) ? originalName : "unnamed_document");

        // 2. Resolve Mime Type
        // First, try to get it from the MultipartFile (browser-sent)
        String mimeType = multipartFile.getContentType();

        // If not found or too generic, try to probe based on file extension
        if (!StringUtils.hasText(mimeType) || mimeType.equals("application/octet-stream")) {
            if (StringUtils.hasText(originalName)) {
                mimeType = Files.probeContentType(Path.of(originalName));
            }
        }

        // Fallback to text/plain if still null (Gemini supports .txt, .pdf, etc.)
        if (!StringUtils.hasText(mimeType)) {
            mimeType = "text/plain";
        }

        // 3. Create a safe temp file
        Path tempDir = Files.createTempDirectory("naxi_upload_dir_");
        File tempFile = new File(tempDir.toFile(), fileDisplayName);

        try {
            // 4. Transfer bytes to the temp file
            multipartFile.transferTo(tempFile);

            // 5. Build upload config WITH mimeType
            UploadToFileSearchStoreConfig cfg = UploadToFileSearchStoreConfig.builder()
                    .displayName(fileDisplayName)
                    .mimeType(mimeType) // <--- Mandatory field added here
                    .build();

            // 6. Upload to Gemini File Search Store
            client.fileSearchStores.uploadToFileSearchStore(
                    getFullStoreName(storeId),
                    tempFile.getAbsolutePath(),
                    cfg
            );

        } finally {
            // 7. Final Cleanup
            if (tempFile.exists()) {
                tempFile.delete();
            }
        }
    }

    @Transactional
    @Override
    public GetAllStoreResponseBody getAllStores() {
        // 1. Fetch from Gemini API
        ListFileSearchStoresConfig config = ListFileSearchStoresConfig.builder().pageSize(20).build();
        Pager<FileSearchStore> pager = client.fileSearchStores.list(config);

        List<FileSearchStore> geminiStores = new ArrayList<>();
        pager.forEach(geminiStores::add);

        // 2. Fetch all from DB and create a Lookup Map for performance
        List<GeminiStoreEntity> dbEntities = geminiStoreRepository.findAll();
        Map<String, GeminiStoreEntity> dbMap = dbEntities.stream()
                .collect(Collectors.toMap(GeminiStoreEntity::getStoreId, entity -> entity));

        List<StoreInfo> storeInfoList = new ArrayList<>();
        List<GeminiStoreEntity> missingStoresToSync = new ArrayList<>();

        // 3. Merge Data
        for (FileSearchStore gs : geminiStores) {
            String fullPath = gs.name().orElse("");
            GeminiStoreEntity entity = dbMap.get(fullPath);

            Set<String> statuses;
            if (entity == null) {
                // SYNC LOGIC: Store exists in Gemini but not in our DB
                statuses = new HashSet<>(List.of("ANY"));
                missingStoresToSync.add(GeminiStoreEntity.builder()
                        .storeId(fullPath)
                        .displayName(gs.displayName().orElse("Unnamed"))
                        .allowedStatuses(statuses)
                        .build());
            } else {
                statuses = entity.getAllowedStatuses();
            }

            OffsetDateTime createdAt = gs.createTime()
                    .map(instant -> OffsetDateTime.ofInstant(instant, ZoneOffset.UTC))
                    .orElse(null);

            OffsetDateTime updatedAt = gs.updateTime()
                    .map(instant -> OffsetDateTime.ofInstant(instant, ZoneOffset.UTC))
                    .orElse(null);

            // 4. Build the DTO with merged info
            StoreInfo info = StoreInfo.builder()
                    .storeId(getStoreId(fullPath))
                    .displayName(gs.displayName().orElse("Unnamed"))
                    .createdTime(createdAt)
                    .updatedTime(updatedAt)
                    .activeDocumentCount(Math.toIntExact(gs.activeDocumentsCount().orElse(0L)))
                    .allowedStatuses(statuses) // Now included!
                    .build();

            storeInfoList.add(info);
        }

        // 5. Save missing stores to DB in one batch
        if (!missingStoresToSync.isEmpty()) {
            geminiStoreRepository.saveAll(missingStoresToSync);
        }

        return GetAllStoreResponseBody.builder()
                .storeInfoList(storeInfoList)
                .build();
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
    public DocumentInfoResponseBody getFilesByStore(String storeResourceId) {
        // client.fileSearchStores.documents.list(storeName, config)
        // 'storeResourceId' is the xxx in "fileSearchStores/xxx" string
        String storeName = getFullStoreName(storeResourceId);
        Pager<Document> documents= client.fileSearchStores.documents.list(storeName, null);
        return createDocumentInfoResponseBody(documents, storeResourceId);
    }

    private DocumentInfoResponseBody createDocumentInfoResponseBody(Pager<Document> documentPager, String storeResourceId) {
        List<DocumentInfo> documentList = new ArrayList<>();

        for (Document doc : documentPager) {
            documentList.add(CreateDocumentInfoDto(storeResourceId, doc));
        }

        // 4) Wrap in your response body
        return DocumentInfoResponseBody.builder()
                .documents(documentList)
                .build();
    }

    private static DocumentInfo CreateDocumentInfoDto(String storeResourceId, Document doc) {
        return DocumentInfo.builder()
                .documentId(doc.name()
                        .map(DataServiceImpl::getDocumentId)
                        .orElse("UNKNOWN"))

                .storeId(storeResourceId)
                .displayName(doc.displayName().orElse("Untitled"))
                .state(doc.state().map(state -> state.knownEnum().name()).orElse("UNKNOWN"))
                .sizeBytes(doc.sizeBytes().orElse(0L))
                // Convert Optional<OffsetDateTime> to String if necessary
                .createTime(doc.createTime().map(Instant::toString).orElse(""))
                .updateTime(doc.updateTime().map(Instant::toString).orElse(""))
                .build();
    }

    @NotNull
    private static String getDocumentId(String documentResourceFullName) {
        if (documentResourceFullName == null || documentResourceFullName.isBlank()) {
            return "UNKNOWN";
        }

        int lastSlashIndex = documentResourceFullName.lastIndexOf('/');

        // If a slash is found and it's not the last character
        if (lastSlashIndex != -1 && lastSlashIndex < documentResourceFullName.length() - 1) {
            return documentResourceFullName.substring(lastSlashIndex + 1);
        }

        // Fallback if no slash is found
        return documentResourceFullName;
    }



    @Transactional
    @Override
    public void deleteStore(String storeResourceId) {
        // 1. Get the full resource name (e.g., fileSearchStores/my-id)
        String fullStoreName = getFullStoreName(storeResourceId);

        // 2. Delete from Gemini API
            DeleteFileSearchStoreConfig config = DeleteFileSearchStoreConfig.builder()
                    .force(true)
                    .build();
            client.fileSearchStores.delete(fullStoreName, config);

        // 3. Delete from Local Database
        // This ensures your ChatService doesn't try to use this store anymore
        // 1. Check if the store exists in the local database
        Optional<GeminiStoreEntity> storeOptional = geminiStoreRepository.findByStoreId(fullStoreName);
        if (storeOptional.isPresent()){
            geminiStoreRepository.deleteByStoreId(fullStoreName);
        }
    }

    @Transactional
    @Override
    public void updateStore(UpdateStoreRequest updateRequest) {
        String fullStoreName = getFullStoreName(updateRequest.getStoreId());

        // 1. Fetch existing entity
        GeminiStoreEntity entity = geminiStoreRepository.findByStoreId(fullStoreName)
                .orElseThrow(() -> new RuntimeException("Store not found with ID: " + fullStoreName));

        // 2. Update Display Name if provided
        if (StringUtils.hasText(updateRequest.getStoreDisplayName())) {
            entity.setDisplayName(updateRequest.getStoreDisplayName());
        }

        // 3. Update Allowed Statuses if provided
        if (updateRequest.getAllowedStatus() != null && !updateRequest.getAllowedStatus().isEmpty()) {
            // Clearing and adding handles the @ElementCollection update correctly in Hibernate
            entity.getAllowedStatuses().clear();
            entity.getAllowedStatuses().addAll(updateRequest.getAllowedStatus());
        }

        // 4. Save changes
        geminiStoreRepository.save(entity);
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

    @Transactional // Ensures DB consistency
    @Override
    public CreateStoreResponseBody createStore(AddStoreRequestBody addStoreRequestBody) throws BadRequestException {
        if(Objects.isNull(addStoreRequestBody)){
            throw new BadRequestException("request body can't be null");
        }
        String displayName = addStoreRequestBody.getStoreDisplayName();

        if(!StringUtils.hasText(displayName)){
            throw new BadRequestException("Display name is required");
        }

        // 1. Check if store already exists in DB to prevent duplicates
        if (geminiStoreRepository.existsByDisplayName(displayName)) {
            throw new RuntimeException("Store with this name already exists in the database.");
        }

        // 2. Create in Gemini API
        String fullPath = createStoreInternal(displayName);
        List<String> allowedStatus= addStoreRequestBody.getAllowedStatus();

        // 3. Map to Entity and Save
        GeminiStoreEntity entity = createGeminiStoreEntity(
                fullPath,
               allowedStatus,
                displayName
        );
        geminiStoreRepository.save(entity);

        return CreateStoreResponseBody.builder()
                .storeId(getStoreId(fullPath))
                .message("Store created successfully")
                .build();
    }

    private GeminiStoreEntity createGeminiStoreEntity(String fullPath, List<String> allowedStatus, String storeDisplayName) {
        // Ensure we have a set, defaulting to ["ANY"] if the list is null or empty
        Set<String> statusSet = (allowedStatus == null || allowedStatus.isEmpty())
                ? Set.of("ANY")
                : new HashSet<>(allowedStatus);

        return GeminiStoreEntity.builder()
                .storeId(fullPath)
                .displayName(storeDisplayName)
                .allowedStatuses(statusSet)
                .build();
    }

    @Override
    public DocumentInfo getDocument(String storeId, String documentId) {
        // 1. Reconstruct the full name: fileSearchStores/xxx/documents/yyy
        String fullDocumentName = getDocumentResourceName(storeId, documentId);

        // 2. Fetch from Gemini
        Document document= client.fileSearchStores.documents.get(fullDocumentName, null);
        return CreateDocumentInfoDto(storeId,document);
    }

    @Override
    public void replaceDocumentContent(String storeId, String oldDocumentId, MultipartFile newFile, DocumentUploadMeta meta) throws IOException {
        // 1. Delete the old version
        this.deleteDocument(storeId, oldDocumentId);

        // 2. Upload the new version
        // (This will generate a NEW documentId)
        this.uploadCompanyDocument(storeId, newFile, meta);
    }

    // In ChatServiceImpl.java
    @Override
    public AllowedStatusListResponse getAllowedStatuses() {
        // 1. Get all Enum names as strings
        List<String> statuses = Stream.of(UserStatus.values())
                .map(Enum::name)
                .collect(Collectors.toList());

        // 2. Add "ANY" to the list
        statuses.add("ANY");

        // 3. Return the response DTO
        return AllowedStatusListResponse.builder()
                .allowedStatuses(statuses)
                .build();
    }

}
