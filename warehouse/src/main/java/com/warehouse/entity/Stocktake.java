package com.warehouse.entity;

import com.warehouse.entity.enums.StocktakeStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "stocktakes")
@Getter
@Setter
public class Stocktake {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "stocktake_id")
    private Long id;

    @Column(name = "reference_no", nullable = false, unique = true, length = 30)
    private String referenceNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_id")
    private Location location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StocktakeStatus status;

    private LocalDateTime snapshotAt;
    private LocalDateTime countedAt;
    private LocalDateTime reviewedAt;
    private String reviewReason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counted_by")
    private User countedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @OneToMany(mappedBy = "stocktake", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<StocktakeLine> lines = new ArrayList<>();

    public void snapshot(Inventory row) {
        StocktakeLine line = new StocktakeLine();
        line.setStocktake(this);
        line.setLocation(location);
        line.setBatch(row.getBatch());
        line.setExpectedQty(row.getQtyOnHand().intValueExact());
        line.setReservedQty(row.getQtyReserved().intValueExact());
        lines.add(line);
    }
}
