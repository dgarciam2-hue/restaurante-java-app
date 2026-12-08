package com.devtalles.proyecto.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Table {
    private int numberTable;
    private TableStatus tableStatus;

    public Table(int numberTable) {
        this.numberTable = numberTable;
    }
}
