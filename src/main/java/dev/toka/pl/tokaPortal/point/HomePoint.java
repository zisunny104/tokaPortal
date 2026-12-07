package dev.toka.pl.tokaPortal.point;

import cn.nukkit.Player;
import cn.nukkit.level.Location;
import cn.nukkit.utils.ConfigSection;
import dev.toka.pl.tokaPortal.utils.Utils;

import java.util.UUID;

/**
 * 住家。擁有者以 UUID（owner）為準；ownerName 是最後已知名稱，只用來顯示與比對舊資料。
 * 舊資料只有 creator（玩家名稱）：owner 為 null 的是 legacy 住家，待同名玩家登入取回。
 * 寫出時 creator 一律照寫為最後已知名稱，舊版 jar 仍讀得懂。
 */
public class HomePoint {
    private final int id;
    private final Location location;
    private final String name, type, level;
    private UUID owner;
    private String ownerName;
    private ConfigSection original = new ConfigSection();

    /** 新建的住家。 */
    public HomePoint(int id, String name, String type, UUID owner, String ownerName, Location location) {
        this.id = id; this.name = name; this.type = type;
        this.owner = owner; this.ownerName = ownerName;
        this.location = location; this.level = location.getLevel().getName();
    }

    /** 從存檔讀回；原始內容保留，寫出時未知欄位不遺失。 */
    public HomePoint(int id, ConfigSection stored) {
        ConfigSection position = stored.getSection("loc");
        String shown = stored.getString("ownerName", "");
        this.id = id;
        this.original = new ConfigSection(stored);
        this.name = stored.getString("name");
        this.type = stored.getString("type");
        this.owner = parseUuid(stored.getString("owner", ""));
        this.ownerName = shown.isBlank() ? stored.getString("creator") : shown;
        this.location = Utils.parseLocation(position);
        this.level = position.getString("level");
    }

    /** 不是合法 UUID 字串時回傳 null（視為沒有 owner）。 */
    public static UUID parseUuid(String text) {
        if (text == null || text.isBlank()) return null;
        try { return UUID.fromString(text.strip()); }
        catch (IllegalArgumentException e) { return null; }
    }

    public int getId() { return id; }

    public String getName() { return name; }

    /** 最後已知的擁有者名稱（相容舊 API）。 */
    public String getCreator() { return ownerName; }

    /** 擁有者 UUID；legacy 住家為 null。 */
    public UUID getOwner() {
        return owner;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public boolean isLegacy() {
        return owner == null;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    /** 把 legacy 住家交給玩家（名稱同時更新為其目前名稱）。 */
    public void claim(UUID owner, String ownerName) {
        this.owner = owner;
        this.ownerName = ownerName;
    }

    public Location getLocation() { return location; }

    /** Player 與 UUID 以 UUID 比對；字串為名稱（不分大小寫），只作為舊 API 相容。legacy 住家不屬於任何 Player／UUID。 */
    public boolean isCreator(Object who) {
        Object key = who instanceof Player player ? player.getUniqueId() : who;
        if (key instanceof UUID uuid) return uuid.equals(owner);
        return key instanceof String text && ownerName != null && ownerName.equalsIgnoreCase(text);
    }

    public ConfigSection getRawData() {
        ConfigSection data = new ConfigSection(original);
        data.set("name", name);
        data.set("type", type);
        data.set("creator", ownerName);
        if (owner != null) data.set("owner", owner.toString());
        data.set("ownerName", ownerName);
        ConfigSection oldPosition = original.getSection("loc");
        ConfigSection position = oldPosition == null ? new ConfigSection() : new ConfigSection(oldPosition);
        position.set("x", location.x);
        position.set("y", location.y);
        position.set("z", location.z);
        position.set("yaw", location.yaw);
        position.set("pitch", location.pitch);
        position.set("level", level);
        data.set("loc", position);
        return data;
    }
}
