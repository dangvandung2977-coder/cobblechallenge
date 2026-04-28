package com.yourname.cobbleshopplus.sell;

public record SellResult(int itemCount, long money, boolean success, String message) {
    public static SellResult ok(int itemCount, long money, String message) {
        return new SellResult(itemCount, money, true, message);
    }

    public static SellResult fail(String message) {
        return new SellResult(0, 0, false, message);
    }
}
