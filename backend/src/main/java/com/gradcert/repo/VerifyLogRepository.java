package com.gradcert.repo;

import com.gradcert.model.VerifyLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VerifyLogRepository extends JpaRepository<VerifyLog, Long> {
    List<VerifyLog> findAllByOrderByIdDesc();

    List<VerifyLog> findByVerifierOrderByIdDesc(String verifier);

    List<VerifyLog> findByCertNoOrderByIdDesc(String certNo);

    long countByResult(String result);
}
