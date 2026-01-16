package com.Nexustart.Naxi_chat_service.controllers;

import com.Nexustart.Naxi_chat_service.response.data.CreateStoreResponseBody;
import com.Nexustart.Naxi_chat_service.services.DataService;
import com.google.genai.Pager;
import com.google.genai.types.Document;
import com.google.genai.types.FileSearchStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("api/v1/naxi/data")
public class DataController {

    @Autowired
    private DataService dataService;


    @PostMapping(value = "/document/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadKnowledgeDocument(
            @RequestHeader("X-User-ID") String userId,
            @RequestHeader("X-Session-ID") String sessionId,
            @RequestPart("file") MultipartFile file,        // The actual file
            @RequestParam("displayName") String displayName, // The label
            @RequestParam(required = false) String storeId
    ) throws IOException {
        dataService.uploadCompanyDocument(file, displayName,storeId);
        return ResponseEntity.ok("File uploaded and indexed: " + displayName);
    }

    @GetMapping("stores/all")
    public ResponseEntity<Pager<FileSearchStore>> getAllStores(
            @RequestHeader("X-User-ID") String userId,
            @RequestHeader("X-Session-ID") String sessionId
    ) {
        var stores = dataService.getAllStores();
        return ResponseEntity.ok(stores);
    }

    @GetMapping("documents/{storeId}")
    public ResponseEntity<Pager<Document>> getDocumentByStoreId(
            @RequestHeader("X-User-ID") String userId,
            @RequestHeader("X-Session-ID") String sessionId,
            @PathVariable String storeId
    ) {
        var documents = dataService.getFilesByStore(storeId);
        return ResponseEntity.ok(documents);
    }

    @DeleteMapping("stores/{storeId}")
    public ResponseEntity<String> deleteStore(
            @RequestHeader("X-User-ID") String userId,
            @RequestHeader("X-Session-ID") String sessionId,
            @PathVariable String storeId
    ) {
        dataService.deleteStore(storeId);
        var response = String.format("The store %s is deleted", String.format("fileSearchStores/%s", storeId));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("stores/{storeId}/files/all")
    public ResponseEntity<String> deleteAllFiles(
            @RequestHeader("X-User-ID") String userId,
            @RequestHeader("X-Session-ID") String sessionId,
            @PathVariable String storeId
    ) {
        dataService.deleteAllFiles(storeId);
        var response = String.format("All files have been deleted for store %s", String.format("fileSearchStores/%s", storeId));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("stores/{storeId}/documents/{documentId}")
    public ResponseEntity<String> deleteDocument(
            @RequestHeader("X-User-ID") String userId,
            @RequestHeader("X-Session-ID") String sessionId,
            @PathVariable String storeId, @PathVariable String documentId
    ) {
        dataService.deleteDocument(storeId, documentId);
        var response = String.format("file- %s has been deleted for store- %s", documentId,String.format("fileSearchStores/%s", storeId));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/stores/add")
    public ResponseEntity<CreateStoreResponseBody> createNewStore(@RequestParam("displayName") String displayName) {
        CreateStoreResponseBody createStoreResponseBody = dataService.createStore(displayName);
        return ResponseEntity.ok(createStoreResponseBody);
    }

    @GetMapping("/stores/{storeId}/documents/{documentId}")
    public ResponseEntity<Document> getDocumentDetails(
            @PathVariable("storeId") String storeId,
            @PathVariable("documentId") String documentId) {
        Document doc = dataService.getDocument(storeId, documentId);
        return ResponseEntity.ok(doc);
    }

    @PutMapping(value = "/stores/{storeId}/documents/{documentId}/replace", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> replaceDocument(
            @PathVariable("storeId") String storeId,
            @PathVariable("documentId") String documentId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("displayName") String displayName
    ) throws IOException {
        // This calls the service logic you provided
        dataService.replaceDocumentContent(storeId, documentId, file, displayName);
        return ResponseEntity.ok("Document " + documentId + " has been replaced with a new version: " + displayName);
    }
}
