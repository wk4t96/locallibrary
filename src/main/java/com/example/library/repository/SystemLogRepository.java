package com.example.library.repository;

import com.example.library.model.SystemLogModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Repository
public interface SystemLogRepository extends JpaRepository<SystemLogModel, Long> {

        Page<SystemLogModel> findAllByOrderByCreatedAtDesc(Pageable pageable);

        java.util.List<SystemLogModel> findByOperationAndDetailsContainingOrderByCreatedAtDesc(String operation,
                        String email);

        java.util.List<SystemLogModel> findFirst25ByLogTypeOrderByCreatedAtDesc(String logType);

        org.springframework.data.domain.Page<SystemLogModel> findByLogTypeOrderByCreatedAtDesc(String logType,
                        org.springframework.data.domain.Pageable pageable);

        long countByLogType(String logType);

        SystemLogModel findTopByLogTypeOrderByCreatedAtAsc(String logType);

        @org.springframework.data.jpa.repository.Query("SELECT l FROM SystemLogModel l WHERE l.logType = :logType AND "
                        +
                        "(LOWER(l.adminUsername) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                        "LOWER(l.operation) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                        "LOWER(l.details) LIKE LOWER(CONCAT('%', :search, '%'))) " +
                        "ORDER BY l.createdAt DESC")
        org.springframework.data.domain.Page<SystemLogModel> findByLogTypeAndSearchTerm(
                        @org.springframework.data.repository.query.Param("logType") String logType,
                        @org.springframework.data.repository.query.Param("search") String search,
                        org.springframework.data.domain.Pageable pageable);
}
