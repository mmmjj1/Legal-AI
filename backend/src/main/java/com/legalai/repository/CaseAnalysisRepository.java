package com.legalai.repository;

import com.legalai.model.CaseAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CaseAnalysisRepository extends JpaRepository<CaseAnalysis, String> {
    List<CaseAnalysis> findAllByOrderByCreatedAtDesc();
    List<CaseAnalysis> findByStatus(CaseAnalysis.AnalysisStatus status);
}
