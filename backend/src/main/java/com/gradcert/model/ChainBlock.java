package com.gradcert.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "chain_block")
@Data
@NoArgsConstructor
public class ChainBlock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "block_index", nullable = false)
    private Long blockIndex;

    @Column(length = 64, nullable = false)
    private String prevHash;

    @Column(name = "block_timestamp", nullable = false)
    private Long timestamp;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String data;

    @Column(length = 64, nullable = false)
    private String hash;

    /** 篡改演示前的原始数据，用于恢复 */
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String originalData;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String consensus;

    private Long certId;
    private String certNo;
    private String operator;
    private LocalDateTime createdAt = LocalDateTime.now();
}
