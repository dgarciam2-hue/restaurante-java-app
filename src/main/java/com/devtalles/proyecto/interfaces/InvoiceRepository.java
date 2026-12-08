package com.devtalles.proyecto.interfaces;

import com.devtalles.proyecto.exceptions.InvalidInvoiceException;
import com.devtalles.proyecto.model.Invoice;
import com.devtalles.proyecto.model.InvoiceSummary;
import com.devtalles.proyecto.model.Order;
import com.devtalles.proyecto.model.TipType;

import java.util.Optional;

public interface InvoiceRepository {
    InvoiceSummary preview(Order order, TipType tipType, double customTipPercentage) throws InvalidInvoiceException;
    Invoice confirm(Order order, TipType tipType, double customTipPercentage) throws InvalidInvoiceException;
    boolean hasInvoice(int orderId);
    Optional<Invoice> getInvoiceByOrderId(int orderId);
}
