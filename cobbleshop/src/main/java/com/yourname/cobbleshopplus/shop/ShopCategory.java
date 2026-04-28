package com.yourname.cobbleshopplus.shop;

import java.util.ArrayList;
import java.util.List;

public class ShopCategory {
    public String id = "";
    public String displayName = "";
    public String icon = "minecraft:chest";
    public int slot = -1;
    public int rows = 6;
    public String permission = "";
    public boolean enabled = true;
    public List<ShopItemEntry> items = new ArrayList<>();

    public int safeRows() {
        return Math.max(1, Math.min(6, rows));
    }
}
