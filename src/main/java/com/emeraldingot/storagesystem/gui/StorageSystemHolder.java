package com.emeraldingot.storagesystem.gui;

import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class StorageSystemHolder implements InventoryHolder {

    private final StorageCellData storageCellData;
    private final int pageNumber;

    public StorageSystemHolder(StorageCellData storageCellData, int pageNumber) {
        this.storageCellData = storageCellData;
        this.pageNumber = pageNumber;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }

    public StorageCellData getStorageCellData() {
        return storageCellData;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    // Busca ativa da página (null na lista normal)
    private com.emeraldingot.storagesystem.impl.SearchData searchData;

    // Página das variações de um material (null nas listas normais)
    private org.bukkit.Material variantsOf;
    // Busca da lista de onde a página de variações foi aberta (o botão Voltar volta para ela)
    private com.emeraldingot.storagesystem.impl.SearchData originSearch;

    public org.bukkit.Material getVariantsOf() {
        return variantsOf;
    }

    public void setVariantsOf(org.bukkit.Material variantsOf) {
        this.variantsOf = variantsOf;
    }

    public com.emeraldingot.storagesystem.impl.SearchData getOriginSearch() {
        return originSearch;
    }

    public void setOriginSearch(com.emeraldingot.storagesystem.impl.SearchData originSearch) {
        this.originSearch = originSearch;
    }

    public com.emeraldingot.storagesystem.impl.SearchData getSearchData() {
        return searchData;
    }

    public void setSearchData(com.emeraldingot.storagesystem.impl.SearchData searchData) {
        this.searchData = searchData;
    }
}
