package com.gradcert.repo;

import com.gradcert.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByUserIdOrderByIdDesc(Long userId);

    long countByUserIdAndIsReadFalse(Long userId);

    List<Message> findByUserIdAndTypeAndCertId(Long userId, String type, Long certId);

    List<Message> findByUserIdAndIsReadFalse(Long userId);
}
