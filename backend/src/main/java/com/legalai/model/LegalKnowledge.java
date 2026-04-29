package com.legalai.model;

import javax.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;
import java.time.LocalDateTime;

@Entity
@Table(name = "legal_knowledge", indexes = {
    @Index(name = "idx_category", columnList = "category"),
    @Index(name = "idx_law_id", columnList = "lawId")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LegalKnowledge {
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private String id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private KnowledgeType type;

    @Column(nullable = false)
    private String category;

    @Column
    private String lawId;

    @Column
    private String publishDate;

    @Column(columnDefinition = "TEXT")
    private String tags;

    @Column(columnDefinition = "TEXT")
    private String embedding;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public enum KnowledgeType {
        LAW, REGULATION, JUDICIAL_INTERPRETATION, GUIDING_CASE, LEGAL_OPINION
    }
}
