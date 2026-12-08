package com.devtalles.proyecto.model;

import com.devtalles.proyecto.exceptions.InvalidInvoiceException;
import com.devtalles.proyecto.exceptions.InvalidObjectException;
import com.devtalles.proyecto.service.InvoiceValidator;
import com.devtalles.proyecto.utils.Validates;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class InvoiceTable extends Invoice {
    public static final double SUGGESTED_TIP = 0.1;
    public static final double SUGGESTED_TIP_PERCENTAGE = 10.0;

    private int numberTable;
    private TipType tipType;
    private double tipPercentage;
    private double tipAmount;

    public InvoiceTable(
            Order order,
            LocalDateTime issueDate,
            double subtotal,
            double discountTotal,
            double netBase,
            double tax,
            double total,
            int numberTable,
            TipType tipType,
            double tipPercentage,
            double tipAmount
    ) throws InvalidObjectException, InvalidInvoiceException {
        super(order, issueDate, subtotal, discountTotal, netBase, tax, total);
        Validates.validateObject(tipType, "El tipo de propina no puede ser nulo");
        InvoiceValidator.validateTipPercentage(tipPercentage);
        InvoiceValidator.validateNonNegative(tipAmount, "El monto de la propina no puede ser negativo.");

        this.numberTable = numberTable;
        this.tipType = tipType;
        this.tipPercentage = tipPercentage;
        this.tipAmount = tipAmount;
    }

    @Override
    public double getAdditionalCharge() {
        return this.tipAmount;
    }

    @Override
    public List<String> getDestinationData() {
        return List.of(String.valueOf(this.numberTable));
    }
}
