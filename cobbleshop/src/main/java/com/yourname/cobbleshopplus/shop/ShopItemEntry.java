package com.yourname.cobbleshopplus.shop;

import java.util.ArrayList;
import java.util.List;

public class ShopItemEntry {
    public String id = "";
    public int slot = -1;
    public String item = "minecraft:stone";
    public String displayName = "";
    public int amount = 1;
    public long buyPrice = 0;
    public long sellPrice = 0;
    public String currency = "COBBLEDOLLARS";
    public boolean enabled = true;
    public List<String> lore = new ArrayList<>();
}
