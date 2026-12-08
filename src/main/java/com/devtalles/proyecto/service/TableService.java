package com.devtalles.proyecto.service;

import com.devtalles.proyecto.exceptions.InvalidNumberException;
import com.devtalles.proyecto.exceptions.InvalidTableException;
import com.devtalles.proyecto.exceptions.TableNotFoundException;
import com.devtalles.proyecto.interfaces.TableRepository;
import com.devtalles.proyecto.model.Order;
import com.devtalles.proyecto.model.OrderStatus;
import com.devtalles.proyecto.model.Table;
import com.devtalles.proyecto.model.TableOrder;
import com.devtalles.proyecto.model.TableStatus;
import com.devtalles.proyecto.repository.RestaurantRepositoryService;
import com.devtalles.proyecto.utils.Validates;

import java.util.List;

public class TableService implements TableRepository {

    private final RestaurantRepositoryService restaurantRepositoryService;

    public TableService(RestaurantRepositoryService restaurantRepositoryService) {
        this.restaurantRepositoryService = restaurantRepositoryService;
    }

    @Override
    public void addTable(int numberTable) throws InvalidTableException {
        TableValidator.validate(numberTable);

        boolean existsTable = restaurantRepositoryService.getTables()
                .stream()
                .anyMatch(t -> t.getNumberTable() == numberTable);

        if(existsTable) {
            throw new InvalidTableException("Ya existe una mesa con este número: " + numberTable);
        }

        restaurantRepositoryService.getTables().add(new Table(numberTable, TableStatus.LIBRE));
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public List<Table> getAvailablesTables() {
        return restaurantRepositoryService.getTables()
                .stream()
                .filter(t -> t.getTableStatus() == TableStatus.LIBRE)
                .toList();
    }

    @Override
    public TableStatus getStatusTable(int numberTable) throws InvalidTableException, TableNotFoundException {
        TableValidator.validate(numberTable);

        Table existingTable = restaurantRepositoryService.getTables()
                .stream()
                .filter(t -> t.getNumberTable() == numberTable)
                .findFirst()
                .orElseThrow( () -> new TableNotFoundException("La mesa " + numberTable + " no existe"));

        return existingTable.getTableStatus();
    }

    @Override
    public void deleteTable(int numberTable) throws InvalidTableException, TableNotFoundException {
        TableValidator.validate(numberTable);

        Table existingTable = restaurantRepositoryService.getTables()
                .stream()
                .filter(t -> t.getNumberTable() == numberTable)
                .findFirst()
                .orElseThrow(() -> new TableNotFoundException("La mesa " + numberTable + " no existe"));

        if (existingTable.getTableStatus() != TableStatus.LIBRE) {
            throw new InvalidTableException(
                    "No se puede eliminar la mesa " + numberTable + " porque está en estado " + existingTable.getTableStatus() + ".");
        }

        List<Order> orders = restaurantRepositoryService.getOrders();
        if (orders != null) {
            boolean hasActiveOrder = orders.stream()
                    .anyMatch(o -> o instanceof TableOrder tableOrder
                            && tableOrder.getTable() != null
                            && tableOrder.getTable().getNumberTable() == numberTable
                            && (o.getOrderStatus() == OrderStatus.ABIERTO || o.getOrderStatus() == OrderStatus.ENTREGADO));
            if (hasActiveOrder) {
                throw new InvalidTableException(
                        "No se puede eliminar la mesa " + numberTable + " porque tiene un pedido activo asociado.");
            }
        }

        restaurantRepositoryService.getTables().remove(existingTable);
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public void updateTableStatus(Table table, TableStatus newStatus) throws InvalidTableException, TableNotFoundException {
        if (table == null) {
            throw new InvalidTableException("La mesa no puede ser nula");
        }

        Table existingTable = restaurantRepositoryService.getTables()
                .stream()
                .filter(t -> t.getNumberTable() == table.getNumberTable())
                .findFirst()
                .orElseThrow(() -> new TableNotFoundException("La mesa " + table.getNumberTable() + " no existe"));

        existingTable.setTableStatus(newStatus);
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public List<Table> getTables() {
        return restaurantRepositoryService.getTables();
    }
}
