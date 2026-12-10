package com.devtalles.proyecto.controller;

import com.devtalles.proyecto.exceptions.*;
import com.devtalles.proyecto.model.*;
import com.devtalles.proyecto.service.*;
import com.devtalles.proyecto.utils.PdfGenerator;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class WaiterController {
    @Setter private UserService userService;
    @Setter private CategoryService categoryService;
    @Setter private ProductService productService;
    @Setter private TableService tableService;
    @Setter private DiscountService discountService;
    @Setter private CustomerService customerService;
    @Setter private OrderDetailService orderDetailService;
    private OrderService orderService;

    public void setOrderService(OrderService orderService) {
        this.orderService = orderService;
        List<Order> orders = orderService.getOrders();

        this.defaultOrderId = (orders == null ? 0 : orders.stream()
                .mapToInt(Order::getOrderId)
                .max()
                .orElse(0)) + 1;
    }

    @Setter InvoiceService invoiceService;

    @FXML private Label lblUserInitial;
    @FXML private Label lblUserName;
    @FXML private Label lblUserStatus;
    @FXML private Label lblOrderModalTitle;
    @FXML private Label lblPhoneFeedback;
    @FXML private Label lblCustomerName;
    @FXML private Label lblCustomerAddress;
    @FXML private Label lblOrderId;
    @FXML private Label lblOrderDynamicId;
    @FXML private Label quantityProducts;
    @FXML private Label lblUpdateOrderQty;
    @FXML private Label lblIdOrderInvoice;
    @FXML private Label lblOrderInvoiceDescription;
    @FXML private Label lblSubtotalInvoice;
    @FXML private Label lblDiscountInvoice;
    @FXML private Label lblTaxInvoice;
    @FXML private Label lblAdittionalDeliveryInvoice;
    @FXML private Label valueTipSuggested;
    @FXML private Label lblTotalInvoice;

    @FXML private ComboBox<Integer> cmbDeliveryZone;
    @FXML private ComboBox<Category> cmbUpdateOrderCategory;
    @FXML private ComboBox<Product> cmbUpdateOrderProduct;

    @FXML private TextField txtCustomerPhone;
    @FXML private TextField txtCustomerName;
    @FXML private TextField txtCustomerAddress;
    @FXML private TextField txtDeliveryAddress;
    @FXML private TextField txtPersonalizedTip;

    @FXML private Button btnLogout;
    @FXML private Button btnTable;
    @FXML private Button btnDelivery;
    @FXML private Button btnSaveOrder;
    @FXML private Button btnSaveUpdateOrder;
    @FXML private Button btnCancelInvoice;
    @FXML private Button btnGeneratePdfInvoice;
    @FXML private Button btnConfirmInvoice;

    @FXML private ToggleButton tbSuggested;
    @FXML private ToggleButton tbPersonalized;
    @FXML private ToggleButton tbNothing;

    @FXML private FlowPane availableTablesContainer;
    @FXML private FlowPane availableProductsInCategory;
    @FXML private FlowPane ordersContainer;

    @FXML private VBox orderCategoriesContainer;
    @FXML private VBox emptyOrderStateBox;
    @FXML private VBox containerForAddedProducts;
    @FXML private VBox containerTipsInvoices;
    @FXML private HBox containerAdditionalValuesInvoice;

    @FXML private StackPane modalTypeOrderOverlay;
    @FXML private StackPane viewTableForm;
    @FXML private StackPane viewDeliveryForm;
    @FXML private StackPane viewSectionAvailableProducts;
    @FXML private StackPane viewSectionOrders;
    @FXML private StackPane modalInvoiceOrder;

    @FXML private ScrollPane spaceForAddedProducts;

    // viewUpdateOrder
    @FXML private StackPane modalUpdateOrder;
    @FXML private Label lblIdOrderUpdate;
    @FXML private Label lblOrderUpdateDescription;
    @FXML private Label lblUpdateOrderSubtotal;
    @FXML private VBox containerForProductsInOrder;

    // Copia de trabajo de los detalles del pedido en edición (no toca el pedido real hasta guardar).
    private final List<OrderDetail> updateOrderDetails = new ArrayList<>();

    private Order editingOrder = null;
    private Order billingOrder = null;
    private Invoice confirmedInvoice = null;

    private Table selectedTable = null;
    private Customer selectedCustomer = null;
    private String deliveryAddress = null;
    private int selectedZone = 1;
    int defaultOrderId = 1;
    int idUserLogged = 0;

    private final ToggleGroup tableSelectionGroup = new ToggleGroup();
    private final ToggleGroup categoryFilterGroup = new ToggleGroup();
    @FXML private ToggleGroup tipTypeGroup;
    private Category selectedFilterCategory = null;
    private final List<OrderDetail> selectedOrderDetails = new ArrayList<>();

    public void setLoggedUser(User user) {
        if(user != null && user.getUserName() != null) {
            lblUserName.setText(user.getUserName());
            idUserLogged = user.getId();
            String initial = user.getUserName().substring(0,1).toUpperCase();
            lblUserInitial.setText(initial);
            String status = user.getRoleUser().name();
            lblUserStatus.setText(status);
        }
        setupPhoneRealtimeSearch();
        setupDeliveryZoneComboBox();
        renderWaiterOrders();
        setupCategoryComboBox();
        if (btnSaveUpdateOrder != null) {
            btnSaveUpdateOrder.setOnAction(e -> handleSaveOrUpdateOrder());
        }
        updatePersonalizedTipVisibility();
        setupInvoiceTipControls();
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
            RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Error", "No se pudo volver a la pantalla de inicio de sesión.", "Aceptar");
        }
    }

    @FXML
    public void handleOpenNewOrderModal() {
        this.editingOrder = null;
        if(lblOrderModalTitle != null) lblOrderModalTitle.setText("Nuevo pedido");
        txtCustomerPhone.clear();
        txtCustomerName.clear();
        txtCustomerAddress.clear();
        txtDeliveryAddress.clear();
        modalTypeOrderOverlay.setManaged(true);
        modalTypeOrderOverlay.setVisible(true);
        showOrderTableForm();
        renderAvailableTables();
    }

    private void handleUpdateOrder(Order order) {
        if (order == null) return;
        this.editingOrder = order;
        loadOrderForUpdate(order);
        modalUpdateOrder.setManaged(true);
        modalUpdateOrder.setVisible(true);
    }

    private void handleBillOrder(Order order) {
        if (order == null) return;

        if (order.getOrderStatus() != OrderStatus.ABIERTO) {
            RestaurantAlert.showError(
                    lblUserName.getScene().getWindow(),
                    "Pedido no facturable",
                    "Solo se pueden facturar pedidos en estado ABIERTO.",
                    "Aceptar"
            );
            return;
        }

        if (invoiceService.hasInvoice(order.getOrderId())) {
            RestaurantAlert.showError(
                    lblUserName.getScene().getWindow(),
                    "Pedido ya facturado",
                    "El pedido #" + order.getOrderId() + " ya tiene una factura registrada.",
                    "Aceptar"
            );
            return;
        }

        this.billingOrder = order;
        this.confirmedInvoice = null;

        setTipControlsDisabled(false);
        txtPersonalizedTip.clear();
        tbSuggested.setSelected(true);
        updatePersonalizedTipVisibility();

        if (btnConfirmInvoice != null) {
            btnConfirmInvoice.setDisable(false);
        }
        if (btnGeneratePdfInvoice != null) {
            btnGeneratePdfInvoice.setDisable(true);
        }

        lblIdOrderInvoice.setText("Pedido #" + order.getOrderId());

        if (order instanceof TableOrder tableOrder) {
            lblOrderInvoiceDescription.setText("Mesa " + tableOrder.getTable().getNumberTable());
            containerAdditionalValuesInvoice.setManaged(false);
            containerAdditionalValuesInvoice.setVisible(false);
            containerTipsInvoices.setManaged(true);
            containerTipsInvoices.setVisible(true);
        } else if (order instanceof DeliveryOrder deliveryOrder) {
            lblOrderInvoiceDescription.setText("Cliente " + deliveryOrder.getCustomer().getCustomerName());
            containerTipsInvoices.setManaged(false);
            containerTipsInvoices.setVisible(false);
            containerAdditionalValuesInvoice.setManaged(true);
            containerAdditionalValuesInvoice.setVisible(true);
        }

        if (!refreshInvoicePreview()) {
            this.billingOrder = null;
            return;
        }

        modalInvoiceOrder.setManaged(true);
        modalInvoiceOrder.setVisible(true);
    }

    private void setupInvoiceTipControls() {
        tipTypeGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null && oldToggle != null) {
                tipTypeGroup.selectToggle(oldToggle);
                return;
            }
            updatePersonalizedTipVisibility();
            if (billingOrder != null && confirmedInvoice == null) {
                refreshInvoicePreview();
            }
        });

        if (txtPersonalizedTip != null) {
            txtPersonalizedTip.setTextFormatter(new TextFormatter<>(change -> {
                String newText = change.getControlNewText().trim();
                if (newText.isEmpty()) {
                    return change;
                }
                if (!newText.matches("\\d{0,3}([.,]\\d{0,2})?")) {
                    return null;
                }
                try {
                    double value = Double.parseDouble(newText.replace(',', '.'));
                    return (value >= 0.0 && value <= 100.0) ? change : null;
                } catch (NumberFormatException e) {
                    return null;
                }
            }));

            txtPersonalizedTip.textProperty().addListener((obs, oldVal, newVal) -> {
                if (billingOrder != null && confirmedInvoice == null && tbPersonalized.isSelected()) {
                    refreshInvoicePreview();
                }
            });
        }
    }

    private void setTipControlsDisabled(boolean disabled) {
        if (tbSuggested != null) tbSuggested.setDisable(disabled);
        if (tbPersonalized != null) tbPersonalized.setDisable(disabled);
        if (tbNothing != null) tbNothing.setDisable(disabled);
        if (txtPersonalizedTip != null) txtPersonalizedTip.setDisable(disabled);
    }

    private TipType getSelectedTipType() {
        if (tbPersonalized != null && tbPersonalized.isSelected()) {
            return TipType.PERSONALIZADA;
        }
        if (tbNothing != null && tbNothing.isSelected()) {
            return TipType.SIN_PROPINA;
        }
        return TipType.SUGERIDA;
    }

    private double parseCustomTipPercentage() throws InvalidInvoiceException {
        if (txtPersonalizedTip == null) {
            return 0.0;
        }
        String raw = txtPersonalizedTip.getText();
        if (raw == null || raw.trim().isEmpty()) {
            return 0.0;
        }
        try {
            double pct = Double.parseDouble(raw.trim().replace(',', '.'));
            InvoiceValidator.validateTipPercentage(pct);
            return pct;
        } catch (NumberFormatException e) {
            throw new InvalidInvoiceException("El porcentaje de propina debe ser un número válido entre 0 y 100.");
        }
    }

    private boolean refreshInvoicePreview() {
        if (billingOrder == null) {
            return false;
        }
        try {
            TipType tipType = getSelectedTipType();
            double customTipPct = (tipType == TipType.PERSONALIZADA) ? parseCustomTipPercentage() : 0.0;

            InvoiceSummary summary = invoiceService.preview(billingOrder, tipType, customTipPct);

            lblSubtotalInvoice.setText(formatMoney(summary.subtotal()));
            lblDiscountInvoice.setText("-" + formatMoney(summary.discountTotal()));
            lblTaxInvoice.setText(formatMoney(summary.tax()));
            valueTipSuggested.setText(formatMoney(summary.suggestedTipAmount()));
            if (!summary.isTableOrder()) {
                lblAdittionalDeliveryInvoice.setText("+" + formatMoney(summary.deliveryFee()));
            }
            if (lblTotalInvoice != null) {
                lblTotalInvoice.setText(formatMoney(summary.total()));
            }
            return true;
        } catch (InvalidInvoiceException e) {
            RestaurantAlert.showError(
                    lblUserName.getScene().getWindow(),
                    "Error al calcular la factura",
                    e.getMessage(),
                    "Aceptar"
            );
            return false;
        }
    }

    @FXML
    public void handleConfirmInvoice() {
        if (billingOrder == null || confirmedInvoice != null) {
            return;
        }

        try {
            TipType tipType = getSelectedTipType();
            double customTipPct = (tipType == TipType.PERSONALIZADA) ? parseCustomTipPercentage() : 0.0;

            this.confirmedInvoice = invoiceService.confirm(billingOrder, tipType, customTipPct);

            lblSubtotalInvoice.setText(formatMoney(confirmedInvoice.getSubtotal()));
            lblDiscountInvoice.setText("-" + formatMoney(confirmedInvoice.getDiscountTotal()));
            lblTaxInvoice.setText(formatMoney(confirmedInvoice.getTax()));
            if (confirmedInvoice instanceof InvoiceDelivery invoiceDelivery) {
                lblAdittionalDeliveryInvoice.setText("+" + formatMoney(invoiceDelivery.getDeliveryFee()));
            }
            if (lblTotalInvoice != null) {
                lblTotalInvoice.setText(formatMoney(confirmedInvoice.getTotal()));
            }

            setTipControlsDisabled(true);
            if (btnConfirmInvoice != null) {
                btnConfirmInvoice.setDisable(true);
            }
            if (btnGeneratePdfInvoice != null) {
                btnGeneratePdfInvoice.setDisable(false);
            }

            renderWaiterOrders();
            renderAvailableTables();

            RestaurantAlert.showSuccess(
                    lblUserName.getScene().getWindow(),
                    "Factura confirmada",
                    "La factura del pedido #" + billingOrder.getOrderId() + " fue registrada correctamente. Ya puedes generar el PDF.",
                    "Aceptar"
            );
        } catch (InvalidInvoiceException e) {
            RestaurantAlert.showError(
                    lblUserName.getScene().getWindow(),
                    "No se pudo confirmar la factura",
                    e.getMessage(),
                    "Aceptar"
            );
        }
    }

    @FXML
    public void handleGenerateInvoicePdf() {
        if (confirmedInvoice == null) {
            RestaurantAlert.showError(
                    lblUserName.getScene().getWindow(),
                    "Factura no confirmada",
                    "Primero debes confirmar la factura antes de generar el PDF.",
                    "Aceptar"
            );
            return;
        }

        try {
            PdfGenerator pdfGenerator = new PdfGenerator();
            String pdfPath = pdfGenerator.generate(confirmedInvoice);
            RestaurantAlert.showSuccess(
                    lblUserName.getScene().getWindow(),
                    "Factura PDF generada",
                    "El archivo PDF se guardó en:\n" + pdfPath,
                    "Aceptar"
            );
        } catch (IOException | IllegalArgumentException e) {
            RestaurantAlert.showError(
                    lblUserName.getScene().getWindow(),
                    "Error al generar el PDF",
                    "La factura ya quedó registrada, pero ocurrió un error al generar el PDF: " + e.getMessage(),
                    "Aceptar"
            );
        }
    }

    @FXML
    public void handleCloseInvoiceModal() {
        modalInvoiceOrder.setVisible(false);
        modalInvoiceOrder.setManaged(false);
        this.billingOrder = null;
        this.confirmedInvoice = null;
    }

    private void updatePersonalizedTipVisibility() {
        boolean isPersonalized = tbPersonalized.isSelected();
        txtPersonalizedTip.setManaged(isPersonalized);
        txtPersonalizedTip.setVisible(isPersonalized);
        if (!isPersonalized) {
            txtPersonalizedTip.clear();
        }
    }

    @FXML
    public void handleCloseUpdateOrderModal() {
        modalUpdateOrder.setVisible(false);
        modalUpdateOrder.setManaged(false);
        updateOrderDetails.clear();
        this.editingOrder = null;
    }

    @FXML
    public void handleCloseOrderModal() {
        modalTypeOrderOverlay.setVisible(false);
        modalTypeOrderOverlay.setManaged(false);
    }

    @FXML
    public void showOrderTableForm() {
        viewDeliveryForm.setVisible(false);
        viewDeliveryForm.setManaged(false);

        viewTableForm.setManaged(true);
        viewTableForm.setVisible(true);

        btnTable.getStyleClass().removeAll("tab-button-inactive");
        btnTable.getStyleClass().add("tab-button-active");

        btnDelivery.getStyleClass().removeAll("tab-button-active");
        btnDelivery.getStyleClass().add("tab-button-inactive");
    }

    public void renderAvailableTables() {
        availableTablesContainer.getChildren().clear();
        tableSelectionGroup.getToggles().clear();
        selectedTable = null;

        List<Table> allTables = tableService.getTables();

        for (Table table : allTables) {
            if (table.getTableStatus() == TableStatus.LIBRE) {
                ToggleButton btnTable = createTableSelectButton(table);
                availableTablesContainer.getChildren().add(btnTable);
            }
        }
    }

    @FXML
    public void showOrderDeliveryForm() {
        viewTableForm.setManaged(false);
        viewTableForm.setVisible(false);

        viewDeliveryForm.setManaged(true);
        viewDeliveryForm.setVisible(true);

        btnDelivery.getStyleClass().removeAll("tab-button-inactive");
        btnDelivery.getStyleClass().add("tab-button-active");

        btnTable.getStyleClass().removeAll("tab-button-active");
        btnTable.getStyleClass().add("tab-button-inactive");
    }

    private void setupPhoneRealtimeSearch() {
        txtCustomerPhone.textProperty().addListener((observable, oldValue, newValue) -> {

            if (!newValue.matches("\\d*")) {
                txtCustomerPhone.setText(newValue.replaceAll("\\D", ""));
                return;
            }

            String phone = newValue.trim();

            if (phone.length()<10) {
                resetCustomerState();
                return;
            }

            verifyCustomerByPhone(phone);
        });
    }

    private void verifyCustomerByPhone(String phone) {
        Optional<Customer> customerOpt = customerService.findByPhone(phone);

        lblPhoneFeedback.setManaged(true);
        lblPhoneFeedback.setVisible(true);

        if (customerOpt.isPresent()) {
            this.selectedCustomer = customerOpt.get();

            setNewCustomerFieldsVisible(false);

            lblPhoneFeedback.setText("✓ Cliente encontrado: " + selectedCustomer.getCustomerName());
            lblPhoneFeedback.setStyle("-fx-background-color:#112a1d; -fx-text-fill: #6ee798; " +
                    "-fx-font-size: 12px; -fx-background-radius: 12px; -fx-padding: 10px; -fx-font-weight: bold;");
        } else {
            this.selectedCustomer = null;

            setNewCustomerFieldsVisible(true);

            lblPhoneFeedback.setText("✕ Cliente no registrado: Llenar la información");
            lblPhoneFeedback.setStyle("-fx-background-color:#2a1215; -fx-text-fill: #f87171; -fx-font-size: 12px; " +
                    "-fx-background-radius: 12px; -fx-padding: 10px; -fx-font-weight: bold;");
        }
    }

    private ToggleButton createTableSelectButton(Table table) {
        ToggleButton btn = new ToggleButton("Mesa " + table.getNumberTable());
        btn.getStyleClass().add("table-select-card");
        btn.setPrefWidth(100.0);
        btn.minWidth(100.0);
        btn.maxWidth(100.0);

        btn.setToggleGroup(tableSelectionGroup);

        btn.setOnAction(event -> {
            if (btn.isSelected()) {
                this.selectedTable = table;
            } else {
                this.selectedTable = null;
            }
        });

        return btn;
    }

    private void resetCustomerState() {
        this.selectedCustomer = null;
        lblPhoneFeedback.setText("");
        lblPhoneFeedback.setManaged(false);
        lblPhoneFeedback.setVisible(false);
        setNewCustomerFieldsVisible(false);
    }

    private void setNewCustomerFieldsVisible(boolean visible) {
        lblCustomerName.setManaged(visible);
        lblCustomerName.setVisible(visible);
        txtCustomerName.setManaged(visible);
        txtCustomerName.setVisible(visible);
        lblCustomerAddress.setManaged(visible);
        lblCustomerAddress.setVisible(visible);
        txtCustomerAddress.setManaged(visible);
        txtCustomerAddress.setVisible(visible);
    }

    private void setupDeliveryZoneComboBox() {
        // 1 = Norte, 2 = Sur, 3 = Este, 4 = Oeste
        cmbDeliveryZone.getItems().setAll(1, 2, 3, 4);

        cmbDeliveryZone.setConverter(new javafx.util.StringConverter<Integer>() {
            @Override
            public String toString(Integer zoneNumber) {
                if (zoneNumber == null) return "";

                String zoneName = switch (zoneNumber) {
                    case 1 -> "Norte";
                    case 2 -> "Sur";
                    case 3 -> "Este";
                    case 4 -> "Oeste";
                    default -> "Zona " + zoneNumber;
                };

                double additionalCost = zoneName.equalsIgnoreCase("Norte") ? 4000
                        : zoneName.equalsIgnoreCase("Sur") ? 6000
                        : zoneName.equalsIgnoreCase("Este") ? 8000
                        : 10000;
                String formattedCost = String.format("$%,.0f", additionalCost).replace(",", ".");

                return zoneName + " · " + formattedCost;
            }

            @Override
            public Integer fromString(String string) {
                return null;
            }
        });

        cmbDeliveryZone.getSelectionModel().selectFirst();
    }

    private boolean validateDeliveryForm() {
        clearDeliveryValidationStyles();

        String phone = txtCustomerPhone.getText() != null ? txtCustomerPhone.getText().trim() : "";
        String customerName = txtCustomerName.getText() != null ? txtCustomerName.getText().trim() : "";
        String customerAddress = txtCustomerAddress.getText() != null ? txtCustomerAddress.getText().trim() : "";
        String deliveryAddress = txtDeliveryAddress.getText() != null ? txtDeliveryAddress.getText().trim() : "";
        Integer selectedZone = cmbDeliveryZone.getValue();

        if (phone.length() < 10) {
            markFieldAsError(txtCustomerPhone, "Ingresa un número de teléfono válido de 10 dígitos.");
            return false;
        }

        if (this.selectedCustomer == null) {
            if (customerName.isEmpty()) {
                markFieldAsError(txtCustomerName, "El nombre del cliente es obligatorio para registrarlo.");
                return false;
            }
            if (customerAddress.isEmpty()) {
                markFieldAsError(txtCustomerAddress, "La dirección del cliente es obligatoria para registrarlo.");
                return false;
            }
        }

        if (deliveryAddress.isEmpty()) {
            markFieldAsError(txtDeliveryAddress, "La dirección de la entrega no puede estar vacía.");
            return false;
        }

        if (selectedZone == null) {
            cmbDeliveryZone.getStyleClass().add("input-error");
            RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Campo obligatorio", "Selecciona una zona de entrega.", "Aceptar");
            return false;
        }

        return true;
    }

    private void markFieldAsError(TextField field, String message) {
        if (!field.getStyleClass().contains("input-error")) {
            field.getStyleClass().add("input-error");
        }
        field.requestFocus();
        RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Campos incompletos", message, "Aceptar");
    }

    private void clearDeliveryValidationStyles() {
        txtCustomerPhone.getStyleClass().remove("input-error");
        txtCustomerName.getStyleClass().remove("input-error");
        txtCustomerAddress.getStyleClass().remove("input-error");
        txtDeliveryAddress.getStyleClass().remove("input-error");
        cmbDeliveryZone.getStyleClass().remove("input-error");
    }

    @FXML
    public void handleCreateAndAddProducts() {
        if (viewTableForm.isVisible()) {
            if (this.selectedTable == null) {
                RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Mesa requerida", "Por favor selecciona una mesa disponible antes de continuar.", "Aceptar");
                return;
            }
            lblOrderId.setText("Pedido #" + defaultOrderId + " · " + "Mesa " + selectedTable.getNumberTable());
        }
        else if (viewDeliveryForm.isVisible()) {
            try {
                if(orderService.customerHasOpenOrder(txtCustomerPhone.getText().trim())) {
                    RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Pedido existente", "El cliente con teléfono '" + txtCustomerPhone.getText().trim() + "' ya tiene un pedido abierto." +
                            " Si desea modificarlo, dirijase a la seccion de pedidos abiertos.", "Aceptar");

                    txtCustomerPhone.clear();
                    txtDeliveryAddress.clear();

                    return;
                }
            } catch (InvalidTextException e) {
                RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Entrada inválida", e.getMessage(), "Aceptar");
                return;
            }

            if (!validateDeliveryForm()) {
                return;
            }

            if (this.selectedCustomer == null) {
                try {
                    this.selectedCustomer = customerService.addCustomer(
                            txtCustomerName.getText().trim(),
                            txtCustomerAddress.getText().trim(),
                            txtCustomerPhone.getText().trim()
                    );
                } catch (InvalidTextException | InvalidCustomerException e) {
                    RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Cliente no válido", e.getMessage(), "Aceptar");
                    return;
                }
            }

            this.deliveryAddress = txtDeliveryAddress.getText().trim();
            this.selectedZone = cmbDeliveryZone.getValue();
            lblOrderId.setText("Pedido #" + defaultOrderId + " · " + "Cliente: " + selectedCustomer.getCustomerName());
        }
        modalTypeOrderOverlay.setVisible(false);
        modalTypeOrderOverlay.setManaged(false);

        viewSectionOrders.setManaged(false);
        viewSectionOrders.setVisible(false);

        viewSectionAvailableProducts.setVisible(true);
        viewSectionAvailableProducts.setManaged(true);

        lblOrderDynamicId.setText("Pedido #" + defaultOrderId);
        renderOrderCategories();
    }

    @FXML
    public void handleCloseAvailableProducts() {
        viewSectionAvailableProducts.setManaged(false);
        viewSectionAvailableProducts.setVisible(false);

        viewSectionOrders.setVisible(true);
        viewSectionOrders.setManaged(true);

        selectedOrderDetails.clear();
        this.selectedFilterCategory = null;
        renderOrderSummarySection();
    }

    public void renderOrderCategories() {
        orderCategoriesContainer.getChildren().clear();
        categoryFilterGroup.getToggles().clear();

        List<Category> categories = categoryService.getCategories();

        int totalProducts = categories.stream()
                .mapToInt(c -> Math.toIntExact(c.getProducts() != null && !c.getProducts().isEmpty()
                        ? c.getProducts().stream().filter(Product::isAvailabilityProduct).count() : 0))
                .sum();

        ToggleButton btnAll = createCategoryFilterCard("Todos", totalProducts, null);
        btnAll.setSelected(true);
        handleCategoryProducts(null);
        orderCategoriesContainer.getChildren().add(btnAll);

        for(Category category: categories) {
            if (category.getProducts() != null) {
                int count = Math.toIntExact(category.getProducts()
                        .stream()
                        .filter(Product::isAvailabilityProduct)
                        .count());
                ToggleButton btnCategory = createCategoryFilterCard(category.getCategoryName(), count, category);
                orderCategoriesContainer.getChildren().add(btnCategory);
            }
        }
    }

    private ToggleButton createCategoryFilterCard(String name, int count, Category category) {
        Label lblName = new Label(name);
        lblName.getStyleClass().add("cat-filter-name");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblCount = new Label(String.valueOf(count));
        lblCount.getStyleClass().add("cat-filter-count");

        HBox content = new HBox(10.0, lblName, spacer, lblCount);
        content.setAlignment(Pos.CENTER_LEFT);

        ToggleButton cardBtn = new ToggleButton();
        cardBtn.setGraphic(content);
        cardBtn.setMaxWidth(Double.MAX_VALUE);
        cardBtn.getStyleClass().add("cat-filter-card");
        cardBtn.setToggleGroup(categoryFilterGroup);

        cardBtn.setOnAction(event -> {
            if (!cardBtn.isSelected()) {
                cardBtn.setSelected(true);
                return;
            }
            this.selectedFilterCategory = category;
            handleCategoryProducts(category);
        });

        return cardBtn;
    }

    public void handleCategoryProducts(Category category) {
        availableProductsInCategory.getChildren().clear();

        List<Product> productsToShow = new ArrayList<>();

        if(category == null) {
            for (Category category1: categoryService.getCategories()) {
                if(!category1.getProducts().isEmpty()) {
                    productsToShow.addAll(category1.getProducts());
                }
            }

        }
        else {
            productsToShow.addAll(category.getProducts());
        }

        for (Product product: productsToShow) {
            if(product.isAvailabilityProduct()) {
                VBox productCard = createOrderProductCardNode(product);
                availableProductsInCategory.getChildren().add(productCard);
            }
        }
    }

    private VBox createOrderProductCardNode(Product product) {
        VBox card = new VBox(6.0);
        card.getStyleClass().add("order-product-card");
        card.setPrefWidth(210.0);
        card.setMinWidth(210.0);
        card.setMaxWidth(210.0);
        card.setMinHeight(150.0);

        Label lblBadge = new Label("✓  En el pedido");
        lblBadge.getStyleClass().add("in-order-badge");
        lblBadge.setVisible(false);

        Label lblName = new Label(product.getNameProduct());
        lblName.getStyleClass().add("order-product-title");
        lblName.setWrapText(true);

        Label lblDesc = new Label(product.getDescriptionProduct());
        lblDesc.getStyleClass().add("order-product-desc");
        lblDesc.setWrapText(true);

        Region vSpacer = new Region();
        VBox.setVgrow(vSpacer, Priority.ALWAYS);

        String formattedPrice = String.format("$%,.0f", product.getPriceProduct()).replace(",", ".");
        Label lblPrice = new Label(formattedPrice);
        lblPrice.getStyleClass().add("order-product-price");
        lblPrice.setMinWidth(Region.USE_PREF_SIZE);

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);

        Button btnAdd = new Button("+  Agregar");
        btnAdd.getStyleClass().add("btn-add-product");
        btnAdd.setMinWidth(Region.USE_PREF_SIZE);

        HBox bottomRow = new HBox(10.0, lblPrice, hSpacer, btnAdd);
        bottomRow.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(lblBadge, lblName, lblDesc, vSpacer, bottomRow);

        boolean alreadyInOrder = selectedOrderDetails.stream()
                        .anyMatch(d -> d.getProduct().equals(product));
        updateCardVisualState(card, lblBadge, btnAdd, alreadyInOrder);

        btnAdd.setOnAction(e -> {
            OrderDetail orderDetail = new OrderDetail(product, 1);
            selectedOrderDetails.add(orderDetail);
            updateCardVisualState(card, lblBadge, btnAdd, true);

            renderOrderSummarySection();
        });

        return card;
    }

    private void updateCardVisualState(VBox card, Label lblBadge, Button btnAdd, boolean inOrder) {
        lblBadge.setVisible(inOrder);
        btnAdd.setDisable(inOrder);

        if (inOrder) {
            if (!card.getStyleClass().contains("order-product-card-selected")) {
                card.getStyleClass().add("order-product-card-selected");
            }
        } else {
            card.getStyleClass().remove("order-product-card-selected");
        }
    }

    public void renderOrderSummarySection() {
        if(selectedOrderDetails.isEmpty()) {
            spaceForAddedProducts.setManaged(false);
            spaceForAddedProducts.setVisible(false);
            emptyOrderStateBox.setManaged(true);
            emptyOrderStateBox.setVisible(true);
            btnSaveOrder.setDisable(true);
            quantityProducts.setText("Sin productos");
        }
        else {
            emptyOrderStateBox.setManaged(false);
            emptyOrderStateBox.setVisible(false);
            spaceForAddedProducts.setManaged(true);
            spaceForAddedProducts.setVisible(true);
            btnSaveOrder.setDisable(false);
            quantityProducts.setText(selectedOrderDetails.size() + " productos");
        }

        containerForAddedProducts.getChildren().clear();
        containerForAddedProducts.setFillWidth(true);

        for (OrderDetail orderDetail: selectedOrderDetails) {
            containerForAddedProducts.getChildren().add(createOrderSummaryCardNode(orderDetail));
        }
    }

    private HBox createOrderSummaryCardNode(OrderDetail detail) {
        Product product = detail.getProduct();

        HBox card = new HBox(10.0);
        card.getStyleClass().add("order-summary-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(Region.USE_PREF_SIZE);

        Label lblName = new Label(product.getNameProduct());
        lblName.getStyleClass().add("order-summary-title");
        lblName.setWrapText(true);
        lblName.setMaxWidth(Double.MAX_VALUE);
        lblName.setMinHeight(Region.USE_PREF_SIZE);

        Label lblUnitPrice = new Label( String.format("$%,.0f", product.getPriceProduct()).replace(",", ".") + " c/u");
        lblUnitPrice.getStyleClass().add("order-summary-unit-price");

        VBox infoBox = new VBox(2.0, lblName, lblUnitPrice);
        infoBox.setAlignment(Pos.CENTER_LEFT);
        infoBox.setMinWidth(100.0);
        HBox.setHgrow(infoBox, Priority.ALWAYS);

        Button btnMinus = new Button("−");
        btnMinus.getStyleClass().add("btn-qty");

        Label lblQty = new Label(String.valueOf(detail.getAmount()));
        lblQty.getStyleClass().add("order-summary-qty");
        lblQty.setMinWidth(24.0);
        lblQty.setAlignment(Pos.CENTER);

        Button btnPlus = new Button("+");
        btnPlus.getStyleClass().add("btn-qty");

        HBox qtyBox = new HBox(8.0, btnMinus, lblQty, btnPlus);
        qtyBox.getStyleClass().add("qty-box");
        qtyBox.setAlignment(Pos.CENTER);
        qtyBox.setMinWidth(Region.USE_PREF_SIZE);

        Label lblSubtotal = new Label(String.format("$%,.0f", product.getPriceProduct() * detail.getAmount()).replace(",", "."));
        lblSubtotal.getStyleClass().add("order-summary-subtotal");
        lblSubtotal.setMinWidth(Region.USE_PREF_SIZE);

        Button btnDelete = new Button("🗑");
        btnDelete.getStyleClass().add("btn-delete-item");

        card.getChildren().addAll(infoBox, qtyBox, lblSubtotal, btnDelete);

        btnPlus.setOnAction(e -> {
            int availableStock = product.getStockProduct();
            try {
                availableStock = productService.getProductById(product.getIdProduct()).getStockProduct();
            } catch (ProductNotFoundException ignored) {
            }
            if (detail.getAmount() >= availableStock) {
                RestaurantAlert.showError(
                        lblUserName.getScene().getWindow(),
                        "Stock insuficiente",
                        "Solo hay " + availableStock + " unidad(es) disponible(s) de '" + product.getNameProduct() + "'.",
                        "Aceptar"
                );
                return;
            }
            detail.setAmount(detail.getAmount() + 1);
            refreshSummaryCard(detail, lblQty, lblSubtotal);
        });

        btnMinus.setOnAction(e -> {
            if (detail.getAmount() > 1) {
                detail.setAmount(detail.getAmount() - 1);
                refreshSummaryCard(detail, lblQty, lblSubtotal);
            }
        });

        btnDelete.setOnAction(e -> {
            selectedOrderDetails.remove(detail);
            renderOrderSummarySection();
            handleCategoryProducts(this.selectedFilterCategory);
        });

        return card;
    }

    private void refreshSummaryCard(OrderDetail detail, Label lblQty, Label lblSubtotal) {
        lblQty.setText(String.valueOf(detail.getAmount()));
        lblSubtotal.setText(String.format("$%,.0f", detail.getProduct().getPriceProduct() * detail.getAmount()).replace(",", "."));
    }

    @FXML
    public void handleSaveOrUpdateOrder() {
        if (editingOrder != null) {
            if (updateOrderDetails.isEmpty()) {
                RestaurantAlert.showError(lblUserName.getScene().getWindow(),
                        "Pedido vacío",
                        "No se puede actualizar un pedido sin productos.",
                        "Aceptar");
                return;
            }

            try {
                int updatedOrderId = editingOrder.getOrderId();
                orderService.updateOrder(updateOrderDetails, updatedOrderId);

                handleCloseUpdateOrderModal();
                setupProductComboBox(cmbUpdateOrderCategory.getValue());
                renderWaiterOrders();

                RestaurantAlert.showSuccess(lblUserName.getScene().getWindow(),
                        "Pedido actualizado",
                        "El pedido #" + updatedOrderId + " se ha actualizado correctamente.",
                        "Aceptar");
            } catch (InvalidOrderException | OrderNotFoundException
                    | InvalidOrderDetailException | ProductNotFoundException e) {
                RestaurantAlert.showError(lblUserName.getScene().getWindow(),
                        "Error al actualizar el pedido",
                        e.getMessage(),
                        "Aceptar");
            }
            return;
        }

        if(selectedOrderDetails.isEmpty()) {
            RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Pedido vacío", "No se puede guardar un pedido sin productos.", "Aceptar");
            return;
        }

        if (viewTableForm.isVisible()) {
            try {
                Map<Product, Integer> stockDeductions = validateAndConsolidateNewOrderDetails();
                TableOrder newTableOrder = new TableOrder(defaultOrderId, java.time.LocalDateTime.now(), OrderStatus.ABIERTO,
                        selectedTable);

                for (OrderDetail detail : selectedOrderDetails) {
                    orderDetailService.addOrderDetail(newTableOrder, detail.getProduct(), detail.getAmount());
                }

                orderService.addOrder(newTableOrder);
                orderService.addOrderToWaiter(newTableOrder, idUserLogged);

                for (Map.Entry<Product, Integer> entry : stockDeductions.entrySet()) {
                    Product catalogProduct = entry.getKey();
                    productService.updateProductStock(catalogProduct.getIdProduct(), catalogProduct.getStockProduct() - entry.getValue());
                }

                defaultOrderId++;

                RestaurantAlert.showSuccess(lblUserName.getScene().getWindow(), "Pedido guardado", "El pedido de la mesa " + selectedTable.getNumberTable() + " se ha guardado correctamente.", "Aceptar");
                tableService.updateTableStatus(selectedTable, TableStatus.OCUPADA);
                selectedTable = null;
                selectedOrderDetails.clear();
                this.selectedFilterCategory = null;
                handleCloseAvailableProducts();
            } catch (InvalidObjectException | InvalidOrderException | InvalidOrderDetailException
                    | InvalidProductException | InvalidTableException | TableNotFoundException
                    | ProductNotFoundException e) {
                RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Error al guardar el pedido", e.getMessage(), "Aceptar");
            }
        }
        else if(viewDeliveryForm.isVisible()) {
            try {
                Map<Product, Integer> stockDeductions = validateAndConsolidateNewOrderDetails();
                DeliveryOrder newDeliveryOrder = new DeliveryOrder(defaultOrderId, java.time.LocalDateTime.now(), OrderStatus.ABIERTO,
                        deliveryAddress, selectedCustomer, selectedZone);

                for (OrderDetail detail : selectedOrderDetails) {
                    orderDetailService.addOrderDetail(newDeliveryOrder, detail.getProduct(), detail.getAmount());
                }

                orderService.addOrder(newDeliveryOrder);
                orderService.addOrderToWaiter(newDeliveryOrder, idUserLogged);

                for (Map.Entry<Product, Integer> entry : stockDeductions.entrySet()) {
                    Product catalogProduct = entry.getKey();
                    productService.updateProductStock(catalogProduct.getIdProduct(), catalogProduct.getStockProduct() - entry.getValue());
                }

                defaultOrderId++;

                selectedCustomer = null;
                deliveryAddress = null;
                selectedZone = 1;
                selectedOrderDetails.clear();
                this.selectedFilterCategory = null;
                RestaurantAlert.showSuccess(lblUserName.getScene().getWindow(), "Pedido guardado", "El pedido de entrega se ha guardado correctamente.", "Aceptar");
                handleCloseAvailableProducts();
            } catch (InvalidObjectException | InvalidOrderException | InvalidOrderDetailException
                    | InvalidProductException | ProductNotFoundException | InvalidTextException e) {
                RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Error al guardar el pedido", e.getMessage(), "Aceptar");
            }
        }
        renderWaiterOrders();
    }

    private Map<Product, Integer> validateAndConsolidateNewOrderDetails()
            throws InvalidOrderDetailException, ProductNotFoundException {
        Map<Integer, Integer> requestedQuantities = new LinkedHashMap<>();
        for (OrderDetail detail : selectedOrderDetails) {
            if (detail == null || detail.getProduct() == null) {
                throw new InvalidOrderDetailException("Todos los detalles deben tener un producto válido.");
            }
            if (detail.getAmount() <= 0) {
                throw new InvalidOrderDetailException("La cantidad de '" + detail.getProduct().getNameProduct() + "' debe ser de al menos uno.");
            }
            requestedQuantities.merge(detail.getProduct().getIdProduct(), detail.getAmount(), Integer::sum);
        }

        Map<Product, Integer> validatedStockDeductions = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entry : requestedQuantities.entrySet()) {
            Product catalogProduct = productService.getProductById(entry.getKey());
            int totalRequested = entry.getValue();
            if (totalRequested > catalogProduct.getStockProduct()) {
                throw new InvalidOrderDetailException(
                        "Stock insuficiente para '" + catalogProduct.getNameProduct()
                        + "'. Disponible: " + catalogProduct.getStockProduct()
                        + ", solicitado: " + totalRequested + ".");
            }
            validatedStockDeductions.put(catalogProduct, totalRequested);
        }
        return validatedStockDeductions;
    }

    public void loadOrderForUpdate(Order order) {
        if (order == null) return;

        updateOrderDetails.clear();
        if (order.getDetails() != null) {
            for (OrderDetail d : order.getDetails()) {
                updateOrderDetails.add(new OrderDetail(d.getProduct(), d.getAmount()));
            }
        }

        lblIdOrderUpdate.setText("Actualizar pedido #" + order.getOrderId());

        String place = "";
        if (order instanceof TableOrder tableOrder && tableOrder.getTable() != null) {
            place = "Mesa " + tableOrder.getTable().getNumberTable();
        } else if (order instanceof DeliveryOrder) {
            place = "Domicilio";
        }
        lblOrderUpdateDescription.setText((place.isEmpty() ? "" : place + " · ")
                + "Cambia cantidades, quita productos o agrega nuevos.");

        if (lblUpdateOrderQty != null) {
            lblUpdateOrderQty.setText("1");
        }
        setupProductComboBox(cmbUpdateOrderCategory.getValue());

        renderUpdateOrderProducts();
    }

    public void renderUpdateOrderProducts() {
        containerForProductsInOrder.getChildren().clear();
        for (OrderDetail detail : updateOrderDetails) {
            containerForProductsInOrder.getChildren().add(createUpdateOrderRow(detail));
        }
        refreshUpdateOrderSubtotal();
    }

    private HBox createUpdateOrderRow(OrderDetail detail) {
        Product product = detail.getProduct();

        Label lblName = new Label(product.getNameProduct());
        lblName.getStyleClass().add("order-summary-title");
        lblName.setWrapText(true);

        Label lblUnitPrice = new Label(formatMoney(product.getPriceProduct()) + " c/u");
        lblUnitPrice.getStyleClass().add("order-summary-unit-price");

        StackPane trashIcon = new StackPane();
        trashIcon.getStyleClass().addAll("icon-svg", "icon-trash");
        Button btnRemove = new Button("Quitar", trashIcon);
        btnRemove.getStyleClass().add("btn-remove-item");

        VBox infoBox = new VBox(6.0, lblName, lblUnitPrice, btnRemove);
        infoBox.setAlignment(Pos.CENTER_LEFT);
        infoBox.setFillWidth(false);

        Button btnMinus = new Button("−");
        btnMinus.getStyleClass().add("btn-qty");
        Label lblQty = new Label(String.valueOf(detail.getAmount()));
        lblQty.getStyleClass().add("order-summary-qty");
        lblQty.setMinWidth(24.0);
        lblQty.setAlignment(Pos.CENTER);
        Button btnPlus = new Button("+");
        btnPlus.getStyleClass().add("btn-qty");

        HBox qtyBox = new HBox(8.0, btnMinus, lblQty, btnPlus);
        qtyBox.getStyleClass().add("qty-box");
        qtyBox.setAlignment(Pos.CENTER);
        qtyBox.setMinWidth(Region.USE_PREF_SIZE);
        qtyBox.setMaxHeight(Region.USE_PREF_SIZE);

        Label lblLineSubtotal = new Label(formatMoney(product.getPriceProduct() * detail.getAmount()));
        lblLineSubtotal.getStyleClass().add("update-order-line-subtotal");
        lblLineSubtotal.setMinWidth(70.0);
        lblLineSubtotal.setAlignment(Pos.CENTER_RIGHT);

        HBox rightBox = new HBox(14.0, qtyBox, lblLineSubtotal);
        rightBox.setAlignment(Pos.CENTER_RIGHT);
        rightBox.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(12.0, infoBox, spacer, rightBox);
        row.getStyleClass().add("order-summary-card");
        row.setAlignment(Pos.TOP_LEFT);
        row.setMinHeight(Region.USE_PREF_SIZE);
        row.setPadding(new javafx.geometry.Insets(12, 0, 12, 0));
        rightBox.setPadding(new javafx.geometry.Insets(2, 0, 0, 0));

        btnPlus.setOnAction(e -> {
            detail.setAmount(detail.getAmount() + 1);
            refreshUpdateOrderRow(detail, lblQty, lblLineSubtotal);
        });

        btnMinus.setOnAction(e -> {
            if (detail.getAmount() > 1) {
                detail.setAmount(detail.getAmount() - 1);
                refreshUpdateOrderRow(detail, lblQty, lblLineSubtotal);
            }
        });

        btnRemove.setOnAction(e -> {
            updateOrderDetails.remove(detail);
            renderUpdateOrderProducts();
        });

        return row;
    }

    private void refreshUpdateOrderRow(OrderDetail detail, Label lblQty, Label lblLineSubtotal) {
        lblQty.setText(String.valueOf(detail.getAmount()));
        lblLineSubtotal.setText(formatMoney(detail.getProduct().getPriceProduct() * detail.getAmount()));
        refreshUpdateOrderSubtotal();
    }

    private void refreshUpdateOrderSubtotal() {
        double total = updateOrderDetails.stream()
                .mapToDouble(d -> d.getProduct().getPriceProduct() * d.getAmount())
                .sum();
        lblUpdateOrderSubtotal.setText(formatMoney(total));
    }

    private String formatMoney(double value) {
        return String.format("$%,.0f", value).replace(",", ".");
    }

    public void renderWaiterOrders() {
        ordersContainer.getChildren().clear();

        try {
            List<Order> allOrders = userService.getOrdersByWaiterId(idUserLogged);

            for (Order order : allOrders) {
                VBox orderCard = ReusableCards.createWaiterCardNode(order, orderService, this::handleUpdateOrder, this::handleBillOrder);
                ordersContainer.getChildren().add(orderCard);
            }
        } catch (UserNotFoundException e) {
            RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Error", e.getMessage(), "Aceptar");
        }
    }

    private void setupCategoryComboBox() {
        List<Category> categories = categoryService.getCategories();
        cmbUpdateOrderCategory.getItems().setAll(categories);

        cmbUpdateOrderCategory.setConverter(new javafx.util.StringConverter<Category>() {
            @Override
            public String toString(Category category) {
                return category != null ? category.getCategoryName() : "";
            }

            @Override
            public Category fromString(String string) {
                return null;
            }
        });

        cmbUpdateOrderProduct.setConverter(new javafx.util.StringConverter<Product>() {
            @Override
            public String toString(Product product) {
                return product != null ? product.getNameProduct() : "";
            }

            @Override
            public Product fromString(String string) {
                return null;
            }
        });

        cmbUpdateOrderCategory.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            setupProductComboBox(newValue);
        });

        cmbUpdateOrderCategory.getSelectionModel().selectFirst();
    }

    private void setupProductComboBox(Category category) {
        if(category == null) {
            cmbUpdateOrderProduct.getItems().clear();
            return;
        }

        List<Product> products = new ArrayList<>();

        for(Product product : category.getProducts()) {
            if(product.isAvailabilityProduct())
                products.add(product);
        }

        if(products.isEmpty()) {
            cmbUpdateOrderProduct.getItems().clear();
            return;
        }

        cmbUpdateOrderProduct.getItems().setAll(products);
        cmbUpdateOrderProduct.getSelectionModel().selectFirst();
    }

    @FXML
    public void handleUpdateOrderQtyMinus() {
        int currentQty = Integer.parseInt(lblUpdateOrderQty.getText());
        if (currentQty > 1) {
            lblUpdateOrderQty.setText(String.valueOf(currentQty - 1));
        }
    }

    @FXML
    public void handleUpdateOrderQtyPlus() {
        int currentQty = Integer.parseInt(lblUpdateOrderQty.getText());
        lblUpdateOrderQty.setText(String.valueOf(currentQty + 1));
    }

    @FXML
    public void handleAddProductToUpdateOrder() {
        Product selectedProduct = cmbUpdateOrderProduct.getValue();
        if (selectedProduct == null) {
            RestaurantAlert.showError(lblUserName.getScene().getWindow(), "Producto no seleccionado", "Por favor selecciona un producto para agregar.", "Aceptar");
            return;
        }

        int quantityToAdd = Integer.parseInt(lblUpdateOrderQty.getText());
        Optional<OrderDetail> existingDetailOpt = updateOrderDetails.stream()
                .filter(d -> d.getProduct().getIdProduct() == selectedProduct.getIdProduct())
                .findFirst();

        if (existingDetailOpt.isPresent()) {
            OrderDetail existingDetail = existingDetailOpt.get();
            existingDetail.setAmount(existingDetail.getAmount() + quantityToAdd);
        } else {
            updateOrderDetails.add(new OrderDetail(selectedProduct, quantityToAdd));
        }

        lblUpdateOrderQty.setText("1");
        renderUpdateOrderProducts();
    }
}
