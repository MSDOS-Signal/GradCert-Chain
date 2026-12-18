package com.gradcert.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "sys_message")
@Data
@NoArgsConstructor
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String title;

    @Column(length = 1000)
    private String content;

    private String type;   // REVIEW / SYSTEM / EXPIRY
    private boolean isRead = false;
    private Long certId;
    private LocalDateTime createdAt = LocalDateTime.now();
}
