package com.gradcert.repo;

import com.gradcert.model.CertRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertRecordRepository extends JpaRepository<CertRecord, Long> {
    List<CertRecord> findAllByOrderByIdDesc();

    List<CertRecord> findByOwnerIdOrderByIdDesc(Long ownerId);

    List<CertRecord> findByStatusOrderByIdDesc(String status);

    Optional<CertRecord> findByCertNo(String certNo);

    Optional<CertRecord> findFirstByCertNoOrderByVersionDesc(String certNo);

    Optional<CertRecord> findFirstByFileHashAndStatus(String fileHash, String status);

    List<CertRecord> findByFileHash(String fileHash);

    List<CertRecord> findByPrevVersionId(Long prevVersionId);

    long countByStatus(String status);

    List<CertRecord> findByValidUntilBetween(java.time.LocalDate a, java.time.LocalDate b);

    List<CertRecord> findByStudentNameContainingOrCertNoContainingOrderByIdDesc(String a, String b);
}
