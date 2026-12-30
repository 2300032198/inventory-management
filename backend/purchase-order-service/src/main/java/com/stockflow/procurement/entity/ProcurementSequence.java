package com.stockflow.procurement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "procurement_sequences")
public class ProcurementSequence {

    @Id
    @Column(name = "sequence_name", length = 64, nullable = false)
    private String sequenceName;

    @Column(name = "next_value", nullable = false)
    private long nextValue;

    protected ProcurementSequence() {}

    public ProcurementSequence(String sequenceName, long nextValue) {
        this.sequenceName = sequenceName;
        this.nextValue = nextValue;
    }

    public long allocateNext() {
        long current = this.nextValue;
        this.nextValue = current + 1;
        return current;
    }

    public String getSequenceName() { return sequenceName; }
    public long getNextValue() { return nextValue; }
}
