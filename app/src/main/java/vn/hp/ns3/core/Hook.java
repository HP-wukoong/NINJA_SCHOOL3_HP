package vn.hp.ns3.core;

import java.io.InputStream;
import java.util.Random;

/**
 * Các điểm móc được tools/patch_classes.py chèn vào bytecode game gốc.
 * Mọi hàm ở đây chạy trên luồng game.
 */
public final class Hook {
    private static final Random RND = new Random();
    private static final Class<?>[] I5 = {int.class, int.class, int.class, int.class, int.class};
    private static final Class<?>[] I6 = {int.class, int.class, int.class, int.class, int.class, int.class};
    private static final Class<?>[] I1 = {int.class};

    /** Một con quái vừa chết, chờ lệnh rơi đồ đầu tiên để biết vị trí. */
    private static boolean deathPending;
    private static int potionToggle;

    private Hook() { }

    public static InputStream res(Class<?> c, String path) {
        return Platform.get().openResource(path);
    }

    /** Thay Thread.yield() trong các vòng chờ khi tải màn. */
    public static void tick() {
        try { Thread.sleep(1); } catch (InterruptedException ignored) { }
    }

    /** Thay Thread.yield() trong vòng lặp chính q.run(). */
    public static void tickGame() {
        Cheat.onTick();
        try {
            Thread.sleep(1);
            // Tạm dừng game khi mở bảng HP hoặc app ra nền.
            while (Cheat.paused) {
                Thread.sleep(50);
                Cheat.onTick();
            }
        } catch (InterruptedException ignored) { }
    }

    // --------- rơi tiền ---------
    public static void money(int x, int y, int vx, int vy, int amount) {
        long a = (long) amount * Cheat.moneyMul;
        int amt = (int) Math.min(a, 99_999_999L);
        int n = Math.max(1, Cheat.moneyCount);
        for (int i = 0; i < n; i++) {
            int dvx = i == 0 ? vx : vx + RND.nextInt(9) - 4;
            int dvy = i == 0 ? vy : vy - RND.nextInt(4);
            spawnMoney(x, y, dvx, dvy, amt);
        }
        if (deathPending) {
            deathPending = false;
            extraPotions(x, y, vx);
        }
    }

    private static void spawnMoney(int x, int y, int vx, int vy, int amt) {
        Game.call("q", "a", I5, x, y, vx, vy, amt);
    }

    // --------- rơi bình HP/MP ---------
    public static void item(int x, int y, int vx, int vy, int value, int type) {
        boolean fromDeath = deathPending;
        deathPending = false;
        if (fromDeath && Cheat.itemRate >= 0) {
            // Tỉ lệ tùy chỉnh: bỏ cách tính gốc, tự quyết định.
            extraPotions(x, y, vx);
            return;
        }
        if (type == 1) return; // nhánh gốc không rơi
        int n = Math.max(1, Cheat.itemCount);
        for (int i = 0; i < n; i++) {
            spawnPotion(x, y, i == 0 ? vx : vx + RND.nextInt(7) - 3, value, nextType());
        }
    }

    private static void extraPotions(int x, int y, int vx) {
        int rate = Cheat.itemRate;
        if (rate < 0) return;
        if (RND.nextInt(100) >= rate) return;
        int n = Math.max(1, Cheat.itemCount);
        for (int i = 0; i < n; i++) {
            spawnPotion(x, y, vx + RND.nextInt(7) - 3, Cheat.potionValue, nextType());
        }
    }

    private static int nextType() {
        if (!Cheat.mpDrops) return 0;
        return (potionToggle++ & 1);
    }

    /** Ghi thẳng vào mảng bình của q (cho phép cả bình MP: cY=1). */
    public static void spawnPotion(int x, int y, int vx, int value, int type) {
        try {
            int slots = Game.getInt("q", "Y");
            int[] ab = (int[]) Game.get("q", "ab");
            if (ab == null) return;
            int k = 0;
            while (k < slots && k < ab.length && ab[k] != 0) k++;
            if (k >= slots || k >= ab.length) return;
            ((int[]) Game.get("q", "Z"))[k] = x;
            ((int[]) Game.get("q", "aa"))[k] = y;
            ((int[]) Game.get("q", "cZ"))[k] = vx;
            ((int[]) Game.get("q", "da"))[k] = -5;
            ((int[]) Game.get("q", "dc"))[k] = value;
            ((int[]) Game.get("q", "cY"))[k] = type;
            ((int[]) Game.get("q", "db"))[k] = value < 200 ? 0 : value < 400 ? 1 : 2;
            ab[k] = 1;
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    // --------- kinh nghiệm ---------
    public static void exp(int v) {
        deathPending = true;
        long e = (long) v * Cheat.expMul;
        Game.call("h", "d", I1, (int) Math.min(e, 50_000_000L));
    }

    // --------- số ô chứa vật phẩm rơi ---------
    public static void moneySlots() { Game.setInt("q", "af", Math.max(5, Cheat.moneySlots)); }
    public static void potionSlots() { Game.setInt("q", "Y", Math.max(5, Cheat.potionSlots)); }
}
