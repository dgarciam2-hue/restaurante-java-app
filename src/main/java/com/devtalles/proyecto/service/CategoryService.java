package com.devtalles.proyecto.service;

import com.devtalles.proyecto.exceptions.CategoryNotFoundException;
import com.devtalles.proyecto.exceptions.InvalidCategoryException;
import com.devtalles.proyecto.exceptions.InvalidTextException;
import com.devtalles.proyecto.interfaces.CategoryRepository;
import com.devtalles.proyecto.model.Category;
import com.devtalles.proyecto.model.Discount;
import com.devtalles.proyecto.model.DiscountScope;
import com.devtalles.proyecto.model.Order;
import com.devtalles.proyecto.model.OrderDetail;
import com.devtalles.proyecto.model.OrderStatus;
import com.devtalles.proyecto.model.Product;
import com.devtalles.proyecto.repository.RestaurantRepositoryService;
import com.devtalles.proyecto.utils.Validates;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CategoryService implements CategoryRepository {
    private final RestaurantRepositoryService restaurantRepositoryService;

    public CategoryService(RestaurantRepositoryService restaurantRepositoryService) {
        this.restaurantRepositoryService = restaurantRepositoryService;
    }

    @Override
    public Category addCategory(String categoryName) throws InvalidCategoryException, InvalidTextException {
        Validates.validateText(categoryName, "El nombre de la categoría no puede estar vacío");

        String nameFormatted = categoryName.trim();

        boolean exist = restaurantRepositoryService.getCategories()
                .stream()
                .anyMatch(n -> n.getCategoryName().equalsIgnoreCase(categoryName));

        if(exist) {
            throw new InvalidCategoryException("La categoría " + nameFormatted + " ya existe");
        }

        Category category = new Category(nameFormatted);

        restaurantRepositoryService.getCategories().add(category);
        restaurantRepositoryService.saveChanges();

        return category;
    }

    @Override
    public Category getCategoryByName(String categoryName) throws CategoryNotFoundException, InvalidTextException {
        Validates.validateText(categoryName, "El nombre de la categoría no puede estar vacío");

        String nameFormatted = categoryName.trim();

        return restaurantRepositoryService.getCategories()
                .stream()
                .filter(c -> c.getCategoryName().equalsIgnoreCase(nameFormatted))
                .findFirst()
                .orElseThrow( () -> new CategoryNotFoundException("La categoría " + nameFormatted + "no existe"));
    }

    public void updateCategory (String oldName, String newName) throws InvalidCategoryException, CategoryNotFoundException, InvalidTextException {
        Validates.validateText(newName, "El nuevo nombre de la categoría no puede estar vacío");

        String formattedOldName = oldName.trim();
        String formattedNewName = newName.trim();

        Category categoryToUpdate = restaurantRepositoryService.getCategories()
                .stream()
                .filter(c -> c.getCategoryName().equalsIgnoreCase(formattedOldName))
                .findFirst()
                .orElseThrow( () -> new CategoryNotFoundException("La categoría '" + formattedOldName + "' no existe"));

        if(!formattedOldName.equalsIgnoreCase(formattedNewName)) {
            boolean nameExists = restaurantRepositoryService.getCategories()
                    .stream()
                    .anyMatch(c -> c.getCategoryName().equalsIgnoreCase(formattedNewName));

            if(nameExists) {
                throw new InvalidCategoryException("Ya existe una categoría llamada " + formattedNewName);
            }
        }

        categoryToUpdate.setCategoryName(formattedNewName);

        List<Discount> discounts = restaurantRepositoryService.getDiscounts();
        if (discounts != null && !formattedOldName.equals(formattedNewName)) {
            for (Discount discount : discounts) {
                if (discount != null
                        && discount.getScope() == DiscountScope.CATEGORIA
                        && discount.getTargetName() != null
                        && discount.getTargetName().equalsIgnoreCase(formattedOldName)) {
                    discount.setTargetName(formattedNewName);
                }
            }
        }

        restaurantRepositoryService.saveChanges();
    }

    @Override
    public void deleteCategoryName(String categoryName) throws InvalidCategoryException, CategoryNotFoundException, InvalidTextException {
        Validates.validateText(categoryName, "El nombre de la categoría no puede estar vacío");

        String nameFormatted = categoryName.trim();

        Category categoryToDelete = restaurantRepositoryService.getCategories()
                .stream()
                .filter(c -> c.getCategoryName().equalsIgnoreCase(nameFormatted))
                .findFirst()
                .orElseThrow(() -> new CategoryNotFoundException("La categoría " + nameFormatted + "no existe"));

        if (categoryToDelete.getProducts() != null && !categoryToDelete.getProducts().isEmpty()) {
            Set<Integer> categoryProductIds = new HashSet<>();
            for (Product product : categoryToDelete.getProducts()) {
                if (product != null) {
                    categoryProductIds.add(product.getIdProduct());
                }
            }

            List<Order> orders = restaurantRepositoryService.getOrders();
            if (orders != null && !categoryProductIds.isEmpty()) {
                for (Order order : orders) {
                    if (order != null
                            && (order.getOrderStatus() == OrderStatus.ABIERTO || order.getOrderStatus() == OrderStatus.ENTREGADO)
                            && order.getDetails() != null) {
                        for (OrderDetail detail : order.getDetails()) {
                            if (detail != null && detail.getProduct() != null
                                    && categoryProductIds.contains(detail.getProduct().getIdProduct())) {
                                throw new InvalidCategoryException(
                                        "No se puede eliminar la categoría '" + categoryToDelete.getCategoryName()
                                        + "' porque tiene productos en el pedido activo #" + order.getOrderId() + ".");
                            }
                        }
                    }
                }
            }
        }

        restaurantRepositoryService.getCategories().remove(categoryToDelete);
        restaurantRepositoryService.saveChanges();
    }

    @Override
    public Category getCategoryOfProduct(Product product) throws InvalidCategoryException {
        if (product == null) {
            throw new InvalidCategoryException("El producto no puede ser nulo");
        }
        return restaurantRepositoryService.getCategories()
                .stream()
                .filter(c -> c.getProducts() != null && c.getProducts().stream()
                        .anyMatch(p -> p.getIdProduct() == product.getIdProduct()
                                || (p.getNameProduct() != null && p.getNameProduct().equalsIgnoreCase(product.getNameProduct()))))
                .findFirst()
                .orElseThrow( () -> new InvalidCategoryException("El producto no está asociado a ninguna categoría"));
    }

    public List<Category> getCategories() {
        return restaurantRepositoryService.getCategories();
    }
}
