package com.Nexustart.Naxi_chat_service.controllers;

import com.Nexustart.Naxi_chat_service.common.dto.DocumentInfo;
import com.Nexustart.Naxi_chat_service.request.AddStoreRequestBody;
import com.Nexustart.Naxi_chat_service.request.DocumentUploadMeta;
import com.Nexustart.Naxi_chat_service.request.UpdateStoreRequest;
import com.Nexustart.Naxi_chat_service.response.data.CreateStoreResponseBody;
import com.Nexustart.Naxi_chat_service.response.data.DocumentInfoResponseBody;
import com.Nexustart.Naxi_chat_service.response.data.GetAllStoreResponseBody;
import com.Nexustart.Naxi_chat_service.response.data.AllowedStatusListResponse;
import com.Nexustart.Naxi_chat_service.services.DataService;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Objects;

@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("api/v1/naxi/data")
public class DataController {

    @Autowired
    private DataService dataService;

    // =============  store management ===================

    @PostMapping("/stores/add")
    public ResponseEntity<CreateStoreResponseBody> createNewStore(@RequestBody AddStoreRequestBody addStoreRequestBody) throws BadRequestException {
        CreateStoreResponseBody createStoreResponseBody = dataService.createStore(addStoreRequestBody);
        return ResponseEntity.ok(createStoreResponseBody);
    }


    @PutMapping("/stores/update")
    public ResponseEntity<String> updateStore(@RequestBody UpdateStoreRequest updateStoreRequest) {
        dataService.updateStore(updateStoreRequest);
        return ResponseEntity.ok("store updated successfully");
    }

    @GetMapping("/allowed-statuses")
    public ResponseEntity<AllowedStatusListResponse> getAllowedStatuses() {
        return ResponseEntity.ok(dataService.getAllowedStatuses());
    }

    @GetMapping("stores/all")
    public ResponseEntity<GetAllStoreResponseBody> getAllStores(

    ) {
        var stores = dataService.getAllStores();
        return ResponseEntity.ok(stores);
    }

    @DeleteMapping("stores/{storeId}")
    public ResponseEntity<String> deleteStore(
            @PathVariable String storeId
    ) {
        dataService.deleteStore(storeId);
        var response = String.format("The store %s is deleted", String.format("fileSearchStores/%s", storeId));
        return ResponseEntity.ok(response);
    }


    //  ========== Documents management

    @PostMapping(
            value = "stores/{storeId}/document/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<String> uploadKnowledgeDocument(
            @PathVariable("storeId") String storeId, // Gets the ID from the URL
            @RequestPart("file") MultipartFile file, // Gets the actual file
            @RequestPart("meta") DocumentUploadMeta metadata // Gets a JSON part
    ) throws IOException {


        String displayName=Objects.nonNull(metadata)? metadata.displayName() : "";

        dataService.uploadCompanyDocument(
                storeId,
                file,
                 metadata
        );

        return ResponseEntity.ok("File uploaded and indexed successfully: " + displayName);
    }




    @GetMapping("documents/{storeId}")
    public ResponseEntity<DocumentInfoResponseBody> getDocumentByStoreId(
            @PathVariable String storeId
    ) {
        var documents = dataService.getFilesByStore(storeId);
        return ResponseEntity.ok(documents);
    }



    @DeleteMapping("stores/{storeId}/documents/all")
    public ResponseEntity<String> deleteAllFiles(
            @PathVariable String storeId
    ) {
        dataService.deleteAllFiles(storeId);
        var response = String.format("All files have been deleted for store %s", String.format("fileSearchStores/%s", storeId));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("stores/{storeId}/documents/{documentId}")
    public ResponseEntity<String> deleteDocument(

            @PathVariable String storeId, @PathVariable String documentId
    ) {
        dataService.deleteDocument(storeId, documentId);
        var response = String.format("file- %s has been deleted for store- %s", documentId,String.format("fileSearchStores/%s", storeId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/stores/{storeId}/documents/{documentId}")
    public ResponseEntity<DocumentInfo> getDocumentDetails(
            @PathVariable("storeId") String storeId,
            @PathVariable("documentId") String documentId) {
        DocumentInfo doc = dataService.getDocument(storeId, documentId);
        return ResponseEntity.ok(doc);
    }


    @PutMapping(
            value = "/stores/{storeId}/documents/{documentId}/replace",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<String> replaceDocument(
            @PathVariable("storeId") String storeId,
            @PathVariable("documentId") String documentId,
            @RequestPart("file") MultipartFile file,
            @RequestPart("meta") DocumentUploadMeta meta
    ) throws IOException {
        // Call your service logic
        dataService.replaceDocumentContent(
                storeId,
                documentId,
                file,
                meta
        );

        return ResponseEntity.ok(
                "Document " + documentId + " in store " + storeId +
                        " has been replaced successfully with display name: " + meta.displayName()
        );
    }

}
