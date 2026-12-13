package com.warehouse.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "inventory", uniqueConstraints = @UniqueConstraint(columnNames = {"batch_id", "location_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Inventory { //bang kho hang
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "inventory_id")
    @JdbcTypeCode(SqlTypes.INTEGER)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private Batch batch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "qty_on_hand", nullable = false)
    private BigDecimal qtyOnHand;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "qty_reserved", nullable = false)
    private BigDecimal qtyReserved;

    @Transient
    private long stockRevision;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
