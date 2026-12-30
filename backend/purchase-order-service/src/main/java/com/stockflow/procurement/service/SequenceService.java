package com.stockflow.procurement.service;

import com.stockflow.procurement.entity.ProcurementSequence;
import com.stockflow.procurement.repository.ProcurementSequenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

@Service
public class SequenceService {

    public static final String REQUISITION_SEQ = "PR";
    public static final String PO_SEQ = "PO";
    public static final String GRN_SEQ = "GRN";

    private final ProcurementSequenceRepository sequenceRepo;

    public SequenceService(ProcurementSequenceRepository sequenceRepo) {
        this.sequenceRepo = sequenceRepo;
    }

    @Transactional
    public String nextNumber(String sequenceName, String prefix) {
        ProcurementSequence seq = sequenceRepo.findByNameForUpdate(sequenceName)
                .orElseGet(() -> sequenceRepo.saveAndFlush(new ProcurementSequence(sequenceName, 1L)));
        long next = seq.allocateNext();
        sequenceRepo.save(seq);
        return "%s-%d-%06d".formatted(prefix, Year.now().getValue(), next);
    }
}
