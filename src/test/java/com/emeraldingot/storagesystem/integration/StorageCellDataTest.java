package com.emeraldingot.storagesystem.integration;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import com.emeraldingot.storagesystem.item.CellSettings;
import com.emeraldingot.storagesystem.item.StorageCell;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// O núcleo do plugin com itens e banco de verdade: guardar, retirar, prioridade, filtro e inventário externo
class StorageCellDataTest {

    @TempDir
    File dir;

    private DatabaseManager database;

    @BeforeEach
    void setUp() throws Exception {
        MockBukkit.mock();
        MockBukkit.load(StorageSystem.class);
        // o plugin abriu o próprio banco no onEnable; usamos um limpo para isolar cada teste
        database = new DatabaseManager(new File(dir, "test.db").getAbsolutePath());
        StorageCellType.resetCapacities();
    }

    @AfterEach
    void tearDown() throws Exception {
        database.closeConnection();
        StorageCellType.resetCapacities();
        MockBukkit.unmock();
    }

    private ItemStack newCell(StorageCellType type) throws Exception {
        UUID uuid = UUID.randomUUID();
        database.addStorageCell(uuid);
        return type.getCell().getStack(0, uuid);
    }

    private StorageCellData data(List<ItemStack> cells, List<StorageCellData.External> externals) {
        return new StorageCellData(null, cells, externals);
    }

    private static int amountOf(StorageCellData data, Material material) {
        return data.getItems().stream().filter(i -> i.getType() == material).mapToInt(ItemStack::getAmount).sum();
    }

    @Test
    void depositAndWithdrawKeepTheCountersInSync() throws Exception {
        ItemStack cell = newCell(StorageCellType.CELL_4K);
        StorageCellData data = data(List.of(cell), List.of());

        data.add(new ItemStack(Material.DIAMOND, 100));
        assertEquals(100, amountOf(data, Material.DIAMOND));
        assertEquals(100, StorageCell.getBytesUsed(cell));

        data.remove(new ItemStack(Material.DIAMOND, 40));
        assertEquals(60, amountOf(data, Material.DIAMOND));
        assertEquals(60, StorageCell.getBytesUsed(cell));
    }

    @Test
    void unstackableItemsCostMoreBytes() throws Exception {
        ItemStack cell = newCell(StorageCellType.CELL_1K);
        StorageCellData data = data(List.of(cell), List.of());

        data.add(new ItemStack(Material.DIAMOND_SWORD, 1)); // empilha até 1: 64 bytes
        assertEquals(64, StorageCell.getBytesUsed(cell));
    }

    @Test
    void aFullCellRefusesWhatDoesNotFit() throws Exception {
        ItemStack cell = newCell(StorageCellType.CELL_1K);
        StorageCellData data = data(List.of(cell), List.of());

        assertTrue(data.canFit(new ItemStack(Material.DIAMOND, 1024)));
        assertFalse(data.canFit(new ItemStack(Material.DIAMOND, 1025)));
    }

    @Test
    void loweredCapacityBelowStoredDataNeverGoesNegative() throws Exception {
        ItemStack cell = newCell(StorageCellType.CELL_4K);
        StorageCellData data = data(List.of(cell), List.of());
        data.add(new ItemStack(Material.DIAMOND, 2000));

        StorageCellType.applyCapacities(type -> type == StorageCellType.CELL_4K ? 512 : type.getDefaultCapacity());

        assertEquals(0, data.fitAmount(new ItemStack(Material.DIAMOND, 1)));
        assertEquals(2000, amountOf(data, Material.DIAMOND), "stored items are never removed");
    }

    @Test
    void higherPriorityCellReceivesItemsFirst() throws Exception {
        ItemStack low = newCell(StorageCellType.CELL_4K);
        ItemStack high = newCell(StorageCellType.CELL_4K);
        CellSettings.setPriority(high, 10);
        StorageCellData data = data(List.of(low, high), List.of());

        data.add(new ItemStack(Material.DIAMOND, 50));

        assertEquals(50, StorageCell.getBytesUsed(high));
        assertEquals(0, StorageCell.getBytesUsed(low));
    }

    @Test
    void filteredCellOnlyTakesItsMaterials() throws Exception {
        ItemStack gems = newCell(StorageCellType.CELL_4K);
        ItemStack any = newCell(StorageCellType.CELL_4K);
        CellSettings.setFilter(gems, Set.of("DIAMOND"));
        CellSettings.setPriority(gems, 5);
        StorageCellData data = data(List.of(any, gems), List.of());

        data.add(new ItemStack(Material.DIRT, 30));
        data.add(new ItemStack(Material.DIAMOND, 20));

        assertEquals(20, StorageCell.getBytesUsed(gems), "only the diamonds");
        assertEquals(30, StorageCell.getBytesUsed(any), "dirt goes to the unfiltered cell");
    }

    @Test
    void aFilterNeverStopsAnItemFromReturningToTheCellThatHoldsIt() throws Exception {
        ItemStack cell = newCell(StorageCellType.CELL_4K);
        StorageCellData data = data(List.of(cell), List.of());
        data.add(new ItemStack(Material.DIRT, 10));

        CellSettings.setFilter(cell, Set.of("DIAMOND")); // filtro criado depois de a célula já ter terra
        data.remove(new ItemStack(Material.DIRT, 4));
        data.add(new ItemStack(Material.DIRT, 4)); // devolvendo o que foi retirado

        assertEquals(10, amountOf(data, Material.DIRT));
    }

    @Test
    void settingsSurviveACellUpgrade() throws Exception {
        ItemStack old = newCell(StorageCellType.CELL_1K);
        CellSettings.setFilter(old, Set.of("DIAMOND", "EMERALD"));
        CellSettings.setPriority(old, 7);

        ItemStack upgraded = StorageCellType.CELL_4K.getCell().getStack(0, StorageCell.getUuid(old));
        CellSettings.copy(old, upgraded);

        assertEquals(Set.of("DIAMOND", "EMERALD"), CellSettings.getFilter(upgraded));
        assertEquals(7, CellSettings.getPriority(upgraded));
    }

    // ---- inventário externo (Storage Bus) ----

    private StorageCellData.External external(Inventory inventory, List<ItemStack> filterItems, boolean blacklist) {
        return new StorageCellData.External(inventory, new StorageBusBlock.BusFilter(StorageBusBlock.BusType.STORAGE, filterItems, blacklist));
    }

    @Test
    void externalInventoryIsPartOfTheStorage() throws Exception {
        Inventory chest = Bukkit.createInventory(null, 27);
        chest.addItem(new ItemStack(Material.IRON_INGOT, 40));
        ItemStack cell = newCell(StorageCellType.CELL_1K);
        StorageCellData data = data(List.of(cell), List.of(external(chest, List.of(), false)));

        assertEquals(40, amountOf(data, Material.IRON_INGOT));

        data.remove(new ItemStack(Material.IRON_INGOT, 15));
        assertEquals(25, amountOf(data, Material.IRON_INGOT));
        assertEquals(25, chest.all(Material.IRON_INGOT).values().stream().mapToInt(ItemStack::getAmount).sum());
    }

    @Test
    void cellsFillBeforeTheExternalInventory() throws Exception {
        Inventory chest = Bukkit.createInventory(null, 27);
        ItemStack cell = newCell(StorageCellType.CELL_1K); // cabe 1024 diamantes
        StorageCellData data = data(List.of(cell), List.of(external(chest, List.of(), false)));

        data.add(new ItemStack(Material.DIAMOND, 1100));

        assertEquals(1024, StorageCell.getBytesUsed(cell));
        assertEquals(76, chest.all(Material.DIAMOND).values().stream().mapToInt(ItemStack::getAmount).sum());
        assertEquals(1100, amountOf(data, Material.DIAMOND));
    }

    @Test
    void externalFreeSpaceCountsInFitAmount() throws Exception {
        Inventory chest = Bukkit.createInventory(null, 9); // 9 * 64
        StorageCellData data = data(List.of(), List.of(external(chest, List.of(), false)));

        assertEquals(576, data.fitAmount(new ItemStack(Material.STONE, 1)));
        chest.addItem(new ItemStack(Material.STONE, 60)); // 4 de folga no mesmo slot
        assertEquals(576 - 60, data.fitAmount(new ItemStack(Material.STONE, 1)));
    }

    @Test
    void externalFilterHidesAndRefusesOtherItems() throws Exception {
        Inventory chest = Bukkit.createInventory(null, 27);
        chest.addItem(new ItemStack(Material.COAL, 10), new ItemStack(Material.DIRT, 10));
        List<ItemStack> only = List.of(new ItemStack(Material.COAL));
        StorageCellData data = data(List.of(), List.of(external(chest, only, false)));

        assertEquals(10, amountOf(data, Material.COAL));
        assertEquals(0, amountOf(data, Material.DIRT), "filtered out items are invisible to the terminal");
        assertEquals(0, data.fitAmount(new ItemStack(Material.DIRT, 1)));
    }

    @Test
    void removingMoreThanTheExternalHoldsNeverInventsItems() throws Exception {
        Inventory chest = Bukkit.createInventory(null, 27);
        chest.addItem(new ItemStack(Material.IRON_INGOT, 5));
        StorageCellData data = data(List.of(), List.of(external(chest, List.of(), false)));

        data.remove(new ItemStack(Material.IRON_INGOT, 50));

        assertEquals(0, amountOf(data, Material.IRON_INGOT));
    }

    // O MockBukkit devolve a mesma localização para qualquer baú, então a comparação por posição não é
    // testável aqui; o que dá para garantir é a exclusão do próprio inventário e a imutabilidade da visão original.
    @Test
    void excludingAnInventoryRemovesItFromTheStorageView() throws Exception {
        Inventory chest = Bukkit.createInventory(null, 27);
        chest.addItem(new ItemStack(Material.IRON_INGOT, 5));
        StorageCellData data = data(List.of(), new ArrayList<>(List.of(external(chest, List.of(), false))));

        assertEquals(5, amountOf(data, Material.IRON_INGOT));

        StorageCellData scoped = data.excluding(chest);
        assertEquals(0, amountOf(scoped, Material.IRON_INGOT), "the inventory an import/export bus moves is not storage for that bus");
        assertEquals(5, amountOf(data, Material.IRON_INGOT), "the original view is untouched");
    }
}
