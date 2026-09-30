package kz.bay.parfume.modules.inventory.domain;
/** Lightweight immutable catalog label, excludes image and mutable stock. */
public record InventoryLabel(Long id,String brand,String name,String sku) {
    public Long getId(){return id;} public String getBrand(){return brand;} public String getName(){return name;} public String getSku(){return sku;}
}
