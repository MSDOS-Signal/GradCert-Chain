package com.gradcert.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cert_record", indexes = {
        @Index(name = "idx_cert_no", columnList = "certNo"),
        @Index(name = "idx_cert_hash", columnList = "fileHash")
})
@Data
@NoArgsConstructor
public class CertRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String certNo;

    private String studentName;
    private String studentNo;
    private String major;
    private String degree;
    private String graduateDate;

    @Column(length = 500)
    private String filePath;
    private String fileName;

    @Column(length = 64)
    private String fileHash;

    /** pending / approved / rejected / revoked */
    @Column(nullable = false, length = 20)
    private String status = "pending";

    @Column(length = 500)
    private String rejectReason;

    @Column(length = 500)
    private String revokeReason;

    private Integer version = 1;
    private Long prevVersionId;
    private LocalDate validUntil;

    private Long ownerId;
    private String ownerName;

    private Long blockIndex;
    @Column(length = 64)
    private String chainHash;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();
}
