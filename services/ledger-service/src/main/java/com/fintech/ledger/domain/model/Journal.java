package com.fintech.ledger.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "journals")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Journal {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    private String description;
    
    @Column(name = "reference_id", unique = true, nullable = false)
    private String referenceId;
    
    @Column(name = "reference_type", nullable = false)
    private String referenceType;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JournalStatus status;
    
    @Column(name = "total_amount", nullable = false)
    private BigDecimal totalAmount;
    
    @Column(nullable = false)
    private String currency;
    
    @Column(name = "posted_at")
    private Instant postedAt;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<LedgerEntry> entries = new ArrayList<>();
    
    public void addEntry(LedgerEntry entry) {
        entries.add(entry);
        entry.setJournal(this);
    }
}
