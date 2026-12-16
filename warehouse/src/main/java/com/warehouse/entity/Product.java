package com.warehouse.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    @JdbcTypeCode(SqlTypes.INTEGER)
    private Long id;

    @ManyToMany
    @JoinTable(name = "supplier_products", joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "supplier_id"))
    private Set<Supplier> suppliers = new HashSet<>();

    @Column(name = "sku_code", nullable = false, unique = true, length = 30)
    private String skuCode;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "category", length = 100)
    private String category;

    @Column(name = "unit", nullable = false, length = 20)
    private String unit;

    @Column(name = "has_expiry", nullable = false)
    private boolean hasExpiry;

    @Column(name = "expiry_alert_days", nullable = false)
    private int expiryAlertDays;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "storage_condition", nullable = false, length = 30)
    private String storageCondition;

    @Transient
    private boolean perishable;

    @Transient
    private String isolationGroup;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "min_stock", nullable = false)
    private BigDecimal minStock;
}
