package com.warehouse.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbound_items")
@Getter
@Setter
@NoArgsConstructor
public class OutboundItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "outbound_item_id")
    @JdbcTypeCode(SqlTypes.INTEGER)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "outbound_order_id", nullable = false)
    private OutboundOrder outboundOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "inventory_id", nullable = true)
    private Inventory inventory;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "qty_requested", nullable = false)
    private BigDecimal qtyRequested;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "qty_picked", nullable = false)
    private BigDecimal qtyPicked;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "qty_reserved", nullable = false)
    private BigDecimal qtyReserved;

    @Transient
    private String storageCondition;

    @Column(name = "unit_price", precision = 15, scale = 2)
    private BigDecimal unitPrice;
}
