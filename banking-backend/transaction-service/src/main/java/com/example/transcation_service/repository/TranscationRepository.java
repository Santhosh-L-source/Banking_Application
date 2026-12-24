package com.example.transcation_service.repository;

import com.example.transcation_service.entity.Transcation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TranscationRepository extends JpaRepository<Transcation, Long> {
    List<Transcation> findByFromAccountIdOrToAccountId(Long fromAccountId, Long toAccountId);
}

