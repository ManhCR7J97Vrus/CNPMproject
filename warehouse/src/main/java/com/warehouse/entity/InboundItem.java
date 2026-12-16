package com.warehouse.entity;

import com.warehouse.entity.enums.ItemCondition;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "inbound_items")
@Getter
@Setter
@NoArgsConstructor
public class InboundItem { // bang san pham nhap
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "inbound_item_id")
    @JdbcTypeCode(SqlTypes.INTEGER)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inbound_order_id", nullable = false)
    private InboundOrder inboundOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "batch_id", nullable = true)
    private Batch batch;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "location_id", nullable = true)
    private Location location;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "qty_ordered", nullable = false)
    private BigDecimal qtyOrdered;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "qty_received", nullable = false)
    private BigDecimal qtyReceived;

    @Column(name = "batch_no", length = 40)
    private String proposedBatchNo;
    @Column(name = "mfg_date")
    private LocalDate mfgDate;
    @Column(name = "expiry_date")
    private LocalDate expiryDate;
    @Column(name = "unit_cost", precision = 15, scale = 2)
    private BigDecimal unitCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "`condition`")
    private ItemCondition itemCondition;

    @Column(name = "note", length = 255)
    private String note;
}
