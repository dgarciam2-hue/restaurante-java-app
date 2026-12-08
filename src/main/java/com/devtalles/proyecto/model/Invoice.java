package com.devtalles.proyecto.model;

import com.devtalles.proyecto.exceptions.InvalidInvoiceException;
import com.devtalles.proyecto.exceptions.InvalidObjectException;
import com.devtalles.proyecto.service.InvoiceValidator;
import com.devtalles.proyecto.utils.Validates;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public abstract class Invoice {
    public static final double TAX_RATE = 0.08;
    protected Order order;
    protected LocalDateTime issueDate;
    protected double subtotal;
    protected double discountTotal;
    protected double netBase;
    protected double tax;
    protected double total;

    public Invoice(
            Order order,
            LocalDateTime issueDate,
            double subtotal,
            double discountTotal,
            double netBase,
            double tax,
            double total
    ) throws InvalidObjectException, InvalidInvoiceException {
        Validates.validateObject(order, "El pedido no puede ser nulo");
        Validates.validateObject(issueDate, "La fecha de emisión no puede ser nula");
        InvoiceValidator.validateNonNegative(subtotal, "El subtotal de la factura no puede ser negativo.");
        InvoiceValidator.validateNonNegative(discountTotal, "El descuento total no puede ser negativo.");
        InvoiceValidator.validateNonNegative(netBase, "La base neta no puede ser negativa.");
        InvoiceValidator.validateNonNegative(tax, "El impuesto no puede ser negativo.");
        InvoiceValidator.validateNonNegative(total, "El total de la factura no puede ser negativo.");

        this.order = order;
        this.issueDate = issueDate;
        this.subtotal = subtotal;
        this.discountTotal = discountTotal;
        this.netBase = netBase;
        this.tax = tax;
        this.total = total;
    }

    public abstract double getAdditionalCharge();

    public abstract List<String> getDestinationData();
}
