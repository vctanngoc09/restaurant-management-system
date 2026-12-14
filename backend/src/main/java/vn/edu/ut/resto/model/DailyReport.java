package vn.edu.ut.resto.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "daily_reports",
        indexes = {
                @Index(name = "idx_daily_report_date", columnList = "report_date", unique = true)
        }
)
public class DailyReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_date", nullable = false, unique = true)
    private LocalDate reportDate;

    @Column(precision = 15, scale = 2)
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    private Integer totalOrders = 0;

    private Integer totalItemsSold = 0;

    @Column(precision = 15, scale = 2)
    private BigDecimal cashRevenue = BigDecimal.ZERO;

    private Integer cashOrders = 0;

    @Column(precision = 15, scale = 2)
    private BigDecimal vietqrRevenue = BigDecimal.ZERO;

    private Integer vietqrOrders = 0;

    @Column(precision = 15, scale = 2)
    private BigDecimal totalDiscount = BigDecimal.ZERO;

    @Column(precision = 15, scale = 2)
    private BigDecimal totalVat = BigDecimal.ZERO;

    private LocalDateTime updatedAt;

    public DailyReport() {
    }

    public DailyReport(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
        if (this.totalRevenue == null) this.totalRevenue = BigDecimal.ZERO;
        if (this.totalOrders == null) this.totalOrders = 0;
        if (this.totalItemsSold == null) this.totalItemsSold = 0;
        if (this.cashRevenue == null) this.cashRevenue = BigDecimal.ZERO;
        if (this.cashOrders == null) this.cashOrders = 0;
        if (this.vietqrRevenue == null) this.vietqrRevenue = BigDecimal.ZERO;
        if (this.vietqrOrders == null) this.vietqrOrders = 0;
        if (this.totalDiscount == null) this.totalDiscount = BigDecimal.ZERO;
        if (this.totalVat == null) this.totalVat = BigDecimal.ZERO;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
    }

    public Integer getTotalOrders() {
        return totalOrders != null ? totalOrders : 0;
    }

    public void setTotalOrders(Integer totalOrders) {
        this.totalOrders = totalOrders != null ? totalOrders : 0;
    }

    public Integer getTotalItemsSold() {
        return totalItemsSold != null ? totalItemsSold : 0;
    }

    public void setTotalItemsSold(Integer totalItemsSold) {
        this.totalItemsSold = totalItemsSold != null ? totalItemsSold : 0;
    }

    public BigDecimal getCashRevenue() {
        return cashRevenue != null ? cashRevenue : BigDecimal.ZERO;
    }

    public void setCashRevenue(BigDecimal cashRevenue) {
        this.cashRevenue = cashRevenue != null ? cashRevenue : BigDecimal.ZERO;
    }

    public Integer getCashOrders() {
        return cashOrders != null ? cashOrders : 0;
    }

    public void setCashOrders(Integer cashOrders) {
        this.cashOrders = cashOrders != null ? cashOrders : 0;
    }

    public BigDecimal getVietqrRevenue() {
        return vietqrRevenue != null ? vietqrRevenue : BigDecimal.ZERO;
    }

    public void setVietqrRevenue(BigDecimal vietqrRevenue) {
        this.vietqrRevenue = vietqrRevenue != null ? vietqrRevenue : BigDecimal.ZERO;
    }

    public Integer getVietqrOrders() {
        return vietqrOrders != null ? vietqrOrders : 0;
    }

    public void setVietqrOrders(Integer vietqrOrders) {
        this.vietqrOrders = vietqrOrders != null ? vietqrOrders : 0;
    }

    public BigDecimal getTotalDiscount() {
        return totalDiscount != null ? totalDiscount : BigDecimal.ZERO;
    }

    public void setTotalDiscount(BigDecimal totalDiscount) {
        this.totalDiscount = totalDiscount != null ? totalDiscount : BigDecimal.ZERO;
    }

    public BigDecimal getTotalVat() {
        return totalVat != null ? totalVat : BigDecimal.ZERO;
    }

    public void setTotalVat(BigDecimal totalVat) {
        this.totalVat = totalVat != null ? totalVat : BigDecimal.ZERO;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
