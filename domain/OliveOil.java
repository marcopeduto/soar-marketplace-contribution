package com.gemini.marketplace.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "olive_oils")
public class OliveOil {

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String type;

    @Column(name = "olive_variety", nullable = false)
    private String oliveVariety;

    @Column(nullable = false)
    private String origin;

    @Column(name = "price_per_liter", nullable = false)
    private double pricePerLiter;

    @Column(name = "available_liters", nullable = false)
    private double availableLiters;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "producer_id", nullable = false)
    private Producer producer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "seller_id", nullable = false)
    private Supplier seller;

    public OliveOil() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getOliveVariety() { return oliveVariety; }
    public void setOliveVariety(String oliveVariety) { this.oliveVariety = oliveVariety; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public double getPricePerLiter() { return pricePerLiter; }
    public void setPricePerLiter(double pricePerLiter) { this.pricePerLiter = pricePerLiter; }
    public double getAvailableLiters() { return availableLiters; }
    public void setAvailableLiters(double availableLiters) { this.availableLiters = availableLiters; }
    public Producer getProducer() { return producer; }
    public void setProducer(Producer producer) { this.producer = producer; }
    public Supplier getSeller() { return seller; }
    public void setSeller(Supplier seller) { this.seller = seller; }
}