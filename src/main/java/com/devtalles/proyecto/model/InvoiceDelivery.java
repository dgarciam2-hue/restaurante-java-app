package com.devtalles.proyecto.model;

import com.devtalles.proyecto.exceptions.InvalidInvoiceException;
import com.devtalles.proyecto.exceptions.InvalidObjectException;
import com.devtalles.proyecto.service.InvoiceValidator;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class InvoiceDelivery extends Invoice {
    private String nameCustomer;
    private String phoneCustomer;
    private String deliveryAddress;
    private int deliveryZone;
    private double deliveryFee;

    public InvoiceDelivery(
            Order order,
            LocalDateTime issueDate,
            double subtotal,
            double discountTotal,
            double netBase,
            double tax,
            double total,
            String nameCustomer,
            String phoneCustomer,
            String deliveryAddress,
            int deliveryZone,
            double deliveryFee
    ) throws InvalidObjectException, InvalidInvoiceException {
        super(order, issueDate, subtotal, discountTotal, netBase, tax, total);
        InvoiceValidator.validateNonNegative(deliveryFee, "El recargo de domicilio no puede ser negativo.");

        this.nameCustomer = nameCustomer;
        this.phoneCustomer = phoneCustomer;
        this.deliveryAddress = deliveryAddress;
        this.deliveryZone = deliveryZone;
        this.deliveryFee = deliveryFee;
    }

    @Override
    public double getAdditionalCharge() {
        return this.deliveryFee;
    }

    @Override
    public List<String> getDestinationData() {
        return List.of(
                this.nameCustomer != null ? this.nameCustomer : "",
                this.phoneCustomer != null ? this.phoneCustomer : "",
                this.deliveryAddress != null ? this.deliveryAddress : "",
                "Zona " + this.deliveryZone
        );
    }
}
