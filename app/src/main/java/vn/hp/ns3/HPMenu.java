package vn.hp.ns3;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

import javax.microedition.media.Manager;

import vn.hp.ns3.core.Cheat;
import vn.hp.ns3.core.Game;

/** Bảng "⚙ HP": chỉnh thông số, rơi đồ, cửa hàng miễn phí, cài đặt điều khiển. */
final class HPMenu {
    private static final int BG = 0xF2141821, CARD = 0xFF1E2430, ACCENT = 0xFFFFB020, TXT = 0xFFECEFF4, SUB = 0xFF9AA3B2;

    private final MainActivity act;
    private final GameView view;
    private final SharedPreferences prefs;
    private final Runnable onClosed;
    private Dialog dlg;
    private TextView stats;
    private final float dp;

    HPMenu(MainActivity a, GameView v, SharedPreferences p, Runnable onClosed) {
        act = a;
        view = v;
        prefs = p;
        this.onClosed = onClosed;
        dp = a.getResources().getDisplayMetrics().density;
    }

    void show() {
        Cheat.paused = true;
        dlg = new Dialog(act);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(act);
        LinearLayout root = col();
        root.setPadding(px(14), px(12), px(14), px(18));
        sv.addView(root);

        TextView title = new TextView(act);
        title.setText("NINJA SCHOOL 3 · HP");
        title.setTextColor(ACCENT);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        TextView owner = small("Bản dựng lại offline · Chủ sở hữu: Nguyễn Hồ Hoài Phúc");
        root.addView(owner);

        stats = new TextView(act);
        stats.setTextColor(TXT);
        stats.setTextSize(14);
        stats.setPadding(px(10), px(8), px(10), px(8));
        stats.setBackground(round(CARD, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = px(10);
        root.addView(stats, lp);
        refreshStats();

        boolean inGame = Game.inPlay();
        if (!inGame) {
            TextView w = small("⚠ Vào màn chơi rồi mở bảng này để chỉnh tiền/máu/cửa hàng.");
            w.setTextColor(0xFFFF8A65);
            root.addView(w);
        }

        // ---------------- RƠI ĐỒ ----------------
        section(root, "RƠI ĐỒ KHI HẠ QUÁI");
        choice(root, "Hệ số tiền mỗi túi", new String[]{"×1", "×2", "×5", "×10", "×50", "×100"},
                new int[]{1, 2, 5, 10, 50, 100}, Cheat.moneyMul, v -> Cheat.moneyMul = v);
        choice(root, "Số túi tiền mỗi lần rơi", new String[]{"1", "2", "3", "5", "8", "10"},
                new int[]{1, 2, 3, 5, 8, 10}, Cheat.moneyCount, v -> Cheat.moneyCount = v);
        choice(root, "Tỉ lệ rơi bình HP/MP", new String[]{"Gốc", "10%", "25%", "50%", "75%", "100%"},
                new int[]{-1, 10, 25, 50, 75, 100}, Cheat.itemRate, v -> Cheat.itemRate = v);
        choice(root, "Số bình mỗi lần rơi", new String[]{"1", "2", "3", "4", "5"},
                new int[]{1, 2, 3, 4, 5}, Cheat.itemCount, v -> Cheat.itemCount = v);
        choice(root, "Lượng hồi của bình rơi thêm", new String[]{"60", "120", "300", "600", "1500"},
                new int[]{60, 120, 300, 600, 1500}, Cheat.potionValue, v -> Cheat.potionValue = v);
        toggle(root, "Rơi cả bình MP (xen kẽ HP/MP)", Cheat.mpDrops, v -> Cheat.mpDrops = v);
        choice(root, "Hệ số kinh nghiệm (EXP)", new String[]{"×1", "×2", "×3", "×5", "×10", "×20"},
                new int[]{1, 2, 3, 5, 10, 20}, Cheat.expMul, v -> Cheat.expMul = v);

        // ---------------- NHÂN VẬT ----------------
        section(root, "NHÂN VẬT");
        numberRow(root, "Tiền ($)", () -> Cheat.money(), v -> Cheat.setMoney(v));
        LinearLayout quick = row();
        quick.addView(btn("+10K", () -> Cheat.setMoney(Cheat.money() + 10_000)));
        quick.addView(btn("+100K", () -> Cheat.setMoney(Cheat.money() + 100_000)));
        quick.addView(btn("+1 triệu", () -> Cheat.setMoney(Cheat.money() + 1_000_000)));
        root.addView(quick);
        numberRow(root, "Máu tối đa", Cheat::hpMax, Cheat::setHpMax);
        numberRow(root, "Mana tối đa", Cheat::mpMax, Cheat::setMpMax);
        numberRow(root, "Sức công", Cheat::attack, Cheat::setAttack);
        LinearLayout r2 = row();
        r2.addView(btn("Hồi đầy HP/MP", Cheat::heal));
        r2.addView(btn("+5000 EXP", () -> Cheat.addExp(5000)));
        root.addView(r2);
        toggle(root, "Bất tử (máu luôn đầy)", Cheat.godMode, v -> Cheat.godMode = v);
        toggle(root, "Mana vô hạn", Cheat.infiniteMp, v -> Cheat.infiniteMp = v);
        toggle(root, "Khóa tiền tối thiểu 999.999$", Cheat.lockMoney, v -> Cheat.lockMoney = v);
        toggle(root, "Mở bản đầy đủ (lên cấp 27+ không cần kích hoạt)", Cheat.fullVersion, v -> Cheat.fullVersion = v);

        // ---------------- CỬA HÀNG ----------------
        section(root, "CỬA HÀNG MIỄN PHÍ (đồ SMS của game)");
        root.addView(small("Nhận ngay, không gửi tin nhắn. Vũ khí sẽ hiện thông báo trong game."));
        String[][] shop = {
                {"Bình HP nhỏ", "1"}, {"Bình HP vừa", "2"}, {"Bình HP to", "3"},
                {"Bình MP nhỏ", "4"}, {"Bình MP vừa", "5"}, {"Bình MP to", "6"},
                {"Fukiya", "7"}, {"Hebi", "8"}, {"Lôi thiên kiếm", "9"},
                {"Hàn băng kiếm", "10"}, {"Hỏa long kiếm", "11"},
                {"Ashiko", "12"}, {"Bùa nộ", "13"}, {"Bùa tàng hình", "14"},
                {"Bùa độn thổ", "15"}, {"Ngọc thể thần", "16"},
                {"Cú thông thái", "17"}, {"Chim giúp việc", "18"}};
        LinearLayout grid = null;
        for (int i = 0; i < shop.length; i++) {
            if (i % 3 == 0) { grid = row(); root.addView(grid); }
            final int id = Integer.parseInt(shop[i][1]);
            final String name = shop[i][0];
            grid.addView(btn(name, () -> {
                if (!Game.inPlay()) { toast("Hãy vào màn chơi trước"); return; }
                Cheat.giveShopItem(id);
                toast("Đã nhận: " + name);
                if (id >= 7 && id <= 11) close();
            }));
        }

        // ---------------- KHÁC ----------------
        section(root, "BẢN ĐỒ & TỐC ĐỘ");
        LinearLayout r3 = row();
        r3.addView(btn("Mở khóa mọi bản đồ", () -> { Cheat.unlockMaps(); toast("Đã mở khóa bản đồ"); }));
        r3.addView(btn("Lưu game ngay", () -> { Cheat.requestSave(); toast("Sẽ lưu khi tiếp tục chơi"); }));
        root.addView(r3);
        choice(root, "Tốc độ game", new String[]{"Chậm", "Thường", "Nhanh", "Rất nhanh"},
                new int[]{60, 40, 30, 22}, Cheat.frameMs, v -> Cheat.frameMs = v);

        section(root, "NÚT CẢM ỨNG");
        Button edit = btn("✎  Chỉnh nút: di chuyển · cỡ · độ mờ · gán chức năng", () -> {
            close();
            act.startEditMode();
        });
        edit.setBackground(round(0xFF2B3A55, 10));
        root.addView(edit, new LinearLayout.LayoutParams(-1, px(48)));
        choice(root, "Độ rõ tất cả nút", new String[]{"30%", "50%", "70%", "85%", "100%"},
                new int[]{30, 50, 70, 85, 100}, Math.round(view.globalAlpha * 100), v -> {
                    view.globalAlpha = v / 100f; prefs.edit().putInt("galpha", v).apply(); view.invalidate();
                });
        toggle(root, "Cần di chuyển nổi (chạm đâu bên trái hiện cần ở đó)", view.floatingStick, v -> {
            view.floatingStick = v; prefs.edit().putBoolean("float", v).apply();
        });
        toggle(root, "Rung khi bấm nút", view.vibrate, v -> {
            view.vibrate = v; prefs.edit().putBoolean("vibrate", v).apply();
        });

        section(root, "MÀN HÌNH");
        root.addView(small("Đổi tầm nhìn / hướng màn hình: game tự khởi động lại (tiến trình đã lưu được giữ)."));
        choice(root, "Tầm nhìn (càng lớn càng thấy xa, nhân vật nhỏ hơn)",
                new String[]{"Gần · 240", "Vừa · 270", "Xa · 300"},
                new int[]{240, 270, 300}, prefs.getInt("fov", 240), v -> {
                    if (v == prefs.getInt("fov", 240)) return;
                    prefs.edit().putInt("fov", v).commit(); act.restartGame();
                });
        choice(root, "Hướng màn hình", new String[]{"Ngang (toàn màn)", "Dọc"},
                new int[]{0, 1}, prefs.getInt("orient2", 0), v -> {
                    if (v == prefs.getInt("orient2", 0)) return;
                    prefs.edit().putInt("orient2", v).commit(); act.restartGame();
                });
        toggle(root, "Làm mịn hình (tắt = điểm ảnh sắc nét)", view.smooth, v -> {
            view.smooth = v; prefs.edit().putBoolean("smooth", v).apply(); view.invalidate();
        });
        choice(root, "Âm lượng nhạc", new String[]{"Tắt", "25%", "50%", "75%", "100%", "Theo game"},
                new int[]{0, 25, 50, 75, 100, -1}, prefs.getInt("vol", -1), v -> {
                    prefs.edit().putInt("vol", v).apply(); Manager.masterVolume = v; Manager.Registry.refreshVolume();
                });

        section(root, "HƯỚNG DẪN");
        root.addView(small("• Cần bên trái: di chuyển (đẩy lên = nhảy, xuống = ngồi)\n"
                + "• Nút kiếm lớn: đánh · ×3: đánh liên tục khi giữ · ⇄: đổi vũ khí\n"
                + "• Bình đỏ/xanh: dùng bình HP/MP (số = số bình còn)\n"
                + "• ≡ Menu / Chọn · ↶ Bản đồ / Quay lại · ⚙ mở bảng này\n"
                + "• Ở menu game: cần = chọn mục, nút kiếm = OK\n"
                + "• Có hỗ trợ tay cầm Bluetooth và bàn phím (WASD, J, K, Q, E)"));

        Button close = btn("▶  TIẾP TỤC CHƠI", this::close);
        close.setTextSize(16);
        close.setBackground(round(ACCENT, 12));
        close.setTextColor(0xFF1A1A1A);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, px(52));
        cl.topMargin = px(18);
        root.addView(close, cl);

        dlg.setContentView(sv);
        dlg.setOnDismissListener(d -> {
            Cheat.save();
            Cheat.paused = false;
            onClosed.run();
        });
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(round(BG, 18));
            w.setLayout(Math.min(act.getResources().getDisplayMetrics().widthPixels - px(16), px(560)),
                    (int) (act.getResources().getDisplayMetrics().heightPixels * 0.86f));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.55f);
        }
        dlg.show();
    }

    void close() { if (dlg != null) dlg.dismiss(); }

    private void refreshStats() {
        try {
            stats.setText(String.format(java.util.Locale.ROOT,
                    "💰 Tiền: %,d $\n❤ Máu: %d / %d    💧 Mana: %d / %d\n⚔ Công: %d    ⭐ Cấp: %d",
                    Cheat.money(), Cheat.hp(), Cheat.hpMax(), Cheat.mp(), Cheat.mpMax(), Cheat.attack(), Cheat.level()));
        } catch (Throwable t) {
            stats.setText("Chưa vào game");
        }
    }

    // ================= dựng giao diện =================
    interface IntSet { void set(int v); }
    interface IntGet { int get(); }
    interface BoolSet { void set(boolean v); }

    private void section(LinearLayout root, String t) {
        TextView tv = new TextView(act);
        tv.setText(t);
        tv.setTextColor(ACCENT);
        tv.setTextSize(13);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = px(18);
        lp.bottomMargin = px(4);
        root.addView(tv, lp);
    }

    private TextView small(String t) {
        TextView tv = new TextView(act);
        tv.setText(t);
        tv.setTextColor(SUB);
        tv.setTextSize(12);
        tv.setPadding(0, px(4), 0, px(2));
        return tv;
    }

    private LinearLayout col() {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setPadding(0, px(3), 0, px(3));
        return l;
    }

    private Button btn(String t, Runnable r) {
        Button b = new Button(act);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(TXT);
        b.setTextSize(13);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(px(6), px(8), px(6), px(8));
        b.setBackground(round(CARD, 10));
        b.setOnClickListener(v -> {
            try { r.run(); } catch (Throwable e) { toast("Lỗi: " + e.getMessage()); }
            refreshStats();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(px(3), 0, px(3), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private void choice(LinearLayout root, String label, String[] names, int[] vals, int cur, IntSet set) {
        TextView tv = new TextView(act);
        tv.setText(label);
        tv.setTextColor(TXT);
        tv.setTextSize(14);
        tv.setPadding(0, px(6), 0, px(2));
        root.addView(tv);
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = row();
        hs.addView(r);
        ArrayList<Button> bs = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            final int v = vals[i];
            Button b = new Button(act);
            b.setText(names[i]);
            b.setAllCaps(false);
            b.setTextSize(13);
            b.setMinWidth(px(52));
            b.setMinimumWidth(px(52));
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setPadding(px(10), px(7), px(10), px(7));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 0, px(6), 0);
            r.addView(b, lp);
            bs.add(b);
            b.setOnClickListener(x -> {
                set.set(v);
                for (int j = 0; j < bs.size(); j++) style(bs.get(j), vals[j] == v);
                Cheat.save();
            });
        }
        for (int i = 0; i < vals.length; i++) style(bs.get(i), vals[i] == cur);
        root.addView(hs);
    }

    private void style(Button b, boolean on) {
        b.setBackground(round(on ? ACCENT : CARD, 18));
        b.setTextColor(on ? 0xFF1A1A1A : TXT);
    }

    private void toggle(LinearLayout root, String label, boolean cur, BoolSet set) {
        Switch s = new Switch(act);
        s.setText(label);
        s.setTextColor(TXT);
        s.setTextSize(14);
        s.setChecked(cur);
        s.setPadding(0, px(8), 0, px(8));
        s.setOnCheckedChangeListener((v, on) -> { set.set(on); Cheat.save(); refreshStats(); });
        root.addView(s, new LinearLayout.LayoutParams(-1, -2));
    }

    private void numberRow(LinearLayout root, String label, IntGet get, IntSet set) {
        LinearLayout r = row();
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView tv = new TextView(act);
        tv.setText(label);
        tv.setTextColor(TXT);
        tv.setTextSize(14);
        r.addView(tv, new LinearLayout.LayoutParams(0, -2, 1.1f));
        EditText e = new EditText(act);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        int v0 = 0;
        try { v0 = get.get(); } catch (Throwable ignored) { }
        e.setText(String.valueOf(v0));
        e.setTextColor(TXT);
        e.setTextSize(14);
        e.setSelectAllOnFocus(true);
        e.setBackground(round(0xFF0F131A, 8));
        e.setPadding(px(8), px(6), px(8), px(6));
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(0, -2, 1.2f);
        el.setMargins(px(4), 0, px(4), 0);
        r.addView(e, el);
        Button b = btn("Đặt", () -> {
            String t = e.getText().toString().trim();
            if (t.isEmpty()) return;
            long v = Long.parseLong(t.length() > 10 ? t.substring(0, 10) : t);
            set.set((int) Math.min(v, 99_999_999L));
            toast(label + ": " + v);
        });
        r.addView(b, new LinearLayout.LayoutParams(0, -2, 0.6f));
        root.addView(r);
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(px(radiusDp));
        return g;
    }

    private void toast(String s) { Toast.makeText(act, s, Toast.LENGTH_SHORT).show(); }

    private int px(float d) { return Math.round(d * dp); }
}
