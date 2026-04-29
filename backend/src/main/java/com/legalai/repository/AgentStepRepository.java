package com.legalai.repository;

import com.legalai.model.AgentStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AgentStepRepository extends JpaRepository<AgentStep, String> {
    List<AgentStep> findByAnalysisIdOrderByStepOrderAsc(String analysisId);
    void deleteByAnalysisId(String analysisId);
}
