package com.devtalles.proyecto.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Product {
    private String nameProduct;
    private String descriptionProduct;
    private double priceProduct;
    private boolean availabilityProduct;
    private int idProduct;
    private int stockProduct;
}
