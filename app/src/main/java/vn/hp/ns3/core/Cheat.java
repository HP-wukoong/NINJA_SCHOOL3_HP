package vn.hp.ns3.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

/** Thông số tùy chỉnh của bản HP + các thao tác chỉnh game. */
public final class Cheat {
    // ---- rơi đồ ----
    public static volatile int moneyMul = 1;      // hệ số tiền mỗi túi
    public static volatile int moneyCount = 1;    // số túi tiền mỗi lần rơi
    public static volatile int itemRate = -1;     // % rơi bình khi hạ quái, -1 = như gốc
    public static volatile int itemCount = 1;     // số bình mỗi lần rơi
    public static volatile int potionValue = 120; // lượng hồi của bình do bản HP tạo
    public static volatile boolean mpDrops = true;
    public static volatile int expMul = 1;
    public static volatile int moneySlots = 20;
    public static volatile int potionSlots = 10;
    // ---- nhân vật ----
    public static volatile boolean godMode;
    public static volatile boolean infiniteMp;
    public static volatile boolean lockMoney;
    public static volatile int lockMoneyValue = 999_999;
    public static volatile boolean fullVersion = true;
    // ---- tốc độ ----
    public static volatile int frameMs = 40;

    // ---- điều khiển từ app ----
    public static volatile boolean paused;
    private static volatile boolean saveRequested;

    private static long lastTick;

    /** Yêu cầu luồng game tự lưu ở nhịp kế tiếp (an toàn hơn gọi từ luồng giao diện). */
    public static void requestSave() { saveRequested = true; }

    private Cheat() { }

    /** Gọi trên luồng game (từ Hook.tick), ~20 lần/giây. */
    static void onTick() {
        long now = System.currentTimeMillis();
        if (now - lastTick < 50) return;
        lastTick = now;
        try {
            if (fullVersion && !Game.getBool("b", "a")) Game.setBool("b", "a", true);
            if (Game.getInt("q", "bJ") != frameMs) Game.setInt("q", "bJ", frameMs);
            if (!Game.inPlay()) return;
            if (saveRequested) {
                saveRequested = false;
                saveNow();
            }
            if (godMode) {
                int max = Game.getInt("h", "az");
                if (max > 0 && Game.getInt("h", "ay") < max) Game.setInt("h", "ay", max);
            }
            if (infiniteMp) {
                int max = Game.getInt("h", "aB");
                if (max > 0 && Game.getInt("h", "aA") < max) Game.setInt("h", "aA", max);
            }
            if (lockMoney && Game.getInt("q", "ae") < lockMoneyValue) Game.setInt("q", "ae", lockMoneyValue);
        } catch (Throwable ignored) {
        }
    }

    // ================= thao tác một lần =================
    public static int money() { return Game.getInt("q", "ae"); }
    public static void setMoney(int v) { Game.setInt("q", "ae", Math.max(0, v)); dirty(); }

    public static int hp() { return Game.getInt("h", "ay"); }
    public static int hpMax() { return Game.getInt("h", "az"); }
    public static int mp() { return Game.getInt("h", "aA"); }
    public static int mpMax() { return Game.getInt("h", "aB"); }
    public static int attack() { return Game.getInt("h", "aw"); }
    public static int level() { return Game.getInt("h", "aM"); }

    public static void setHpMax(int v) { Game.setInt("h", "az", v); Game.setInt("h", "ay", v); dirty(); }
    public static void setMpMax(int v) { Game.setInt("h", "aB", v); Game.setInt("h", "aA", v); dirty(); }
    public static void setAttack(int v) { Game.setInt("h", "aw", v); dirty(); }

    public static void heal() {
        Game.setInt("h", "ay", hpMax());
        Game.setInt("h", "aA", mpMax());
    }

    public static void addExp(int v) {
        Game.call("h", "d", new Class<?>[]{int.class}, v);
    }

    public static void unlockMaps() {
        boolean[] br = (boolean[]) Game.get("q", "br");
        if (br != null) for (int i = 0; i < br.length; i++) br[i] = true;
        dirty();
    }

    /**
     * Nhận vật phẩm của cửa hàng tin nhắn (SMS) — miễn phí.
     * id: 1-3 bình HP, 4-6 bình MP, 7-11 vũ khí, 12-16 bùa/đạo cụ, 17-18 thú hỗ trợ.
     */
    public static void giveShopItem(int id) {
        if (id >= 7 && id <= 11) {
            Game.setInt("q", "bi", 1);
            Game.setInt("q", "bh", id - 7);
        }
        Game.call("b", "a", new Class<?>[]{String.class, String.class, int.class}, "HP FREE", "cbs://0", id);
    }

    /** Đánh dấu để game tự lưu ở lần lưu kế tiếp. */
    static void dirty() {
        try { Game.setBool("q", "aW", true); } catch (Throwable ignored) { }
    }

    /** Lưu game ngay (hàm lưu gốc q.a()). */
    public static void saveNow() {
        Game.setBool("q", "aW", true);
        Game.call("q", "a", new Class<?>[0]);
    }

    // ================= lưu thiết lập =================
    private static File file() { return new File(Platform.get().dataDir(), "hp_thong_so.properties"); }

    public static void load() {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(file())) {
            p.load(in);
        } catch (Exception e) {
            return;
        }
        moneyMul = gi(p, "moneyMul", moneyMul);
        moneyCount = gi(p, "moneyCount", moneyCount);
        itemRate = gi(p, "itemRate", itemRate);
        itemCount = gi(p, "itemCount", itemCount);
        potionValue = gi(p, "potionValue", potionValue);
        mpDrops = gb(p, "mpDrops", mpDrops);
        expMul = gi(p, "expMul", expMul);
        godMode = gb(p, "godMode", godMode);
        infiniteMp = gb(p, "infiniteMp", infiniteMp);
        lockMoney = gb(p, "lockMoney", lockMoney);
        lockMoneyValue = gi(p, "lockMoneyValue", lockMoneyValue);
        fullVersion = gb(p, "fullVersion", fullVersion);
        frameMs = gi(p, "frameMs", frameMs);
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("moneyMul", "" + moneyMul);
        p.setProperty("moneyCount", "" + moneyCount);
        p.setProperty("itemRate", "" + itemRate);
        p.setProperty("itemCount", "" + itemCount);
        p.setProperty("potionValue", "" + potionValue);
        p.setProperty("mpDrops", "" + mpDrops);
        p.setProperty("expMul", "" + expMul);
        p.setProperty("godMode", "" + godMode);
        p.setProperty("infiniteMp", "" + infiniteMp);
        p.setProperty("lockMoney", "" + lockMoney);
        p.setProperty("lockMoneyValue", "" + lockMoneyValue);
        p.setProperty("fullVersion", "" + fullVersion);
        p.setProperty("frameMs", "" + frameMs);
        try (FileOutputStream out = new FileOutputStream(file())) {
            p.store(out, "Ninja School 3 HP");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static int gi(Properties p, String k, int d) {
        try { return Integer.parseInt(p.getProperty(k, "" + d).trim()); } catch (Exception e) { return d; }
    }

    private static boolean gb(Properties p, String k, boolean d) {
        String v = p.getProperty(k);
        return v == null ? d : Boolean.parseBoolean(v.trim());
    }
}
