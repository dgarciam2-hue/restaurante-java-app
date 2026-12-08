package com.devtalles.proyecto.controller;

import com.devtalles.proyecto.exceptions.*;
import com.devtalles.proyecto.model.*;
import com.devtalles.proyecto.service.*;
import com.devtalles.proyecto.utils.RestaurantAlert;
import com.devtalles.proyecto.utils.ReusableCards;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import lombok.Setter;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class AdminController {
    private static final DateTimeFormatter INVOICE_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm");
    @Setter
    private UserService userService;

    private CategoryService categoryService;

    public void setCategoryService(CategoryService categoryService) {
        this.categoryService = categoryService;
        renderCategories();
    }

    @Setter
    private ProductService productService;
    @Setter
    private TableService tableService;
    @Setter
    private DiscountService discountService;
    @Setter
    private CustomerService customerService;
    @Setter
    private OrderDetailService orderDetailService;
    @Setter
    private OrderService orderService;
    @Setter
    private InvoiceService invoiceService;

    @FXML private Button btnLogout;

    @FXML private Label lblUserName;
    @FXML private Label lblUserInitial;
    @FXML private Label lblUserStatus;
    @FXML private Label lblDiscountTarget;
    @FXML private Label lblCategoryModalTitle;
    @FXML private Label lblDiscountModalTitle;
    @FXML private Label lblProductModalTitle;
    @FXML private Label lblContainerCategory;
    @FXML private Label lblDescriptionContainerCategory;

    @FXML private VBox viewCategories;
    @FXML private VBox viewTables;
    @FXML private VBox viewDiscounts;
    @FXML private VBox viewInvoices;
    @FXML private VBox viewProducts;
    @FXML private VBox viewOrders;

    @FXML private TextField txtCategoryName;
    @FXML private TextField txtTableNumber;
    @FXML private TextField txtDiscountPercentage;
    @FXML private TextField txtDiscountId;
    @FXML private TextField txtDiscountDescription;
    @FXML private TextField txtDiscountTarget;
    @FXML private TextField txtProductName;
    @FXML private TextField txtProductDescription;
    @FXML private TextField txtProductPrice;
    @FXML private TextField txtProductId;
    @FXML private TextField txtProductStock;
    @FXML private TextField txtCategoryContainerName;

    @FXML private StackPane modalCategoryOverlay;
    @FXML private StackPane modalTableOverlay;
    @FXML private StackPane modalDiscountOverlay;
    @FXML private StackPane modalProductOverlay;

    @FXML private VBox categoriesContainer;
    @FXML private FlowPane productsContainer;
    @FXML private VBox tablesContainer;
    @FXML private FlowPane discountsContainer;
    @FXML private FlowPane ordersContainer;
    @FXML private FlowPane invoicesContainer;

    @FXML private ToggleGroup discountTypeGroup;

    @FXML private ToggleButton tbAll;
    @FXML private ToggleButton tbCategory;
    @FXML private ToggleButton tbProduct;
    @FXML private ToggleButton tbMonday;
    @FXML private ToggleButton tbTuesday;
    @FXML private ToggleButton tbWednesday;
    @FXML private ToggleButton tbThursday;
    @FXML private ToggleButton tbFriday;
    @FXML private ToggleButton tbSaturday;
    @FXML private ToggleButton tbSunday;

    @FXML private VBox boxDiscountTarget;

    private Category editingCategory = null;
    private Product editingProduct = null;
    private Discount editingDiscount = null;

    public void setLoggedUser(User user) {
        if(user != null && user.getUserName() != null) {
            lblUserName.setText(user.getUserName());
            String initial = user.getUserName().substring(0,1).toUpperCase();
            lblUserInitial.setText(initial);
            String status = user.getRoleUser().name();
            lblUserStatus.setText(status);
        }
    }

    @FXML
    public void handleUser() {
        btnLogout.setManaged(true);
        btnLogout.setVisible(true);
    }

    @FXML
    public void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/AuthView.fxml"));
            Parent root = loader.load();

            AuthController authController = loader.getController();
            authController.setUserService(this.userService);
            authController.setCategoryService(this.categoryService);
            authController.setProductService(this.productService);
            authController.setTableService(this.tableService);
            authController.setDiscountService(this.discountService);
            authController.setCustomerService(this.customerService);
            authController.setOrderDetailService(this.orderDetailService);
            authController.setOrderService(this.orderService);
            authController.setInvoiceService(this.invoiceService);

            Stage currentStage = (Stage) lblUserName.getScene().getWindow();
            currentStage.getScene().setRoot(root);
            currentStage.setTitle("Sazón - Sistema de Gestión de Restaurante");

        } catch (IOException e) {
            RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Error", "No se pudo cerrar sesión correctamente.", "Aceptar");
        }
    }

    @FXML
    public void handleCategories() {
        showSection(viewCategories);
        renderCategories();
    }

    @FXML
    public void handleOpenNewCategoryModal() {
        this.editingCategory = null;
        if (lblCategoryModalTitle != null) lblCategoryModalTitle.setText("Nueva Categoría");
        txtCategoryName.clear();
        modalCategoryOverlay.setVisible(true);
        modalCategoryOverlay.setManaged(true);
        txtCategoryName.requestFocus();
    }

    public void handleOpenEditCategoryModal(Category category) {
        this.editingCategory = category;
        if (lblCategoryModalTitle != null) lblCategoryModalTitle.setText("Editar Categoría");
        txtCategoryName.setText(category.getCategoryName());
        modalCategoryOverlay.setVisible(true);
        modalCategoryOverlay.setManaged(true);
        txtCategoryName.requestFocus();
    }

    @FXML
    public void handleCloseCategoryModal() {
        modalCategoryOverlay.setVisible(false);
        modalCategoryOverlay.setManaged(false);
    }

    @FXML
    public void handleAddOrUpdateCategory() {
        String categoryName = txtCategoryName.getText();

        try {
            if(editingCategory == null) {
                Category newCategory = categoryService.addCategory(categoryName);
                RestaurantAlert.showSuccess(lblCategoryModalTitle.getScene().getWindow(), "Registro Exitoso",
                        "Categoría registrada correctamente: " + newCategory.getCategoryName(), "Aceptar");
            }
            else {
                categoryService.updateCategory(editingCategory.getCategoryName(), categoryName);
                RestaurantAlert.showSuccess(lblCategoryModalTitle.getScene().getWindow(), "Actualización Exitosa",
                        "Categoría actualizada correctamente: " + categoryName, "Aceptar");
            }

            renderCategories();
            handleCloseCategoryModal();

        } catch (InvalidTextException | InvalidCategoryException | CategoryNotFoundException e) {
            RestaurantAlert.showError(lblCategoryModalTitle.getScene().getWindow(), "Error en registro", e.getMessage(), "Aceptar");
        }
    }

    public void handleDeleteCategory(Category category) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirmar eliminación");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("¿Estás seguro de que deseas eliminar la categoría '" + category.getCategoryName() + "'?");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    categoryService.deleteCategoryName(category.getCategoryName());
                    RestaurantAlert.showSuccess(lblCategoryModalTitle.getScene().getWindow(), "Eliminación Exitosa", "Categoría eliminada correctamente.", "Aceptar");
                    renderCategories();
                } catch (Exception e) {
                    RestaurantAlert.showError(lblCategoryModalTitle.getScene().getWindow(), "Error", e.getMessage(), "Aceptar");
                }
            }
        });
    }

    public void renderCategories() {
        categoriesContainer.getChildren().clear();

        List<Category> categories = categoryService.getCategories();

        for (Category category: categories) {
            HBox cardNode = createCategoryCardNode(category);
            categoriesContainer.getChildren().add(cardNode);
        }
    }

    public void renderProducts(Category category) {
        productsContainer.getChildren().clear();

        List<Product> products = category.getProducts();

        for(Product product: products) {
            VBox cardNode = createProductCardNode(category, product);
            productsContainer.getChildren().add(cardNode);
        }
    }

    public void handleOpenNewProductModal(String nameCategory) {
        this.editingProduct = null;
        if (lblProductModalTitle != null) lblProductModalTitle.setText("Nuevo Producto");
        txtCategoryContainerName.setText(nameCategory);
        txtCategoryContainerName.setDisable(true);
        txtProductName.clear();
        txtProductDescription.clear();
        txtProductPrice.clear();
        txtProductId.setDisable(false);
        txtProductId.clear();
        txtProductStock.clear();
        modalProductOverlay.setVisible(true);
        modalProductOverlay.setManaged(true);
        txtProductName.requestFocus();
    }

    public void handleOpenEditProductModal(String nameCategory, Product product) {
        this.editingProduct = product;
        if (lblProductModalTitle != null) lblProductModalTitle.setText("Editar Producto");
        txtCategoryContainerName.setText(nameCategory);
        txtCategoryContainerName.setDisable(true);
        txtProductName.setText(product.getNameProduct());
        txtProductDescription.setText(product.getDescriptionProduct());
        txtProductPrice.setText(String.valueOf(product.getPriceProduct()));
        txtProductId.setText(String.valueOf(product.getIdProduct()));
        txtProductId.setDisable(true);
        txtProductStock.setText(String.valueOf(product.getStockProduct()));
        modalProductOverlay.setVisible(true);
        modalProductOverlay.setManaged(true);
        txtProductName.requestFocus();
    }

    public void handleShowCategoryProducts(Category category) {
        lblContainerCategory.setText(category.getCategoryName());
        lblDescriptionContainerCategory.setText("Categoría / " + category.getCategoryName() +
                " · " + category.getProducts().size() + " producto(s) en esta categoría");
        showSection(viewProducts);
        renderProducts(category);
    }

    @FXML
    public void handleCloseProductModal() {
        modalProductOverlay.setManaged(false);
        modalProductOverlay.setVisible(false);
    }

    @FXML
    public void handleAddOrUpdateProduct() {
        String categoryName = txtCategoryContainerName.getText();
        String nameProduct = txtProductName.getText();
        String descriptionProduct = txtProductDescription.getText();
        String priceProduct = txtProductPrice.getText().trim();
        String idProduct = txtProductId.getText().trim();
        String stockProduct = txtProductStock.getText().trim();
        if(priceProduct.isEmpty() || idProduct.isEmpty() || stockProduct.isEmpty()) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Campos incompletos", "Por favor completa todos los campos.", "Aceptar");
            return;
        }

        try {
            double price = Double.parseDouble(priceProduct);
            int id = Integer.parseInt(idProduct);
            int stock = Integer.parseInt(stockProduct);
            Product product = new Product(nameProduct, descriptionProduct, price, true, id, stock);

            if(editingProduct == null) {
                productService.addProduct(categoryName, product);
                RestaurantAlert.showSuccess(lblProductModalTitle.getScene().getWindow(), "Registro Exitoso",
                        "Id del producto registrado: " + id, "Aceptar");
            }
            else {
                productService.updateProduct(id, product);
                RestaurantAlert.showSuccess(lblProductModalTitle.getScene().getWindow(), "Actualización Exitosa",
                        "Producto actualizado correctamente.", "Aceptar");
            }

            Category containerCategory = categoryService.getCategoryByName(categoryName);
            handleShowCategoryProducts(containerCategory);
            renderProducts(containerCategory);
            handleCloseProductModal();

        } catch (NumberFormatException e) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Formato inválido",
                    "Precio, ID y stock deben ser valores numéricos válidos.", "Aceptar");
        } catch(CategoryNotFoundException | InvalidProductException | InvalidObjectException | InvalidTextException
                | ProductNotFoundException e) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error en registro", e.getMessage(), "Aceptar");
        }

    }

    public void handleDeleteProduct(String nameCategory, Product product) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirmar eliminación");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("¿Estás seguro de que deseas eliminar el producto '" + product.getNameProduct() + "'" +
                " de la categoría " + nameCategory);

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    productService.deleteProduct(product.getIdProduct());
                    RestaurantAlert.showSuccess(lblProductModalTitle.getScene().getWindow(), "Eliminación Exitosa", "Producto eliminado correctamente.", "Aceptar");

                    Category containerCategory = categoryService.getCategoryByName(nameCategory);
                    handleShowCategoryProducts(containerCategory);
                    renderProducts(containerCategory);

                } catch (Exception e) {
                    RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error", e.getMessage(), "Aceptar");
                }
            }
        });
    }

    public void handleChangeProductAvailability(Category category, Product product) {
        boolean isAvailable = product.isAvailabilityProduct();

        try {
            if(isAvailable) {
                productService.NoAvailableProduct(product.getIdProduct());
            }
            else {
                productService.availableProduct(product.getIdProduct());
            }

            renderProducts(category);

        } catch(ProductNotFoundException | InvalidProductException e) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error en cambio de estado", e.getMessage(), "Aceptar");
        }
    }

    @FXML
    public void handleTables() {
        showSection(viewTables);
        renderTables();
    }

    @FXML
    public void handleOpenNewTableModal() {
        txtTableNumber.clear();
        modalTableOverlay.setManaged(true);
        modalTableOverlay.setVisible(true);
        modalTableOverlay.requestFocus();
    }

    @FXML
    public void handleCloseTableModal() {
        modalTableOverlay.setManaged(false);
        modalTableOverlay.setVisible(false);
    }

    @FXML
    public void handleAddTable(){
        String numberTable = txtTableNumber.getText().trim();

        if(numberTable.isEmpty()) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Campos incompletos", "Por favor completa todos los campos.", "Aceptar");
            return;
        }

        try {
            int number = Integer.parseInt(numberTable);
            tableService.addTable(number);
            RestaurantAlert.showSuccess(lblProductModalTitle.getScene().getWindow(), "Registro Exitoso",
                    "Número de mesa registrada: " + number, "Aceptar");

            renderTables();
            handleCloseTableModal();

        } catch (NumberFormatException e) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Formato inválido",
                    "El número de mesa debe ser un número entero válido.", "Aceptar");
        } catch (InvalidTableException e) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error en registro", e.getMessage(), "Aceptar");
        }
    }

    public void handleDeleteTable(Table table) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirmar eliminación");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("¿Estás seguro de que deseas eliminar la mesa '" + table.getNumberTable() + "'?");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    tableService.deleteTable(table.getNumberTable());
                    RestaurantAlert.showSuccess(lblProductModalTitle.getScene().getWindow(), "Eliminación Exitosa", "Mesa eliminada correctamente.", "Aceptar");
                    renderTables();
                } catch (Exception e) {
                    RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error", e.getMessage(), "Aceptar");
                }
            }
        });
    }

    public void renderTables() {
        tablesContainer.getChildren().clear();

        List<Table> tables = tableService.getTables();

        for (Table table: tables) {
            HBox cardNode = createTableCardNode(table);
            tablesContainer.getChildren().add(cardNode);
        }
    }

    @FXML
    public void handleDiscounts() {
        showSection(viewDiscounts);
        renderDiscounts();
    }

    public void renderDiscounts() {
        discountsContainer.getChildren().clear();

        List<Discount> discounts = discountService.getDiscounts();

        for(Discount discount: discounts) {
            VBox cardNode = createDiscountCardNode(discount);
            discountsContainer.getChildren().add(cardNode);
        }
    }

    @FXML
    public void handleOpenNewDiscountModal() {
        this.editingDiscount = null;
        lblDiscountModalTitle.setText("Nuevo descuento");
        txtDiscountId.clear();
        txtDiscountId.setDisable(false);
        txtDiscountDescription.clear();
        txtDiscountTarget.clear();
        txtDiscountPercentage.clear();
        tbMonday.setSelected(true);
        tbAll.setSelected(true);
        handleDiscountScopeChange();
        modalDiscountOverlay.setManaged(true);
        modalDiscountOverlay.setVisible(true);
        modalDiscountOverlay.requestFocus();
    }

    @FXML
    public void handleOpenEditDiscountModal(Discount discount) {
        this.editingDiscount = discount;
        lblDiscountModalTitle.setText("Editar descuento");
        txtDiscountId.setText(String.valueOf(discount.getIdDiscount()));
        txtDiscountId.setDisable(true);
        txtDiscountDescription.setText(discount.getDescription());
        txtDiscountTarget.setText(discount.getTargetName());
        txtDiscountPercentage.setText(String.valueOf(discount.getPercentage()));

        if (discount.getDayWeek() != null) {
            switch (discount.getDayWeek()) {
                case MONDAY -> tbMonday.setSelected(true);
                case TUESDAY -> tbTuesday.setSelected(true);
                case WEDNESDAY -> tbWednesday.setSelected(true);
                case THURSDAY -> tbThursday.setSelected(true);
                case FRIDAY -> tbFriday.setSelected(true);
                case SATURDAY -> tbSaturday.setSelected(true);
                case SUNDAY -> tbSunday.setSelected(true);
            }
        } else {
            tbMonday.setSelected(true);
        }

        if (discount.getScope() != null) {
            switch (discount.getScope()) {
                case CATEGORIA -> tbCategory.setSelected(true);
                case PRODUCTO -> tbProduct.setSelected(true);
                case TODOS -> tbAll.setSelected(true);
            }
        } else {
            tbAll.setSelected(true);
        }
        handleDiscountScopeChange();

        modalDiscountOverlay.setManaged(true);
        modalDiscountOverlay.setVisible(true);
        txtDiscountDescription.requestFocus();
    }

    @FXML
    public void handleCloseDiscountModal() {
        modalDiscountOverlay.setManaged(false);
        modalDiscountOverlay.setVisible(false);
    }

    @FXML
    public void handleDiscountScopeChange() {
        Toggle selected = discountTypeGroup.getSelectedToggle();

        if(selected == tbCategory) {
            lblDiscountTarget.setText("Nombre de la categoría");
            txtDiscountTarget.setPromptText("Ej. Bebidas, Postres...");
            boxDiscountTarget.setManaged(true);
            boxDiscountTarget.setVisible(true);
        }
        else if(selected == tbProduct) {
            lblDiscountTarget.setText("Nombre del producto");
            txtDiscountTarget.setPromptText("Ej. Pizza Hawaiana");
            boxDiscountTarget.setManaged(true);
            boxDiscountTarget.setVisible(true);
        }
        else {
            boxDiscountTarget.setManaged(false);
            boxDiscountTarget.setVisible(false);
        }
    }

    @FXML
    public void handleAddOrUpdateDiscount() {
        String idDiscount = txtDiscountId.getText().trim();
        String percentageDiscount = txtDiscountPercentage.getText().trim();
        if(idDiscount.isEmpty() || percentageDiscount.isEmpty()) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Campos incompletos", "Por favor completa todos los campos.", "Aceptar");
            return;
        }
        String description = txtDiscountDescription.getText();
        DayOfWeek dayOfWeek = tbMonday.isSelected() ? DayOfWeek.MONDAY
                : tbTuesday.isSelected() ? DayOfWeek.TUESDAY
                : tbWednesday.isSelected() ? DayOfWeek.WEDNESDAY
                : tbThursday.isSelected() ? DayOfWeek.THURSDAY
                : tbFriday.isSelected() ? DayOfWeek.FRIDAY
                : tbSaturday.isSelected() ? DayOfWeek.SATURDAY
                : DayOfWeek.SUNDAY;
        DiscountScope scope = tbCategory.isSelected() ? DiscountScope.CATEGORIA
                : tbProduct.isSelected()  ? DiscountScope.PRODUCTO
                : DiscountScope.TODOS;
        String targetName = scope != DiscountScope.CATEGORIA && scope != DiscountScope.PRODUCTO ? null
                : txtDiscountTarget.getText();

        try {
            int id = Integer.parseInt(idDiscount);
            double percentage = Double.parseDouble(percentageDiscount);
            if(editingDiscount == null) {
                discountService.addDiscount(id, description, dayOfWeek, percentage, scope, targetName, true);
                RestaurantAlert.showSuccess(lblProductModalTitle.getScene().getWindow(), "Registro Exitoso",
                        "ID de descuento registrado: " + id, "Aceptar");
            }
            else {
                Discount discount = new Discount(id,description,dayOfWeek,percentage,scope,targetName,editingDiscount.isActive());
                discountService.updateDiscount(id, discount);
                RestaurantAlert.showSuccess(lblProductModalTitle.getScene().getWindow(), "Actualización Exitosa",
                        "Descuento #" + id + " actualizado correctamente.", "Aceptar");
            }

            renderDiscounts();
            handleCloseDiscountModal();
        } catch (NumberFormatException e) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Formato inválido",
                    "El ID y el porcentaje del descuento deben ser valores numéricos válidos.", "Aceptar");
        } catch (InvalidDiscountException | InvalidTextException | InvalidObjectException |
                CategoryNotFoundException | ProductNotFoundException | DiscountNotFoundException e) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error en registro", e.getMessage(), "Aceptar");
        }
    }

    public void handleChangeDiscountActive(Discount discount) {
        boolean isActive = discount.isActive();

        try {
            if(isActive)
                discountService.deActivateDiscount(discount.getIdDiscount());
            else
                discountService.activateDiscount(discount.getIdDiscount());

            renderDiscounts();
        }catch (InvalidDiscountException | DiscountNotFoundException e) {
            RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error en cambio de estado", e.getMessage(), "Aceptar");
        }
    }

    public void handleDeleteDiscount(Discount discount) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirmar eliminación");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("¿Estás seguro de que deseas eliminar el descuento '" + discount.getIdDiscount() + "'?");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    discountService.deleteDiscount(discount.getIdDiscount());
                    RestaurantAlert.showSuccess(lblProductModalTitle.getScene().getWindow(), "Eliminación Exitosa", "Descuento eliminado correctamente.", "Aceptar");
                    renderDiscounts();
                } catch (Exception e) {
                    RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error", e.getMessage(), "Aceptar");
                }
            }
        });
    }

    @FXML
    public void handleInvoices() {
        showSection(viewInvoices);
        renderInvoices();
    }

    public void renderInvoices() {
        invoicesContainer.getChildren().clear();

        List<Invoice> invoices = invoiceService.getInvoices();

        for (Invoice invoice : invoices) {
            VBox cardNode = createInvoiceCardNode(invoice);
            invoicesContainer.getChildren().add(cardNode);
        }
    }

    private VBox createInvoiceCardNode(Invoice invoice) {
        VBox card = new VBox(14.0);
        card.getStyleClass().add("discount-item-card");
        card.setPrefWidth(390.0);
        card.setMinWidth(390.0);
        card.setMaxWidth(390.0);
        card.setMinHeight(355.0);

        HBox headerBox = createInvoiceHeaderBox(invoice);
        GridPane contextBox = createInvoiceContextBox(invoice);
        VBox summaryBox = createInvoiceSummaryBox(invoice);
        HBox totalBox = createInvoiceTotalBox(invoice);

        card.getChildren().addAll(headerBox, contextBox, summaryBox, totalBox);
        return card;
    }

    private HBox createInvoiceHeaderBox(Invoice invoice) {
        boolean isDelivery = invoice instanceof InvoiceDelivery;

        StackPane iconSvg = new StackPane();
        iconSvg.getStyleClass().add(isDelivery ? "empty-order-bag-icon" : "icon-table-orange");

        StackPane iconBox = new StackPane(iconSvg);
        iconBox.getStyleClass().add("category-icon-box");

        String orderId = (invoice.getOrder() != null)
                ? String.valueOf(invoice.getOrder().getOrderId())
                : "—";

        Label lblTitle = new Label("Factura · Pedido #" + orderId);
        lblTitle.getStyleClass().add("invoice-card-title");

        LocalDateTime dateTime = (invoice.getIssueDate() != null)
                ? invoice.getIssueDate()
                : (invoice.getOrder() != null ? invoice.getOrder().getDate() : null);
        String formattedDate = (dateTime != null) ? dateTime.format(INVOICE_DATE_FORMATTER) : "--/--/---- · --:--";

        Label lblSubtitle = new Label(formattedDate);
        lblSubtitle.getStyleClass().add("invoice-card-subtitle");

        VBox titleBox = new VBox(2.0, lblTitle, lblSubtitle);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblBadge = new Label(isDelivery ? "Domicilio" : "En mesa");
        if (isDelivery) {
            lblBadge.getStyleClass().add("order-type-pill");
        } else {
            lblBadge.getStyleClass().addAll("order-status-pill", "status-abierto");
        }
        lblBadge.setMinWidth(Region.USE_PREF_SIZE);

        HBox header = new HBox(12.0, iconBox, titleBox, spacer, lblBadge);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private GridPane createInvoiceContextBox(Invoice invoice) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("discount-details-box");
        grid.setHgap(14.0);
        grid.setVgap(8.0);

        ColumnConstraints colKey = new ColumnConstraints();
        colKey.setMinWidth(112.0);
        colKey.setPrefWidth(112.0);
        colKey.setMaxWidth(112.0);

        ColumnConstraints colValue = new ColumnConstraints();
        colValue.setHgrow(Priority.ALWAYS);
        colValue.setFillWidth(true);

        grid.getColumnConstraints().addAll(colKey, colValue);

        if (invoice instanceof InvoiceTable invoiceTable) {
            addInvoiceInfoRow(grid, 0, "Mesa", String.valueOf(invoiceTable.getNumberTable()));
            addInvoiceInfoRow(grid, 1, "Propina", formatInvoiceTipStatus(invoiceTable));
        } else if (invoice instanceof InvoiceDelivery invoiceDelivery) {
            String customerName = (invoiceDelivery.getNameCustomer() != null && !invoiceDelivery.getNameCustomer().isBlank())
                    ? invoiceDelivery.getNameCustomer()
                    : "Sin cliente";
            String address = (invoiceDelivery.getDeliveryAddress() != null && !invoiceDelivery.getDeliveryAddress().isBlank())
                    ? invoiceDelivery.getDeliveryAddress()
                    : "—";

            addInvoiceInfoRow(grid, 0, "Cliente", customerName);
            addInvoiceInfoRow(grid, 1, "Teléfono", formatInvoicePhone(invoiceDelivery.getPhoneCustomer()));
            addInvoiceInfoRow(grid, 2, "Dirección de entrega", address);
            addInvoiceInfoRow(grid, 3, "Zona de entrega", "Zona " + invoiceDelivery.getDeliveryZone());
        }

        return grid;
    }

    private void addInvoiceInfoRow(GridPane grid, int rowIndex, String key, String value) {
        Label lblKey = new Label(key);
        lblKey.getStyleClass().add("invoice-info-key");
        lblKey.setWrapText(true);
        lblKey.setMinHeight(Region.USE_PREF_SIZE);

        Label lblValue = new Label(value);
        lblValue.getStyleClass().add("invoice-info-value");
        lblValue.setWrapText(true);
        lblValue.setMaxWidth(Double.MAX_VALUE);
        lblValue.setMinHeight(Region.USE_PREF_SIZE);

        grid.add(lblKey, 0, rowIndex);
        grid.add(lblValue, 1, rowIndex);
    }

    private VBox createInvoiceSummaryBox(Invoice invoice) {
        VBox summaryBox = new VBox(8.0);

        summaryBox.getChildren().add(createInvoiceSummaryRow(
                "Subtotal",
                formatInvoiceMoney(invoice.getSubtotal()),
                "invoice-line-value"
        ));

        if (invoice.getDiscountTotal() > 0) {
            summaryBox.getChildren().add(createInvoiceSummaryRow(
                    "Descuentos",
                    "-" + formatInvoiceMoney(invoice.getDiscountTotal()),
                    "invoice-line-discount"
            ));
        }

        int taxRatePct = (int) Math.round(Invoice.TAX_RATE * 100);
        summaryBox.getChildren().add(createInvoiceSummaryRow(
                "Impuesto al consumo (" + taxRatePct + "%)",
                formatInvoiceMoney(invoice.getTax()),
                "invoice-line-value"
        ));

        if (invoice instanceof InvoiceTable invoiceTable) {
            summaryBox.getChildren().add(createInvoiceSummaryRow(
                    "Propina",
                    formatInvoiceMoney(invoiceTable.getTipAmount()),
                    "invoice-line-value"
            ));
        } else if (invoice instanceof InvoiceDelivery invoiceDelivery) {
            summaryBox.getChildren().add(createInvoiceSummaryRow(
                    "Valor de domicilio (zona " + invoiceDelivery.getDeliveryZone() + ")",
                    formatInvoiceMoney(invoiceDelivery.getDeliveryFee()),
                    "invoice-line-value"
            ));
        }

        return summaryBox;
    }

    private HBox createInvoiceSummaryRow(String labelText, String valueText, String valueStyleClass) {
        Label lblLeft = new Label(labelText);
        lblLeft.getStyleClass().add("invoice-line-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblRight = new Label(valueText);
        lblRight.getStyleClass().add(valueStyleClass);
        lblRight.setMinWidth(Region.USE_PREF_SIZE);

        HBox row = new HBox(10.0, lblLeft, spacer, lblRight);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox createInvoiceTotalBox(Invoice invoice) {
        Label lblTotalTitle = new Label("Total");
        lblTotalTitle.getStyleClass().add("invoice-total-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblTotalValue = new Label(formatInvoiceMoney(invoice.getTotal()));
        lblTotalValue.getStyleClass().add("invoice-total-value");
        lblTotalValue.setMinWidth(Region.USE_PREF_SIZE);

        HBox totalBox = new HBox(10.0, lblTotalTitle, spacer, lblTotalValue);
        totalBox.setAlignment(Pos.CENTER_LEFT);
        totalBox.getStyleClass().add("invoice-total-box");
        return totalBox;
    }

    private String formatInvoiceTipStatus(InvoiceTable invoiceTable) {
        TipType tipType = invoiceTable.getTipType();
        if (tipType == null || tipType == TipType.SIN_PROPINA || invoiceTable.getTipAmount() <= 0) {
            return "Sin propina";
        }
        long roundedPct = Math.round(invoiceTable.getTipPercentage());
        String pctText = (invoiceTable.getTipPercentage() == roundedPct)
                ? String.valueOf(roundedPct)
                : String.format(Locale.US, "%.1f", invoiceTable.getTipPercentage()).replace(".", ",");

        if (tipType == TipType.SUGERIDA) {
            return "Sugerida (" + pctText + "%)";
        }
        return "Personalizada (" + pctText + "%)";
    }

    private String formatInvoicePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return "—";
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() == 10) {
            return digits.substring(0, 3) + " " + digits.substring(3, 6) + " " + digits.substring(6);
        }
        return phone.trim();
    }

    private String formatInvoiceMoney(double amount) {
        return String.format(Locale.US, "$%,.0f", amount).replace(",", ".");
    }

    private void showSection(VBox targetView) {
        hideView(viewCategories);
        hideView(viewTables);
        hideView(viewDiscounts);
        hideView(viewInvoices);
        hideView(viewProducts);
        hideView(viewOrders);

        targetView.setVisible(true);
        targetView.setManaged(true);
    }

    private void hideView(VBox view) {
        view.setVisible(false);
        view.setManaged(false);
    }

    private HBox createCategoryCardNode(Category category) {
        HBox card = new HBox();
        card.getStyleClass().add("category-item-card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.setAlignment(Pos.CENTER_LEFT);

        card.setOnMouseClicked(event -> {
            handleShowCategoryProducts(category);
        });

        StackPane iconBox = createIconCategoryBox();
        VBox infoBox = createInfoCategoryBox(category);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAddProduct = new Button("+  Agregar producto");
        btnAddProduct.getStyleClass().add("btn-action-add");

        btnAddProduct.setOnAction(event -> {
            event.consume();
            handleOpenNewProductModal(category.getCategoryName());
        });

        Button btnEdit = new Button("✏ Editar");
        btnEdit.getStyleClass().add("btn-action-edit");

        btnEdit.setOnAction(event -> {
            event.consume();
            handleOpenEditCategoryModal(category);
        });

        Button btnDelete = new Button("🗑 Eliminar");
        btnDelete.getStyleClass().add("btn-action-delete");
        btnDelete.setOnAction(event -> {
            event.consume();
            handleDeleteCategory(category);
        });

        HBox actionsBox = new HBox(8.0, btnAddProduct, btnEdit, btnDelete);
        actionsBox.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(iconBox, infoBox, spacer, actionsBox);
        return card;
    }

    private HBox createTableCardNode(Table table) {
        HBox card = new HBox();
        card.getStyleClass().add("category-item-card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.setAlignment(Pos.CENTER_LEFT);

        StackPane iconBox = createIconTableBox();
        VBox infoBox = createInfoTableBox(table);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnDelete = new Button("🗑 Eliminar");
        btnDelete.getStyleClass().add("btn-action-delete");
        btnDelete.setOnAction(event -> {
            event.consume();
            handleDeleteTable(table);
        });

        HBox actionsBox = new HBox(8.0, btnDelete);
        actionsBox.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(iconBox, infoBox, spacer, actionsBox);
        return card;
    }

    private StackPane createIconCategoryBox() {
        StackPane iconBox = new StackPane();
        iconBox.getStyleClass().add("category-icon-box");

        StackPane iconSvg = new StackPane();
        iconSvg.getStyleClass().add("icon-tag-orange");

        iconBox.getChildren().add(iconSvg);
        return iconBox;
    }

    private StackPane createIconTableBox() {
        StackPane iconBox = new StackPane();
        iconBox.getStyleClass().add("category-icon-box");

        StackPane iconSvg = new StackPane();
        iconSvg.getStyleClass().add("icon-table-orange");

        iconBox.getChildren().add(iconSvg);
        return iconBox;
    }

    private VBox createInfoCategoryBox(Category category) {
        VBox infoBox = new VBox(2.0);
        infoBox.setAlignment(Pos.CENTER_LEFT);

        Label lblTitle = new Label(category.getCategoryName());
        lblTitle.getStyleClass().add("category-title");

        int count = getProductCount(category);
        String text = count + (count == 1 ? " producto" : " productos");

        Label lblSubtitle = new Label(text);
        lblSubtitle.getStyleClass().add("category-subtitle");

        infoBox.getChildren().addAll(lblTitle, lblSubtitle);
        return infoBox;
    }

    private VBox createInfoTableBox(Table table) {
        VBox infoBox = new VBox(4.0);
        infoBox.setAlignment(Pos.CENTER_LEFT);

        Label lblTitle = new Label("Mesa " + table.getNumberTable());
        lblTitle.getStyleClass().add("category-title");

        StackPane statusDot = new StackPane();
        statusDot.setMinSize(8, 8);
        statusDot.setMaxSize(8, 8);

        Label lblStatus = new Label();
        lblStatus.getStyleClass().add("category-subtitle");

        TableStatus status = table.getTableStatus();

        if (status != null) {
            switch (status) {
                case LIBRE -> {
                    statusDot.setStyle("-fx-background-color: #22c55e; -fx-background-radius: 50%;"); // Verde
                    lblStatus.setText("LIBRE");
                    lblStatus.setStyle("-fx-text-fill: #22c55e; -fx-font-weight: bold; -fx-font-size: 12px;");
                }
                case OCUPADA -> {
                    statusDot.setStyle("-fx-background-color: #ef4444; -fx-background-radius: 50%;"); // Rojo
                    lblStatus.setText("OCUPADA");
                    lblStatus.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold; -fx-font-size: 12px;");
                }
                case EN_FACTURACION -> { // Ajusta el nombre según la constante exacta en tu Enum TableStatus
                    statusDot.setStyle("-fx-background-color: #3b82f6; -fx-background-radius: 50%;"); // Azul
                    lblStatus.setText("EN FACTURACIÓN");
                    lblStatus.setStyle("-fx-text-fill: #3b82f6; -fx-font-weight: bold; -fx-font-size: 12px;");
                }
            }
        }

        HBox statusContainer = new HBox(6.0, statusDot, lblStatus);
        statusContainer.setAlignment(Pos.CENTER_LEFT);

        infoBox.getChildren().addAll(lblTitle, statusContainer);
        return infoBox;
    }

    private int getProductCount(Category category) {
        return category.getProducts() != null ? category.getProducts().size() : 0;
    }

    private VBox createDiscountCardNode(Discount discount) {
        VBox card = new VBox(16.0);
        card.getStyleClass().add("discount-item-card");
        card.setPrefWidth(340.0);
        card.setMinWidth(340.0);
        card.setMaxWidth(340.0);

        HBox headerBox = createDiscountHeaderBox(discount);
        HBox mainInfoBox = createDiscountMainInfoBox(discount);
        HBox detailsBox = createDiscountDetailsBox(discount);
        HBox actionsBox = createDiscountActionsBox(discount);

        card.getChildren().addAll(headerBox,mainInfoBox,detailsBox,actionsBox);
        return card;
    }

    private HBox createDiscountHeaderBox(Discount discount) {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);

        Label lblId = new Label("#" + discount.getIdDiscount());
        lblId.getStyleClass().add("discount-badge-id");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        StackPane statusDot = new StackPane();
        statusDot.setMinSize(8, 8);
        statusDot.setMaxSize(8, 8);

        Label lblStatus = new Label();
        boolean isActive = discount.isActive();

        if (isActive) {
            statusDot.setStyle("-fx-background-color: #22c55e; -fx-background-radius: 50%;");
            lblStatus.setText("Activo");
            lblStatus.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 12px;");
        } else {
            statusDot.setStyle("-fx-background-color: #ef4444; -fx-background-radius: 50%;");
            lblStatus.setText("Inactivo");
            lblStatus.setStyle("-fx-text-fill: #8e929f; -fx-font-weight: bold; -fx-font-size: 12px;");
        }

        HBox statusBadge = new HBox(6.0, statusDot, lblStatus);
        statusBadge.setAlignment(Pos.CENTER);
        statusBadge.getStyleClass().add("discount-badge-status");

        header.getChildren().addAll(lblId, spacer, statusBadge);
        return header;
    }

    private HBox createDiscountMainInfoBox(Discount discount) {
        HBox mainBox = new HBox(16.0);
        mainBox.setAlignment(Pos.CENTER_LEFT);

        Label lblNumber = new Label(String.valueOf(discount.getPercentage()));
        lblNumber.getStyleClass().add("discount-percent-number");
        lblNumber.setMinWidth(Region.USE_PREF_SIZE);

        Label lblSymbol = new Label("%");
        lblSymbol.getStyleClass().add("discount-percent-symbol");
        lblSymbol.setMinWidth(Region.USE_PREF_SIZE);

        HBox percentContent = new HBox(0.5, lblNumber, lblSymbol);
        percentContent.setAlignment(Pos.BASELINE_CENTER);
        percentContent.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(percentContent, Priority.NEVER);

        StackPane percentBox = new StackPane(percentContent);
        percentBox.getStyleClass().add("discount-percent-box");

        Label lblDescription = new Label(discount.getDescription());
        lblDescription.getStyleClass().add("discount-title");
        lblDescription.setWrapText(true);

        lblDescription.setMinWidth(0);
        lblDescription.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblDescription, Priority.ALWAYS);

        mainBox.getChildren().addAll(percentBox, lblDescription);
        return mainBox;
    }

    private HBox createDiscountDetailsBox(Discount discount) {
        HBox detailsBox = new HBox();
        detailsBox.getStyleClass().add("discount-details-box");
        detailsBox.setAlignment(Pos.CENTER_LEFT);

        String dayText = translateDayOfWeek(discount.getDayWeek());
        String scopeText = formatScope(discount.getScope().name());
        String targetText = discount.getTargetName() == null ? "Todos"
                : discount.getTargetName();

        VBox colDay = createDetailColumn("Día", dayText);
        VBox colScope = createDetailColumn("Alcance", scopeText);
        VBox colTarget = createDetailColumn("Objetivo", targetText);

        HBox.setHgrow(colDay, Priority.ALWAYS);
        HBox.setHgrow(colScope, Priority.ALWAYS);
        HBox.setHgrow(colTarget, Priority.ALWAYS);

        detailsBox.getChildren().addAll(colDay, colScope, colTarget);
        return detailsBox;
    }

    private HBox createDiscountActionsBox(Discount discount) {
        HBox actionsBox = new HBox(10.0);
        actionsBox.setAlignment(Pos.CENTER);

        Button btnToggle;
        String toggleText;

        if(discount.isActive()) {
            toggleText = "⏻  Desactivar";
            btnToggle = new Button(toggleText);
            btnToggle.getStyleClass().add("btn-discount-action-deActive");
        }
        else {
            toggleText = "⏻  Activar";
            btnToggle = new Button(toggleText);
            btnToggle.getStyleClass().add("btn-discount-action-active");
        }

        btnToggle.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnToggle, Priority.ALWAYS);
        btnToggle.setOnAction(event -> {
            event.consume();
            handleChangeDiscountActive(discount);
        });

        Button btnEdit = new Button("✏  Editar");
        btnEdit.getStyleClass().add("btn-action-edit");
        btnEdit.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnEdit, Priority.ALWAYS);
        btnEdit.setOnAction(event -> {
            event.consume();
            handleOpenEditDiscountModal(discount);
        });

        Button btnDelete = new Button("🗑  Eliminar");
        btnDelete.getStyleClass().add("btn-action-delete");
        btnDelete.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnDelete, Priority.ALWAYS);
        btnDelete.setOnAction(event -> {
            event.consume();
            handleDeleteDiscount(discount);
        });

        actionsBox.getChildren().addAll(btnToggle, btnEdit, btnDelete);
        return actionsBox;
    }

    private String translateDayOfWeek(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "Lunes";
            case TUESDAY -> "Martes";
            case WEDNESDAY -> "Miércoles";
            case THURSDAY -> "Jueves";
            case FRIDAY -> "Viernes";
            case SATURDAY -> "Sábado";
            case SUNDAY -> "Domingo";
        };
    }

    private String formatScope(String scope) {
        return switch (scope) {
            case "CATEGORIA" -> "Categoría";
            case "PRODUCTO" -> "Producto";
            default -> "Todos";
        };
    }

    private VBox createDetailColumn(String labelText, String valueText) {
        VBox col = new VBox(4.0);
        col.setAlignment(Pos.CENTER_LEFT);

        Label lblHeader = new Label(labelText);
        lblHeader.getStyleClass().add("category-subtitle");

        Label lblValue = new Label(valueText);
        lblValue.getStyleClass().add("discount-detail-value");

        col.getChildren().addAll(lblHeader, lblValue);
        return col;
    }

    private VBox createProductCardNode(Category category, Product product) {
        VBox card = new VBox(14.0);
        card.getStyleClass().add("discount-item-card");
        card.setPrefWidth(340.0);
        card.setMinWidth(340.0);
        card.setMaxWidth(340.0);

        HBox headerBox = createProductHeaderBox(product);
        VBox infoBox = createProductInfoBox(product);
        HBox priceStockBox = createProductPriceStockBox(product);
        VBox actionsBox = createProductActionsBox(category, product);

        card.getChildren().addAll(headerBox, infoBox, priceStockBox, actionsBox);
        return card;
    }

    private HBox createProductHeaderBox(Product product) {
        HBox header = new HBox(10.0);
        header.setAlignment(Pos.CENTER_LEFT);

        boolean isAvailable = product.isAvailabilityProduct();

        StackPane iconBox = new StackPane();
        iconBox.getStyleClass().add("product-icon-box");

        StackPane iconSvg = new StackPane();
        iconSvg.getStyleClass().add(isAvailable ? "icon-target-orange" : "icon-target-gray");
        iconBox.getChildren().add(iconSvg);

        Label lblId = new Label("#" + product.getIdProduct());
        lblId.getStyleClass().add("discount-badge-id");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        StackPane statusDot = new StackPane();
        statusDot.setMinSize(8, 8);
        statusDot.setMaxSize(8, 8);

        Label lblStatus = new Label();
        if (isAvailable) {
            statusDot.setStyle("-fx-background-color: #22c55e; -fx-background-radius: 50%;");
            lblStatus.setText("Disponible");
            lblStatus.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 12px;");
        } else {
            statusDot.setStyle("-fx-background-color: #8e929f; -fx-background-radius: 50%;");
            lblStatus.setText("No disponible");
            lblStatus.setStyle("-fx-text-fill: #d1d5db; -fx-font-weight: bold; -fx-font-size: 12px;");
        }

        HBox statusBadge = new HBox(6.0, statusDot, lblStatus);
        statusBadge.setAlignment(Pos.CENTER);
        statusBadge.getStyleClass().add("discount-badge-status");

        header.getChildren().addAll(iconBox, lblId, spacer, statusBadge);
        return header;
    }

    private VBox createProductInfoBox(Product product) {
        VBox infoBox = new VBox(6.0);
        infoBox.setAlignment(Pos.CENTER_LEFT);

        Label lblName = new Label(product.getNameProduct());
        lblName.getStyleClass().add(product.isAvailabilityProduct() ? "product-title" : "product-title-muted");

        Label lblDescription = new Label(product.getDescriptionProduct());
        lblDescription.getStyleClass().add("product-description");
        lblDescription.setWrapText(true);

        infoBox.getChildren().addAll(lblName, lblDescription);
        return infoBox;
    }

    private HBox createProductPriceStockBox(Product product) {
        HBox detailsBox = new HBox();
        detailsBox.getStyleClass().add("discount-details-box");
        detailsBox.setAlignment(Pos.CENTER_LEFT);

        String formattedPrice = String.format("$%,.0f", product.getPriceProduct()).replace(",", ".");
        Label lblPrice = new Label(formattedPrice);
        lblPrice.getStyleClass().add(product.isAvailabilityProduct() ? "product-price" : "product-price-muted");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        VBox stockCol = new VBox(2.0);
        stockCol.setAlignment(Pos.CENTER_RIGHT);

        Label lblStockHeader = new Label("Stock");
        lblStockHeader.getStyleClass().add("category-subtitle");

        int stock = product.getStockProduct();
        String stockText = stock + (stock == 1 ? " unidad" : " unidades");
        Label lblStockValue = new Label(stockText);
        lblStockValue.getStyleClass().add("discount-detail-value");

        stockCol.getChildren().addAll(lblStockHeader, lblStockValue);

        detailsBox.getChildren().addAll(lblPrice, spacer, stockCol);
        return detailsBox;
    }

    private VBox createProductActionsBox(Category category, Product product) {
        VBox actionsContainer = new VBox(10.0);

        boolean isAvailable = product.isAvailabilityProduct();

        StackPane eyeIcon = new StackPane();
        eyeIcon.getStyleClass().add(isAvailable ? "icon-eye-off" : "icon-eye-on");

        Button btnToggleAvailability = new Button(
                isAvailable ? "Marcar como no disponible" : "Marcar como disponible",
                eyeIcon
        );
        btnToggleAvailability.getStyleClass().add(
                isAvailable ? "btn-discount-action-deActive" : "btn-product-available-orange"
        );
        btnToggleAvailability.setMaxWidth(Double.MAX_VALUE);
        btnToggleAvailability.setOnAction(event -> {
            event.consume();
            handleChangeProductAvailability(category, product);
        });

        Button btnUpdate = new Button("✏  Actualizar");
        btnUpdate.getStyleClass().add("btn-discount-action-deActive");
        btnUpdate.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnUpdate, Priority.ALWAYS);
        btnUpdate.setOnAction(event -> {
            event.consume();
            handleOpenEditProductModal(category.getCategoryName(), product);
        });

        Button btnDelete = new Button("🗑  Eliminar");
        btnDelete.getStyleClass().add("btn-action-delete");
        btnDelete.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnDelete, Priority.ALWAYS);
        btnDelete.setOnAction(event -> {
            event.consume();
            handleDeleteProduct(category.getCategoryName(), product);
        });

        HBox bottomRow = new HBox(10.0, btnUpdate, btnDelete);
        bottomRow.setAlignment(Pos.CENTER);

        actionsContainer.getChildren().addAll(btnToggleAvailability, bottomRow);
        return actionsContainer;
    }

    @FXML
    public void handleOrders() {
        showSection(viewOrders);
        renderOrders();
    }

    public void renderOrders() {
        ordersContainer.getChildren().clear();

        List<Order> orders = orderService.getOrders();

        for(Order order: orders) {
            try {
                VBox cardNode = ReusableCards.createAdminOrderCardNode(order, userService.getUserByIdOrder(order.getOrderId()), orderService);
                ordersContainer.getChildren().add(cardNode);
            } catch (UserNotFoundException e) {
                RestaurantAlert.showError(lblProductModalTitle.getScene().getWindow(), "Error al renderizar orden", e.getMessage(), "Aceptar");
            }
        }
    }


}
