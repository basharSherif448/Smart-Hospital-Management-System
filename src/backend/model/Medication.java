package backend.model;

import backend.model.enums.StockStatus;
import backend.util.ValidationHelper;

public class Medication {
    private String id;
    private String name;
    private String category;
    private int stock;
    private int reorderLevel;
    private double unitPrice;

    public Medication(String id, String name, String category,
                      int stock, int reorderLevel, double unitPrice) {
        setId(id);
        setName(name);
        setCategory(category);
        setStock(stock);
        setReorderLevel(reorderLevel);
        setUnitPrice(unitPrice);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (!ValidationHelper.isValidString(id)) {
            throw new IllegalArgumentException("Medication ID cannot be empty.");
        }
        this.id = id.trim();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (!ValidationHelper.isValidString(name)) {
            throw new IllegalArgumentException("Medication name cannot be empty.");
        }
        this.name = name.trim().replace(",", " ");
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        if (!ValidationHelper.isValidString(category)) {
            throw new IllegalArgumentException("Medication category cannot be empty.");
        }
        this.category = category.trim().replace(",", " ");
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
        this.stock = stock;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        if (reorderLevel < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative.");
        }
        this.reorderLevel = reorderLevel;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        if (!Double.isFinite(unitPrice) || unitPrice <= 0) {
            throw new IllegalArgumentException("Unit price must be a finite positive number.");
        }
        this.unitPrice = Math.round(unitPrice * 100.0) / 100.0;
    }

    public StockStatus getStockStatus() {
        if (stock == 0) {
            return StockStatus.OUT_OF_STOCK;
        }
        if (stock <= reorderLevel) {
            return StockStatus.LOW_STOCK;
        }
        return StockStatus.IN_STOCK;
    }

    @Override
    public String toString() {
        return id + "," + name + "," + category + "," + stock + "," + reorderLevel + "," + unitPrice;
    }
}
