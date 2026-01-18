package com.Nexustart.Naxi_chat_service.repository;

import com.Nexustart.Naxi_chat_service.entity.GeminiStoreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GeminiStoreRepository extends JpaRepository<GeminiStoreEntity, Long> {

    @Query("SELECT DISTINCT s.storeId FROM GeminiStoreEntity s JOIN s.allowedStatuses status " +
            "WHERE status = :userStatus OR status = 'ANY'")
    List<String> findStoreIdsByStatus(@Param("userStatus") String userStatus);

    // This method is automatically implemented by Spring Data JPA
    boolean existsByDisplayName(String displayName);

    // Derived delete query
    void deleteByStoreId(String storeId);

    // Find the store to check for existence
    Optional<GeminiStoreEntity> findByStoreId(String storeId);
}