package com.devtalles.proyecto.service;

import com.devtalles.proyecto.exceptions.InvalidTextException;
import com.devtalles.proyecto.exceptions.UserAlreadyExistsException;
import com.devtalles.proyecto.exceptions.UserNotFoundException;
import com.devtalles.proyecto.interfaces.UserRepository;
import com.devtalles.proyecto.model.Order;
import com.devtalles.proyecto.model.RoleUser;
import com.devtalles.proyecto.model.User;
import com.devtalles.proyecto.repository.RestaurantRepositoryService;
import com.devtalles.proyecto.utils.Validates;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class UserService implements UserRepository {

    private final RestaurantRepositoryService restaurantRepositoryService;

    public UserService(RestaurantRepositoryService restaurantRepositoryService) {
        this.restaurantRepositoryService = restaurantRepositoryService;
    }

    @Override
    public RoleUser determineRoleByEmail(String email) {
        if(email.contains("@admin.")) {
            return RoleUser.ADMINISTRADOR;
        }
        return RoleUser.MESERO;
    }

    @Override
    public User registerUser(String userName, String email) throws InvalidTextException, UserAlreadyExistsException {
        Validates.validateText(userName, "El nombre de usuario no puede ser nulo o vacío");
        Validates.validateText(email, "El email no puede ser nulo o vacío");

        String formattedUserName = userName.trim();
        String formattedEmail = email.trim();

        if(formattedUserName.contains(" ") || formattedUserName.length() > 10) {
            throw new IllegalArgumentException("El nombre de usuario no puede contener espacios ni superar los 10 caracteres");
        }

        if (!formattedEmail.contains("@") || !formattedEmail.contains(".") || formattedEmail.contains(" ") || formattedEmail.length() > 254) {
            throw new IllegalArgumentException("El correo electrónico no tiene un formato válido.");
        }

        boolean existsName = restaurantRepositoryService.getUsers()
                .stream()
                .anyMatch(u -> u.getUserName().equalsIgnoreCase(formattedUserName));

        if(existsName) {
            throw new UserAlreadyExistsException("Ya existe un usuario registrado con el nombre de usuario: " + formattedUserName);
        }

        boolean existsEmail = restaurantRepositoryService.getUsers()
                .stream()
                .anyMatch(u -> u.getEmail().equalsIgnoreCase(formattedEmail));

        if(existsEmail) {
            throw new UserAlreadyExistsException("Ya existe un usuario registrado con el correo: " + formattedEmail);
        }

        RoleUser assignedRole = determineRoleByEmail(formattedEmail);
        int newId = restaurantRepositoryService.getUsers()
                .stream()
                .mapToInt(User::getId)
                .max()
                .orElse(0) + 1;

        User newUser = new User(newId, formattedUserName, formattedEmail, assignedRole);
        restaurantRepositoryService.getUsers().add(newUser);
        restaurantRepositoryService.saveChanges();

        return newUser;
    }

    @Override
    public Optional<User> login(String userName, String email) {
        if (email == null || email.isBlank() || userName == null || userName.isBlank()) {
            return Optional.empty();
        }
        return restaurantRepositoryService.getUsers()
                .stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(email)
                && u.getUserName().equalsIgnoreCase(userName))
                .findFirst();
    }

    @Override
    public List<Order> getOrdersByWaiterId(int waiterId) throws UserNotFoundException {
        User waiter = restaurantRepositoryService.getUsers()
                .stream()
                .filter(u -> u.getId() == waiterId && u.getRoleUser() == RoleUser.MESERO)
                .findFirst()
                .orElseThrow(() -> new UserNotFoundException("No se encontró un mesero con el ID especificado."));

        return waiter.getOrders();
    }

    public User getUserById(int userId) throws UserNotFoundException {
        return restaurantRepositoryService.getUsers()
                .stream()
                .filter(u -> u.getId() == userId)
                .findFirst()
                .orElseThrow(() -> new UserNotFoundException("No se encontró un usuario con el ID especificado."));
    }

    public User getUserByIdOrder(int orderId) throws UserNotFoundException {
        return restaurantRepositoryService.getUsers().stream()
                .filter(user -> user.getRoleUser() == RoleUser.MESERO)
                .filter(user -> user.getOrders() != null)
                .filter(user -> user.getOrders().stream()
                        .anyMatch(order -> order != null && order.getOrderId() == orderId))
                    .findFirst()
                    .orElseThrow(() -> new UserNotFoundException(
                            "No se encontró un mesero asociado con el pedido " + orderId));
    }
}
