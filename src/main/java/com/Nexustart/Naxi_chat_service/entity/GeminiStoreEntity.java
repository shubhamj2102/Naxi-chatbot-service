package com.Nexustart.Naxi_chat_service.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.Set;

@Entity
@Table(name = "gemini_stores")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GeminiStoreEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String storeId; // e.g., "fileSearchStores/xxxx-yyyy"

    @Column(nullable = false)
    private String displayName; // e.g., "Joined Only Store"

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "store_allowed_statuses", joinColumns = @JoinColumn(name = "store_id"))
    @Column(name = "status")
    private Set<String> allowedStatuses; // e.g., ["JOINED", "ANY"]
}