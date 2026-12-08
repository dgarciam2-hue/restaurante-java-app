package com.devtalles.proyecto.service;

import com.devtalles.proyecto.exceptions.*;
import com.devtalles.proyecto.interfaces.ProductRepository;
import com.devtalles.proyecto.model.Category;
import com.devtalles.proyecto.model.Discount;
import com.devtalles.proyecto.model.DiscountScope;
import com.devtalles.proyecto.model.Order;
import com.devtalles.proyecto.model.OrderDetail;
import com.devtalles.proyecto.model.OrderStatus;
import com.devtalles.proyecto.model.Product;
import com.devtalles.proyecto.repository.RestaurantRepositoryService;
import com.devtalles.proyecto.utils.Validates;

import java.util.List;

public class ProductService implements ProductRepository {

    private final RestaurantRepositoryService restaurantRepositoryService;

    public ProductService(RestaurantRepositoryService restaurantRepositoryService) {
        this.restaurantRepositoryService = restaurantRepositoryService;
    }

    @Override
    public void addProduct(String categoryName, Product newProduct) throws
            CategoryNotFoundException, InvalidProductException, InvalidObjectException, InvalidTextException {

        Validates.validateText(categoryName, "El nombre de la categoría no puede estar vacío.");
        Validates.validateObject(newProduct, "El producto no puede ser nulo.");
        Validates.validateText(newProduct.getDescriptionProduct(), "La descripción del producto no puede estar vacía.");
        Validates.validateText(newProduct.getNameProduct(), "El nombre del producto no puede estar vacío.");

        if (newProduct.getIdProduct() <= 0) {
            throw new InvalidProductException("El ID del producto debe ser un entero positivo.");
        }
        ProductValidator.validate(newProduct);

        String formattedCategoryName = categoryName.trim();
        String formattedProductName = newProduct.getNameProduct().trim();

        Category category = restaurantRepositoryService.getCategories()
                .stream()
                .filter(c -> c.getCategoryName().equalsIgnoreCase(formattedCategoryName))
                .findFirst()
                .orElseThrow(() -> new CategoryNotFoundException("La categoría '" + formattedCategoryName + "' no existe."));

        boolean idExistsInSystem = restaurantRepositoryService.getCategories()
                .stream()
                .flatMap(c -> c.getProducts().stream())
                .anyMatch(p -> p.getIdProduct() == newProduct.getIdProduct());

        if (idExistsInSystem) {
            throw new InvalidProductException("Ya existe un producto con el ID " + newProduct.getIdProduct() + " en el sistema.");
        }

        boolean nameExistsInSystem = restaurantRepositoryService.getCategories()
                .stream()
                .flatMap(c -> c.getProducts().stream())
                .anyMatch(p -> p.getNameProduct().equalsIgnoreCase(formattedProductName));

        if (nameExistsInSystem) {
            throw new InvalidProductException("Ya existe el producto '" + formattedProductName + "' en el sistema.");
        }

        category.getProducts().add(newProduct);
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public void updateProduct(int idProduct, Product updatedProduct) throws
            InvalidProductException, InvalidObjectException, ProductNotFoundException, InvalidTextException {

        if (idProduct <= 0) {
            throw new InvalidProductException("El ID del producto debe ser mayor a cero.");
        }

        Validates.validateObject(updatedProduct, "El producto actualizado no puede ser nulo.");
        Validates.validateText(updatedProduct.getDescriptionProduct(), "La descripción del producto no puede estar vacía.");
        Validates.validateText(updatedProduct.getNameProduct(), "El nuevo nombre del producto no puede estar vacío.");
        ProductValidator.validate(updatedProduct);

        String formattedNewName = updatedProduct.getNameProduct().trim();

        Product existingProduct = getProductById(idProduct);

        if (!existingProduct.getNameProduct().equalsIgnoreCase(formattedNewName)) {
            boolean nameExists = restaurantRepositoryService.getCategories()
                    .stream()
                    .flatMap(c -> c.getProducts().stream())
                    .anyMatch(p -> p.getNameProduct().equalsIgnoreCase(formattedNewName) && p.getIdProduct() != idProduct);

            if (nameExists) {
                throw new InvalidProductException("Ya existe otro producto con el nombre '" + formattedNewName + "'.");
            }
        }

        String previousName = existingProduct.getNameProduct();
        existingProduct.setNameProduct(formattedNewName);
        existingProduct.setPriceProduct(updatedProduct.getPriceProduct());
        existingProduct.setDescriptionProduct(updatedProduct.getDescriptionProduct().trim());
        existingProduct.setStockProduct(updatedProduct.getStockProduct());

        List<Discount> discounts = restaurantRepositoryService.getDiscounts();
        if (discounts != null && previousName != null && !previousName.equals(formattedNewName)) {
            for (Discount discount : discounts) {
                if (discount != null
                        && discount.getScope() == DiscountScope.PRODUCTO
                        && discount.getTargetName() != null
                        && discount.getTargetName().equalsIgnoreCase(previousName)) {
                    discount.setTargetName(formattedNewName);
                }
            }
        }

        if(existingProduct.getStockProduct() == 0) {
            NoAvailableProduct(existingProduct.getIdProduct());
        }
        else {
            availableProduct(existingProduct.getIdProduct());
        }

        restaurantRepositoryService.saveChanges();
    }

    @Override
    public void availableProduct(int idProduct) throws ProductNotFoundException, InvalidProductException {
        if (idProduct <= 0) {
            throw new InvalidProductException("El ID del producto debe ser mayor a cero.");
        }

        Product product = getProductById(idProduct);

        if(product.getStockProduct() <= 0) {
            throw new InvalidProductException("No se puede marcar como disponible un producto con stock cero.");
        }
        product.setAvailabilityProduct(true);
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public void NoAvailableProduct(int idProduct) throws ProductNotFoundException, InvalidProductException {
        if (idProduct <= 0) {
            throw new InvalidProductException("El ID del producto debe ser mayor a cero.");
        }

        Product product = getProductById(idProduct);
        product.setAvailabilityProduct(false);
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public void deleteProduct(int idProduct) throws ProductNotFoundException, InvalidProductException {
        if (idProduct <= 0) {
            throw new InvalidProductException("El ID del producto debe ser mayor a cero.");
        }

        Category category = restaurantRepositoryService.getCategories()
                .stream()
                .filter(c -> c.getProducts().stream().anyMatch(p -> p.getIdProduct() == idProduct))
                .findFirst()
                .orElseThrow(() -> new ProductNotFoundException("El producto con ID " + idProduct + " no existe."));

        List<Order> orders = restaurantRepositoryService.getOrders();
        if (orders != null) {
            for (Order order : orders) {
                if (order != null
                        && (order.getOrderStatus() == OrderStatus.ABIERTO || order.getOrderStatus() == OrderStatus.ENTREGADO)
                        && order.getDetails() != null) {
                    for (OrderDetail detail : order.getDetails()) {
                        if (detail != null && detail.getProduct() != null
                                && detail.getProduct().getIdProduct() == idProduct) {
                            throw new InvalidProductException(
                                    "No se puede eliminar el producto porque está asociado al pedido activo #"
                                    + order.getOrderId() + ".");
                        }
                    }
                }
            }
        }

        category.getProducts().removeIf(p -> p.getIdProduct() == idProduct);
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public void updateProductStock(int idProduct, int newStock) throws ProductNotFoundException, InvalidProductException {
        if (idProduct <= 0) {
            throw new InvalidProductException("El ID del producto debe ser mayor a cero.");
        }
        if (newStock < 0) {
            throw new InvalidProductException("El stock del producto no puede ser negativo.");
        }

        Product product = getProductById(idProduct);
        product.setStockProduct(newStock);
        product.setAvailabilityProduct(newStock > 0);
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public Product getProductById(int idProduct) throws ProductNotFoundException {
        return restaurantRepositoryService.getCategories()
                .stream()
                .flatMap(c -> c.getProducts().stream())
                .filter(p -> p.getIdProduct() == idProduct)
                .findFirst()
                .orElseThrow(() -> new ProductNotFoundException("El producto con ID " + idProduct + " no existe."));
    }
}
