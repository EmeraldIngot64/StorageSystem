package com.emeraldingot.storagesystem.gui;

import com.emeraldingot.storagesystem.StorageSystem;
import org.bukkit.NamespacedKey;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;
import java.util.function.Consumer;

public class GuiButton {
    // ID gravado no item, não depende de ItemStack.equals
    public static final NamespacedKey BUTTON_ID_KEY = new NamespacedKey(StorageSystem.getInstance(), "gui_button_id");

    private ItemStack itemStack;
    private final Consumer<InventoryClickEvent> onClick;
    private final String id = UUID.randomUUID().toString();


    public GuiButton(ItemStack itemStack, Consumer<InventoryClickEvent> onClick) {
        this.itemStack = itemStack;
        this.onClick = onClick;
        tag(itemStack);
    }

    private void tag(ItemStack itemStack) {
        ItemMeta meta = itemStack.getItemMeta();
        meta.getPersistentDataContainer().set(BUTTON_ID_KEY, PersistentDataType.STRING, id);
        itemStack.setItemMeta(meta);
    }

    public static String getId(ItemStack itemStack) {
        if (itemStack == null) {
            return null;
        }
        ItemMeta meta = itemStack.getItemMeta();
        return meta == null ? null : meta.getPersistentDataContainer().get(BUTTON_ID_KEY, PersistentDataType.STRING);
    }

    public String getId() {
        return id;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public void setItemStack(ItemStack itemStack) {
        this.itemStack = itemStack;
        tag(itemStack);
    }

    public void click(InventoryClickEvent event) {
        onClick.accept(event);
    }


}
