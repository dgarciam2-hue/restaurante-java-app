package com.devtalles.proyecto.model;

import com.devtalles.proyecto.exceptions.InvalidObjectException;
import com.devtalles.proyecto.exceptions.InvalidOrderException;
import com.devtalles.proyecto.utils.Validates;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class TableOrder extends Order{
    private Table table;

    public TableOrder(int orderId, LocalDateTime date, OrderStatus orderStatus, Table table) throws InvalidObjectException, InvalidOrderException {
        super(orderId,date,orderStatus);

        Validates.validateObject(table, "El pedido debe tener una mesa asociada");
        this.table = table;
    }

    @Override
    public double calculateAdditionalValue() {
        return 0.0;
    }
}
