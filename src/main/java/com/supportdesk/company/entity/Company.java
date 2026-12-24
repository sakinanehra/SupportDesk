package com.supportdesk.company.entity;

import com.supportdesk.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A tenant: one business using SupportDesk. Every tenant-owned row points back to a Company. */
@Entity
@Table(name = "companies")
public class Company extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 60)
    private String slug;

    @Column(nullable = false, length = 255)
    private String email;

    // JdbcTypeCode(VARCHAR): store the enum as plain text, matching the VARCHAR column in the Flyway schema.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private CompanyStatus status = CompanyStatus.ACTIVE;

    @Column(name = "ticket_sequence", nullable = false)
    private long ticketSequence;

    protected Company() {
        // required by JPA
    }

    public Company(String name, String slug, String email) {
        this.name = name;
        this.slug = slug;
        this.email = email;
    }

    public boolean isActive() {
        return status == CompanyStatus.ACTIVE;
    }

    /** Must only be called while the company row is locked (see CompanyRepository.findByIdForUpdate). */
    public long nextTicketSequence() {
        ticketSequence = ticketSequence + 1;
        return ticketSequence;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public CompanyStatus getStatus() {
        return status;
    }

    public void setStatus(CompanyStatus status) {
        this.status = status;
    }

    public long getTicketSequence() {
        return ticketSequence;
    }
}
