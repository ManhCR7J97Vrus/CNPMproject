package com.warehouse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "locations", uniqueConstraints = @UniqueConstraint(columnNames = {"code"}))
@Getter
@Setter
@NoArgsConstructor
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "location_id")
    @JdbcTypeCode(SqlTypes.INTEGER)
    private Long id;

    @Column(name = "code", nullable = false, length = 30)
    private String code;

    @Column(name = "warehouse_name", nullable = false, length = 100)
    private String warehouseName;

    @Column(name = "zone_name", nullable = false, length = 60)
    private String zoneName;

    @Column(name = "storage_condition", nullable = false, length = 30)
    private String storageCondition;

    @Transient
    private String rackCode;

    @Transient
    private boolean quarantine;

    @Column(name = "is_locked", nullable = false)
    private boolean locked;

    @Column(name = "is_active", nullable = false)
    private boolean active;
}
