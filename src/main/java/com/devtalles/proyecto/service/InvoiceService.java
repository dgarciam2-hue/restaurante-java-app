package com.devtalles.proyecto.service;

import com.devtalles.proyecto.exceptions.InvalidCategoryException;
import com.devtalles.proyecto.exceptions.InvalidInvoiceException;
import com.devtalles.proyecto.exceptions.InvalidObjectException;
import com.devtalles.proyecto.interfaces.InvoiceRepository;
import com.devtalles.proyecto.model.*;
import com.devtalles.proyecto.repository.RestaurantRepositoryService;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class InvoiceService implements InvoiceRepository {
    private final RestaurantRepositoryService restaurantRepositoryService;
    private final DiscountService discountService;
    private final CategoryService categoryService;

    public InvoiceService(
            RestaurantRepositoryService restaurantRepositoryService,
            DiscountService discountService,
            CategoryService categoryService
    ) {
        this.restaurantRepositoryService = restaurantRepositoryService;
        this.discountService = discountService;
        this.categoryService = categoryService;
    }

    public InvoiceService(RestaurantRepositoryService restaurantRepositoryService) {
        this(
                restaurantRepositoryService,
                new DiscountService(restaurantRepositoryService),
                new CategoryService(restaurantRepositoryService)
        );
    }

    @Override
    public InvoiceSummary preview(Order order, TipType tipType, double customTipPercentage) throws InvalidInvoiceException {
        validateOrderForPreview(order);

        DayOfWeek discountDay = order.getDate().getDayOfWeek();
        double rawSubtotal = 0.0;
        double rawDiscountTotal = 0.0;

        for (OrderDetail detail : order.getDetails()) {
            if (detail == null || detail.getProduct() == null) {
                throw new InvalidInvoiceException("El pedido contiene un detalle sin producto válido.");
            }
            if (detail.getAmount() <= 0) {
                throw new InvalidInvoiceException("La cantidad de cada producto debe ser mayor a cero.");
            }

            Product product = detail.getProduct();
            double lineSubtotal = product.getPriceProduct() * detail.getAmount();
            rawSubtotal += lineSubtotal;

            Category category = null;
            try {
                category = categoryService.getCategoryOfProduct(product);
            } catch (InvalidCategoryException ignored) {
                // Si el producto o su categoría ya no está en el catálogo, se continúa sin descuento por categoría.
            }

            double bestDiscountPct = discountService.getBestDiscountPercentage(product, category, discountDay);
            double lineDiscount = Math.round(lineSubtotal * (bestDiscountPct / 100.0));
            rawDiscountTotal += lineDiscount;
        }

        double subtotal = Math.round(rawSubtotal);
        double discountTotal = Math.min(subtotal, Math.round(rawDiscountTotal));
        double netBase = Math.max(0.0, Math.round(subtotal - discountTotal));
        double tax = Math.round(netBase * Invoice.TAX_RATE);

        TipType effectiveTipType;
        double tipPercentage;
        double tipAmount;
        double suggestedTipAmount;
        double deliveryFee;

        if (order instanceof TableOrder) {
            effectiveTipType = (tipType != null) ? tipType : TipType.SUGERIDA;
            suggestedTipAmount = Math.round(netBase * (InvoiceTable.SUGGESTED_TIP_PERCENTAGE / 100.0));

            switch (effectiveTipType) {
                case SUGERIDA -> {
                    tipPercentage = InvoiceTable.SUGGESTED_TIP_PERCENTAGE;
                    tipAmount = suggestedTipAmount;
                }
                case PERSONALIZADA -> {
                    InvoiceValidator.validateTipPercentage(customTipPercentage);
                    tipPercentage = customTipPercentage;
                    tipAmount = Math.round(netBase * (tipPercentage / 100.0));
                }
                default -> {
                    tipPercentage = 0.0;
                    tipAmount = 0.0;
                }
            }
            deliveryFee = 0.0;
        } else if (order instanceof DeliveryOrder) {
            effectiveTipType = TipType.SIN_PROPINA;
            tipPercentage = 0.0;
            tipAmount = 0.0;
            suggestedTipAmount = 0.0;
            deliveryFee = Math.round(order.calculateAdditionalValue());
        } else {
            throw new InvalidInvoiceException("Tipo de pedido no soportado para facturación.");
        }

        double total = Math.round(netBase + tax + tipAmount + deliveryFee);

        return new InvoiceSummary(
                order,
                subtotal,
                discountTotal,
                netBase,
                tax,
                effectiveTipType,
                tipPercentage,
                tipAmount,
                suggestedTipAmount,
                deliveryFee,
                total
        );
    }

    @Override
    public Invoice confirm(Order order, TipType tipType, double customTipPercentage) throws InvalidInvoiceException {
        validateOrderForPreview(order);

        if (order.getOrderStatus() != OrderStatus.ABIERTO) {
            throw new InvalidInvoiceException("Solo se pueden facturar pedidos en estado ABIERTO.");
        }

        if (hasInvoice(order.getOrderId())) {
            throw new InvalidInvoiceException("El pedido #" + order.getOrderId() + " ya fue facturado.");
        }

        List<Order> repositoryOrders = restaurantRepositoryService.getOrders();
        if (repositoryOrders != null) {
            for (Order repoOrder : repositoryOrders) {
                if (repoOrder != null && repoOrder.getOrderId() == order.getOrderId()) {
                    if (repoOrder.getOrderStatus() != OrderStatus.ABIERTO) {
                        throw new InvalidInvoiceException("El pedido #" + order.getOrderId() + " ya no está en estado ABIERTO.");
                    }
                }
            }
        }

        InvoiceSummary summary = preview(order, tipType, customTipPercentage);
        LocalDateTime issueDate = LocalDateTime.now();
        Invoice newInvoice;

        try {
            if (order instanceof TableOrder tableOrder) {
                if (tableOrder.getTable() == null) {
                    throw new InvalidInvoiceException("El pedido de mesa no tiene una mesa asociada.");
                }
                newInvoice = new InvoiceTable(
                        order,
                        issueDate,
                        summary.subtotal(),
                        summary.discountTotal(),
                        summary.netBase(),
                        summary.tax(),
                        summary.total(),
                        tableOrder.getTable().getNumberTable(),
                        summary.tipType(),
                        summary.tipPercentage(),
                        summary.tipAmount()
                );
            } else if (order instanceof DeliveryOrder deliveryOrder) {
                Customer customer = deliveryOrder.getCustomer();
                if (customer == null) {
                    throw new InvalidInvoiceException("El pedido a domicilio no tiene un cliente asociado.");
                }
                newInvoice = new InvoiceDelivery(
                        order,
                        issueDate,
                        summary.subtotal(),
                        summary.discountTotal(),
                        summary.netBase(),
                        summary.tax(),
                        summary.total(),
                        customer.getCustomerName(),
                        customer.getCustomerPhone(),
                        deliveryOrder.getDeliveryAddress(),
                        deliveryOrder.getDeliveryZone(),
                        summary.deliveryFee()
                );
            } else {
                throw new InvalidInvoiceException("Tipo de pedido no soportado para facturación.");
            }
        } catch (InvalidObjectException e) {
            throw new InvalidInvoiceException(e.getMessage());
        }

        closeOrderAndFreeTableInMemory(order);
        restaurantRepositoryService.getInvoices().add(newInvoice);
        restaurantRepositoryService.saveChanges();

        return newInvoice;
    }

    @Override
    public boolean hasInvoice(int orderId) {
        List<Invoice> invoices = restaurantRepositoryService.getInvoices();
        if (invoices == null) {
            return false;
        }
        return invoices.stream()
                .anyMatch(inv -> inv != null && inv.getOrder() != null && inv.getOrder().getOrderId() == orderId);
    }

    @Override
    public Optional<Invoice> getInvoiceByOrderId(int orderId) {
        List<Invoice> invoices = restaurantRepositoryService.getInvoices();
        if (invoices == null) {
            return Optional.empty();
        }
        return invoices.stream()
                .filter(inv -> inv != null && inv.getOrder() != null && inv.getOrder().getOrderId() == orderId)
                .findFirst();
    }

    private void validateOrderForPreview(Order order) throws InvalidInvoiceException {
        if (order == null) {
            throw new InvalidInvoiceException("El pedido a facturar no puede ser nulo.");
        }
        if (order.getDetails() == null || order.getDetails().isEmpty()) {
            throw new InvalidInvoiceException("El pedido no tiene productos para facturar.");
        }
        if (order.getDate() == null) {
            throw new InvalidInvoiceException("El pedido no tiene fecha de creación válida.");
        }
    }

    private void closeOrderAndFreeTableInMemory(Order order) {
        int orderId = order.getOrderId();
        Integer tableNumber = (order instanceof TableOrder tableOrder && tableOrder.getTable() != null)
                ? tableOrder.getTable().getNumberTable()
                : null;

        order.setOrderStatus(OrderStatus.CERRADO);
        if (order instanceof TableOrder tableOrder && tableOrder.getTable() != null) {
            tableOrder.getTable().setTableStatus(TableStatus.LIBRE);
        }

        List<Order> repoOrders = restaurantRepositoryService.getOrders();
        if (repoOrders != null) {
            for (Order repoOrder : repoOrders) {
                if (repoOrder != null && repoOrder.getOrderId() == orderId) {
                    repoOrder.setOrderStatus(OrderStatus.CERRADO);
                    if (repoOrder instanceof TableOrder repoTableOrder && repoTableOrder.getTable() != null) {
                        repoTableOrder.getTable().setTableStatus(TableStatus.LIBRE);
                        if (tableNumber == null) {
                            tableNumber = repoTableOrder.getTable().getNumberTable();
                        }
                    }
                }
            }
        }

        List<User> users = restaurantRepositoryService.getUsers();
        if (users != null) {
            for (User user : users) {
                if (user != null && user.getOrders() != null) {
                    for (Order waiterOrder : user.getOrders()) {
                        if (waiterOrder != null && waiterOrder.getOrderId() == orderId) {
                            waiterOrder.setOrderStatus(OrderStatus.CERRADO);
                            if (waiterOrder instanceof TableOrder waiterTableOrder && waiterTableOrder.getTable() != null) {
                                waiterTableOrder.getTable().setTableStatus(TableStatus.LIBRE);
                            }
                        }
                    }
                }
            }
        }

        if (tableNumber != null && restaurantRepositoryService.getTables() != null) {
            int targetTableNumber = tableNumber;
            for (Table table : restaurantRepositoryService.getTables()) {
                if (table != null && table.getNumberTable() == targetTableNumber) {
                    table.setTableStatus(TableStatus.LIBRE);
                }
            }
        }
    }

    public List<Invoice> getInvoices(){
        return restaurantRepositoryService.getInvoices();
    }
}
