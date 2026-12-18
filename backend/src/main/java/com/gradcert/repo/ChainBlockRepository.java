package com.gradcert.repo;

import com.gradcert.model.ChainBlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChainBlockRepository extends JpaRepository<ChainBlock, Long> {
    List<ChainBlock> findAllByOrderByBlockIndexAsc();

    Optional<ChainBlock> findFirstByOrderByBlockIndexDesc();

    Optional<ChainBlock> findByBlockIndex(Long blockIndex);

    Optional<ChainBlock> findFirstByCertIdOrderByBlockIndexDesc(Long certId);

    long count();
}
