package it.echoeswar.management.catalog.entity;

import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.common.persistence.AuditableEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tiers")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Tier extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private byte id;

    @Enumerated(EnumType.STRING)
    @Column(name = "code", nullable = false, length = 50, unique = true)
    private TierCode code;

    @Column(name = "name_it", nullable = false, length = 100, unique = true)
    private String nameIt;

    @Column(name = "name_en", nullable = false, length = 100, unique = true)
    private String nameEn;

    @Column(name = "level", nullable = false, unique = true)
    private int level;

    @Column(name = "frame_url", length = 500)
    private String frameUrl;

    @Column(name = "mask_url", length = 500)
    private String maskUrl;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
