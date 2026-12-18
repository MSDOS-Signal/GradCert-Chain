package com.gradcert.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "verify_log")
@Data
@NoArgsConstructor
public class VerifyLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String certNo;
    private String method;      // CERT_NO / QR / CHAIN_HASH / FILE_HASH
    private String result;      // VALID / INVALID / NOT_FOUND
    private String verifier;
    private String verifierRole;
    private String ip;

    @Column(length = 1000)
    private String summary;

    private Long certId;
    private LocalDateTime createdAt = LocalDateTime.now();
}
