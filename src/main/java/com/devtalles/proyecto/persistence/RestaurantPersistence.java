package com.devtalles.proyecto.persistence;

import com.devtalles.proyecto.model.DeliveryOrder;
import com.devtalles.proyecto.model.Invoice;
import com.devtalles.proyecto.model.InvoiceDelivery;
import com.devtalles.proyecto.model.InvoiceTable;
import com.devtalles.proyecto.model.Order;
import com.devtalles.proyecto.model.Restaurant;
import com.devtalles.proyecto.model.TableOrder;
import com.google.gson.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class RestaurantPersistence {
    private static final String FILE_PATH = "restaurante.json";
    private static final String APP_DATA_DIR_NAME = "Sazon";
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private static final Gson gson = new GsonBuilder().setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, (JsonSerializer<LocalDateTime>) (src, typeOfSrc, context) ->
                    src == null ? JsonNull.INSTANCE : new JsonPrimitive(src.format(DATE_TIME_FORMATTER)))
            .registerTypeAdapter(LocalDateTime.class, (JsonDeserializer<LocalDateTime>) (json, typeOfT, context) -> {
                if (json == null || json.isJsonNull()) {
                    return null;
                }
                if (json.isJsonPrimitive()) {
                    try {
                        return LocalDateTime.parse(json.getAsString(), DATE_TIME_FORMATTER);
                    } catch (DateTimeParseException e) {
                        throw new JsonParseException("Formato de fecha inválido: " + json, e);
                    }
                }
                if (json.isJsonObject()) {
                    JsonObject obj = json.getAsJsonObject();
                    JsonObject dateObj = obj.getAsJsonObject("date");
                    JsonObject timeObj = obj.getAsJsonObject("time");
                    if (dateObj == null || timeObj == null) {
                        throw new JsonParseException("Objeto LocalDateTime incompleto: " + json);
                    }
                    int year = dateObj.get("year").getAsInt();
                    int month = dateObj.get("month").getAsInt();
                    int day = dateObj.get("day").getAsInt();
                    int hour = timeObj.get("hour").getAsInt();
                    int minute = timeObj.get("minute").getAsInt();
                    int second = timeObj.has("second") ? timeObj.get("second").getAsInt() : 0;
                    int nano = timeObj.has("nano") ? timeObj.get("nano").getAsInt() : 0;
                    return LocalDateTime.of(year, month, day, hour, minute, second, nano);
                }
                throw new JsonParseException("No se pudo deserializar LocalDateTime: " + json);
            })
            .registerTypeAdapter(Order.class, (JsonDeserializer<Order>) (json, typeOfT, context) -> {
                JsonObject obj = json.getAsJsonObject();

                if(obj.has("table") && !obj.get("table").isJsonNull()) {
                    return context.deserialize(json, TableOrder.class);
                }

                if ((obj.has("customer") && !obj.get("customer").isJsonNull())
                        || (obj.has("deliveryAddress") && !obj.get("deliveryAddress").isJsonNull())) {
                    return context.deserialize(json, DeliveryOrder.class);
                }

                throw new JsonParseException("No se pudo determinar el tipo de pedido (Order) a partir del JSON: " + json);
            })
            .registerTypeAdapter(Invoice.class, (JsonDeserializer<Invoice>) (json, typeOfT, context) -> {
                JsonObject obj = json.getAsJsonObject();

                if (obj.has("tipType") || obj.has("numberTable")) {
                    return context.deserialize(json, InvoiceTable.class);
                }

                if (obj.has("nameCustomer") || obj.has("deliveryAddress") || obj.has("deliveryFee")) {
                    return context.deserialize(json, InvoiceDelivery.class);
                }

                throw new JsonParseException("No se pudo determinar el tipo de factura (Invoice) a partir del JSON: " + json);
            })
            .create();

    public static void saveRestaurant(Restaurant restaurant) {
        if (restaurant == null) {
            return;
        }
        Path targetPath = resolveFilePath();
        Path parent = targetPath.toAbsolutePath().getParent();
        Path tempPath = null;
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String json = gson.toJson(restaurant);
            tempPath = Files.createTempFile(parent, "restaurante-", ".json.tmp");
            Files.writeString(tempPath, json, StandardCharsets.UTF_8);
            try {
                Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Error al guardar JSON: " + e.getMessage());
            if (tempPath != null) {
                try {
                    Files.deleteIfExists(tempPath);
                } catch (IOException ignored) {
                }
            }
        }
    }

    public static Restaurant loadRestaurant() {
        Path path = resolveFilePath();
        if (!Files.exists(path)) {
            return new Restaurant();
        }
        try {
            if (Files.size(path) == 0) {
                return new Restaurant();
            }
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                Restaurant restaurant = gson.fromJson(reader, Restaurant.class);
                return (restaurant != null) ? restaurant : new Restaurant();
            }
        } catch (IOException | JsonParseException e) {
            System.err.println("Error al cargar JSON: " + e.getMessage());
            return new Restaurant();
        }
    }

    private static Path resolveFilePath() {
        Path localPath = Paths.get(FILE_PATH).toAbsolutePath().normalize();
        Path localParent = localPath.getParent();
        if (Files.exists(localPath) && localParent != null && Files.isWritable(localParent) && Files.isWritable(localPath)) {
            return localPath;
        }

        Path appDataDir = Paths.get(System.getProperty("user.home"), APP_DATA_DIR_NAME).toAbsolutePath().normalize();
        try {
            Files.createDirectories(appDataDir);
        } catch (IOException e) {
            System.err.println("Error al crear carpeta de datos '" + appDataDir + "': " + e.getMessage());
            return localPath;
        }

        Path appDataFile = appDataDir.resolve(FILE_PATH);
        seedFileIfMissing(appDataFile);
        return appDataFile;
    }

    private static void seedFileIfMissing(Path targetFile) {
        if (Files.exists(targetFile)) {
            return;
        }
        try (InputStream seedStream = RestaurantPersistence.class.getResourceAsStream("/" + FILE_PATH)) {
            if (seedStream != null) {
                Files.copy(seedStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            System.err.println("Error al inicializar " + FILE_PATH + ": " + e.getMessage());
        }
    }
}
