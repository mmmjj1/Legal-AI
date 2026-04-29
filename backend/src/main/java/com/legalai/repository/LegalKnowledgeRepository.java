package com.legalai.repository;

import com.legalai.model.LegalKnowledge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface LegalKnowledgeRepository extends JpaRepository<LegalKnowledge, String> {
    List<LegalKnowledge> findByCategory(String category);

    List<LegalKnowledge> findByType(LegalKnowledge.KnowledgeType type);

    @Query("SELECT lk FROM LegalKnowledge lk WHERE " +
           "LOWER(lk.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(lk.content) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(lk.tags) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<LegalKnowledge> searchByKeyword(@Param("keyword") String keyword);

    List<LegalKnowledge> findByCategoryIn(List<String> categories);
}
