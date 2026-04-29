package com.legalai.init;

import com.legalai.model.LegalKnowledge;
import com.legalai.repository.LegalKnowledgeRepository;
import com.legalai.rag.VectorStore;
import com.legalai.rag.VectorDocument;
import com.legalai.rag.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class KnowledgeBaseInitializer implements CommandLineRunner {

    private final LegalKnowledgeRepository knowledgeRepository;
    private final VectorStore vectorStore;
    private final EmbeddingService embeddingService;

    @Override
    public void run(String... args) {
        if (knowledgeRepository.count() > 0) {
            log.info("Knowledge base already initialized, {} records", knowledgeRepository.count());
            loadExistingToVectorStore();
            return;
        }

        log.info("Initializing legal knowledge base...");
        seedKnowledgeBase();
        loadExistingToVectorStore();
        log.info("Knowledge base initialized, {} records", knowledgeRepository.count());
    }

    private void seedKnowledgeBase() {
        List<LegalKnowledge> seeds = Arrays.asList(
                createKnowledge("Civil Code - Contract Part - Article 577",
                        "Where a party fails to perform its contractual obligations or performs them in a manner inconsistent with the agreement, it shall bear default liability such as continuing performance, taking remedial measures, or compensating for losses.",
                        LegalKnowledge.KnowledgeType.LAW, "Civil Law - Contract", "Civil Code Art.577"),

                createKnowledge("Civil Code - Contract Part - Article 563",
                        "A party may rescind a contract under any of the following circumstances: (1) force majeure makes it impossible to achieve the purpose of the contract; (2) before the expiration of the performance period, one party expressly states or indicates by its conduct that it will not perform its main obligations; (3) one party delays performance of its main obligations and still fails to perform within a reasonable period after being urged; (4) one party delays performance or commits other breaches making it impossible to achieve the purpose of the contract; (5) other circumstances provided by law.",
                        LegalKnowledge.KnowledgeType.LAW, "Civil Law - Contract", "Civil Code Art.563"),

                createKnowledge("Civil Code - Tort Liability Part - Article 1165",
                        "Where an actor through fault infringes upon the civil rights and interests of another person and causes damage, the actor shall bear tort liability. Where the actor is presumed to be at fault according to law and cannot prove that it is not at fault, it shall bear tort liability.",
                        LegalKnowledge.KnowledgeType.LAW, "Civil Law - Tort", "Civil Code Art.1165"),

                createKnowledge("Civil Code - Tort Liability Part - Article 1179",
                        "Where a person causes personal injury to another, compensation shall be made for reasonable expenses incurred for treatment and rehabilitation, such as medical expenses, nursing fees, transportation costs, nutrition expenses, and hospital food subsidies, as well as reduced income due to lost work time. If disability is caused, compensation shall also include assistive device fees and disability compensation; if death is caused, funeral expenses and death compensation shall also be paid.",
                        LegalKnowledge.KnowledgeType.LAW, "Civil Law - Tort", "Civil Code Art.1179"),

                createKnowledge("Civil Code - Marriage and Family Part - Article 1079",
                        "If one spouse requests a divorce, the relevant organization may conduct mediation or the spouse may directly file a divorce lawsuit with the people's court. When hearing a divorce case, the people's court shall conduct mediation; if the relationship has truly broken down and mediation is ineffective, the divorce shall be granted.",
                        LegalKnowledge.KnowledgeType.LAW, "Civil Law - Marriage", "Civil Code Art.1079"),

                createKnowledge("Labor Contract Law - Article 47",
                        "Economic compensation shall be paid to the worker at the rate of one month's wages for each full year of service. For a period of six months or more but less than one year, it shall be calculated as one year; for a period of less than six months, economic compensation of half a month's wages shall be paid.",
                        LegalKnowledge.KnowledgeType.LAW, "Labor Law", "Labor Contract Law Art.47"),

                createKnowledge("Labor Contract Law - Article 87",
                        "Where an employer dissolves or terminates a labor contract in violation of this Law, it shall pay compensation to the worker at twice the rate of economic compensation as prescribed in Article 47 of this Law.",
                        LegalKnowledge.KnowledgeType.LAW, "Labor Law", "Labor Contract Law Art.87"),

                createKnowledge("Consumer Protection Law - Article 55",
                        "Where a business operator commits fraud in providing goods or services, it shall increase compensation for the losses incurred at the consumer's request. The increased compensation shall be three times the price of the goods or services purchased. Where the increased compensation is less than 500 yuan, it shall be 500 yuan.",
                        LegalKnowledge.KnowledgeType.LAW, "Economic Law - Consumer", "Consumer Protection Law Art.55"),

                createKnowledge("SPC Judicial Interpretation on Private Lending (2020) - Article 25",
                        "Where the lender requests the borrower to pay interest at the contractual rate, the people's court shall support it, except where the agreed interest rate exceeds four times the one-year loan prime rate (LPR) at the time the contract was formed.",
                        LegalKnowledge.KnowledgeType.JUDICIAL_INTERPRETATION, "Civil Law - Lending", "SPC Interpretation Art.25"),

                createKnowledge("Guiding Case - Contract Breach Compensation",
                        "In a contract breach compensation dispute, the court held: the breaching party shall compensate not only for direct losses but also for lost profits caused by the breach, provided such losses do not exceed what the breaching party foresaw or should have foreseen at the time of contracting. This case clarifies the standard of the foreseeability rule in contract law.",
                        LegalKnowledge.KnowledgeType.GUIDING_CASE, "Civil Law - Contract", "Guiding Case - Contract Breach"),

                createKnowledge("Criminal Law - Article 264",
                        "Whoever steals a relatively large amount of public or private property, or commits theft multiple times, enters a dwelling to steal, carries a weapon during theft, or pickpockets, shall be sentenced to fixed-term imprisonment of not more than three years, criminal detention, or control, and a fine or solely a fine.",
                        LegalKnowledge.KnowledgeType.LAW, "Criminal Law - Property", "Criminal Law Art.264"),

                createKnowledge("Copyright Law - Article 54",
                        "Where copyright or related rights are infringed, the infringer shall compensate based on the actual losses suffered by the rights holder or the illegal gains obtained by the infringer; where the actual losses or illegal gains are difficult to calculate, compensation may be determined by reference to the royalties for such rights.",
                        LegalKnowledge.KnowledgeType.LAW, "Intellectual Property", "Copyright Law Art.54")
        );

        knowledgeRepository.saveAll(seeds);
    }

    private LegalKnowledge createKnowledge(String title, String content,
                                            LegalKnowledge.KnowledgeType type,
                                            String category, String lawId) {
        return LegalKnowledge.builder()
                .title(title)
                .content(content)
                .type(type)
                .category(category)
                .lawId(lawId)
                .tags(category)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private void loadExistingToVectorStore() {
        List<LegalKnowledge> all = knowledgeRepository.findAll();
        for (LegalKnowledge lk : all) {
            try {
                float[] embedding = embeddingService.embed(lk.getTitle() + " " + lk.getContent());
                VectorDocument doc = new VectorDocument(
                        lk.getId(),
                        lk.getTitle(),
                        lk.getContent(),
                        lk.getCategory(),
                        lk.getType().name(),
                        Arrays.asList(lk.getTags() != null ? lk.getTags().split(",") : new String[0]),
                        embedding
                );
                vectorStore.addDocument(doc);
            } catch (Exception e) {
                log.warn("Failed to create vector embedding: {} - {}", lk.getTitle(), e.getMessage());
            }
        }
        log.info("Loaded {} records into vector store", vectorStore.size());
    }
}
