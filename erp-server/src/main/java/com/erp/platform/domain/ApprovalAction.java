package com.erp.platform.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "approval_action", schema = "platform",
        indexes = @Index(name = "idx_approval_action_instance", columnList = "instance_id"))
@Getter
@Setter
public class ApprovalAction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "instance_id", nullable = false)
    private UUID instanceId;

    @Column(name = "step_order", nullable = false)
    private Integer stepOrder;

    @Column(name = "actor_id", nullable = false)
    private UUID actorId;

    @Column(name = "actor_name")
    private String actorName;

    @Column(nullable = false)
    private String decision;

    private String comment;

    @CreationTimestamp
    @Column(name = "decided_at", updatable = false)
    private Instant decidedAt;
}
