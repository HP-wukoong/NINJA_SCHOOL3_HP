package vn.hp.ns3;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.SparseArray;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;

import java.util.ArrayList;

import vn.hp.ns3.core.EventLoop;

/** Màn hình game + tay cầm cảm ứng đa điểm. */
final class GameView extends View {
    interface Listener { void onOpenMenu(); }

    static final int K_UP = -1, K_DOWN = -2, K_LEFT = -3, K_RIGHT = -4, K_FIRE = -5, K_SL = -6, K_SR = -7;

    private final Bitmap screen = Bitmap.createBitmap(EventLoop.W, EventLoop.H, Bitmap.Config.ARGB_8888);
    private final int[] pending = new int[EventLoop.W * EventLoop.H];
    private boolean hasPending;
    private final Rect src = new Rect(0, 0, EventLoop.W, EventLoop.H);
    private final RectF gameRect = new RectF();
    private final Paint bmpPaint = new Paint();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Listener listener;

    // ---- tùy chọn ----
    boolean smooth;
    float alpha = 0.55f;
    boolean showKeypad = true;
    boolean vibrate = true;

    // ---- bố cục ----
    private float dpadX, dpadY, dpadR;
    private final ArrayList<Btn> buttons = new ArrayList<>();
    private int insetTop, insetBottom, insetLeft, insetRight;

    // ---- trạng thái chạm ----
    private final SparseArray<int[]> pointerKeys = new SparseArray<>();
    private final SparseArray<Btn> pointerBtn = new SparseArray<>();
    private final int[] keyCount = new int[128];
    private int gamePointer = -1;

    static final class Btn {
        final String label;
        final int key; // 0 = nút đặc biệt
        final int special; // 1 = menu HP, 2 = bật/tắt bàn phím số
        final RectF r = new RectF();
        final boolean round;
        boolean down;
        Btn(String label, int key, int special, boolean round) {
            this.label = label; this.key = key; this.special = special; this.round = round;
        }
    }

    GameView(Context c, Listener l) {
        super(c);
        listener = l;
        setFocusable(true);
        setFocusableInTouchMode(true);
        stroke.setStyle(Paint.Style.STROKE);
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(Color.WHITE);
        text.setFakeBoldText(true);
        setBackgroundColor(0xFF0B0D12);
    }

    // ================= khung hình =================
    void submit(int[] frame, int w, int h) {
        synchronized (pending) {
            System.arraycopy(frame, 0, pending, 0, pending.length);
            hasPending = true;
        }
        postInvalidateOnAnimation();
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets in) {
        int t = in.getSystemWindowInsetTop(), b = in.getSystemWindowInsetBottom();
        int l = in.getSystemWindowInsetLeft(), r = in.getSystemWindowInsetRight();
        if (android.os.Build.VERSION.SDK_INT >= 28 && in.getDisplayCutout() != null) {
            t = Math.max(t, in.getDisplayCutout().getSafeInsetTop());
            l = Math.max(l, in.getDisplayCutout().getSafeInsetLeft());
            r = Math.max(r, in.getDisplayCutout().getSafeInsetRight());
        }
        insetTop = t; insetBottom = b; insetLeft = l; insetRight = r;
        layoutControls(getWidth(), getHeight());
        return in;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        layoutControls(w, h);
    }

    void relayout() {
        layoutControls(getWidth(), getHeight());
        invalidate();
    }

    private void layoutControls(int w, int h) {
        if (w == 0 || h == 0) return;
        buttons.clear();
        float dp = getResources().getDisplayMetrics().density;
        boolean portrait = h >= w;
        if (portrait) {
            float availH = h - insetTop - insetBottom;
            float s = Math.min(w / 240f, availH * 0.56f / 320f);
            float gw = 240 * s, gh = 320 * s;
            float left = (w - gw) / 2f, top = insetTop + 4 * dp;
            gameRect.set(left, top, left + gw, top + gh);

            float ctop = gameRect.bottom + 6 * dp, cbot = h - insetBottom - 8 * dp;
            float ch = cbot - ctop;
            // hàng phím mềm + nút HP
            float rowH = Math.min(44 * dp, ch * 0.11f);
            float bw = (w - 16 * dp) / 5f;
            addBtn("Menu", K_SL, 0, 8 * dp, ctop, bw, rowH);
            addBtn("★ HP", 42, 0, 8 * dp + bw, ctop, bw, rowH);
            addBtn("⚙ HP", 0, 1, 8 * dp + bw * 2, ctop, bw, rowH);
            addBtn("# MP", 35, 0, 8 * dp + bw * 3, ctop, bw, rowH);
            addBtn("Phải", K_SR, 0, 8 * dp + bw * 4, ctop, bw, rowH);
            float y = ctop + rowH + 6 * dp;
            if (showKeypad) {
                String[] k = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "*", "#"};
                int[] kc = {49, 50, 51, 52, 53, 54, 55, 56, 57, 48, 42, 35};
                float kw = (w - 16 * dp) / 6f, kh = Math.min(38 * dp, ch * 0.09f);
                for (int i = 0; i < 12; i++) {
                    addBtn(k[i], kc[i], 0, 8 * dp + (i % 6) * kw, y + (i / 6) * kh, kw, kh);
                }
                y += kh * 2 + 6 * dp;
            } else {
                addBtn("123", 0, 2, w - 8 * dp - bw, y, bw, rowH * 0.8f);
                y += rowH * 0.8f + 6 * dp;
            }
            float rest = cbot - y;
            dpadR = Math.min(w * 0.22f, rest * 0.46f);
            dpadX = 14 * dp + dpadR;
            dpadY = y + rest / 2f;
            float br = Math.min(w * 0.11f, rest * 0.25f);
            float fx = w - 18 * dp - br, fy = dpadY + br * 0.45f;
            addRound("Đánh", K_FIRE, 0, fx, fy, br * 1.15f);
            addRound("Nhảy", K_UP, 0, fx - br * 2.3f, fy + br * 0.35f, br * 0.9f);
            if (showKeypad) addRound("Ẩn số", 0, 2, fx - br * 0.6f, fy - br * 2.2f, br * 0.6f);
            else addRound("5", 53, 0, fx - br * 0.6f, fy - br * 2.2f, br * 0.6f);
        } else {
            float availH = h - insetTop - insetBottom;
            float s = availH / 320f;
            float gw = 240 * s, gh = 320 * s;
            float left = (w - gw) / 2f, top = insetTop;
            gameRect.set(left, top, left + gw, top + gh);
            float sideL = insetLeft + 6 * dp, sideW = gameRect.left - sideL - 6 * dp;
            float sideR = gameRect.right + 6 * dp, sideRW = w - insetRight - 6 * dp - sideR;
            float bh = Math.min(42 * dp, h * 0.1f);
            addBtn("Menu", K_SL, 0, sideL, insetTop + 6 * dp, sideW / 2f, bh);
            addBtn("★ HP", 42, 0, sideL + sideW / 2f, insetTop + 6 * dp, sideW / 2f, bh);
            addBtn("# MP", 35, 0, sideR, insetTop + 6 * dp, sideRW / 2f, bh);
            addBtn("Phải", K_SR, 0, sideR + sideRW / 2f, insetTop + 6 * dp, sideRW / 2f, bh);
            addBtn("⚙ HP", 0, 1, sideR + sideRW / 2f, insetTop + 12 * dp + bh, sideRW / 2f, bh);
            addBtn(showKeypad ? "Ẩn số" : "123", 0, 2, sideR, insetTop + 12 * dp + bh, sideRW / 2f, bh);
            if (showKeypad) {
                String[] k = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
                int[] kc = {49, 50, 51, 52, 53, 54, 55, 56, 57, 42, 48, 35};
                float kw = sideW / 3f, kh = Math.min(34 * dp, h * 0.08f);
                float ky = insetTop + 12 * dp + bh;
                for (int i = 0; i < 12; i++) addBtn(k[i], kc[i], 0, sideL + (i % 3) * kw, ky + (i / 3) * kh, kw, kh);
            }
            dpadR = Math.min(sideW * 0.42f, h * 0.22f);
            dpadX = sideL + sideW / 2f;
            dpadY = h - insetBottom - 12 * dp - dpadR;
            float br = Math.min(sideRW * 0.2f, h * 0.11f);
            float fx = sideR + sideRW - br * 1.3f, fy = h - insetBottom - 14 * dp - br * 1.6f;
            addRound("Đánh", K_FIRE, 0, fx, fy, br * 1.15f);
            addRound("Nhảy", K_UP, 0, fx - br * 2.4f, fy + br * 0.5f, br * 0.9f);
            addRound("5", 53, 0, fx - br * 1.2f, fy - br * 2.1f, br * 0.6f);
        }
    }

    private Btn addBtn(String l, int key, int special, float x, float y, float w, float h) {
        float dp = getResources().getDisplayMetrics().density;
        Btn b = new Btn(l, key, special, false);
        b.r.set(x + 2 * dp, y + 2 * dp, x + w - 2 * dp, y + h - 2 * dp);
        buttons.add(b);
        return b;
    }

    private Btn addRound(String l, int key, int special, float cx, float cy, float r) {
        Btn b = new Btn(l, key, special, true);
        b.r.set(cx - r, cy - r, cx + r, cy + r);
        buttons.add(b);
        return b;
    }

    // ================= vẽ =================
    @Override
    protected void onDraw(Canvas c) {
        synchronized (pending) {
            if (hasPending) {
                screen.setPixels(pending, 0, EventLoop.W, 0, 0, EventLoop.W, EventLoop.H);
                hasPending = false;
            }
        }
        bmpPaint.setFilterBitmap(smooth);
        c.drawBitmap(screen, src, gameRect, bmpPaint);

        float dp = getResources().getDisplayMetrics().density;
        int a = (int) (alpha * 255);
        // D-pad
        fill.setColor(Color.argb((int) (a * 0.55f), 30, 36, 52));
        c.drawCircle(dpadX, dpadY, dpadR, fill);
        stroke.setStrokeWidth(2 * dp);
        stroke.setColor(Color.argb(a, 255, 196, 64));
        c.drawCircle(dpadX, dpadY, dpadR, stroke);
        drawArrow(c, 0, isDown(K_RIGHT), a);
        drawArrow(c, 1, isDown(K_UP), a);
        drawArrow(c, 2, isDown(K_LEFT), a);
        drawArrow(c, 3, isDown(K_DOWN), a);
        fill.setColor(Color.argb(a, 255, 196, 64));
        c.drawCircle(dpadX, dpadY, dpadR * 0.12f, fill);

        for (Btn b : buttons) {
            boolean dn = b.down || (b.key != 0 && isDown(b.key));
            if (b.special == 1) fill.setColor(dn ? Color.argb(a, 255, 120, 40) : Color.argb(a, 200, 60, 20));
            else if (b.key == K_FIRE) fill.setColor(dn ? Color.argb(a, 255, 90, 90) : Color.argb(a, 200, 40, 50));
            else if (b.key == K_UP && b.round) fill.setColor(dn ? Color.argb(a, 90, 180, 255) : Color.argb(a, 40, 110, 210));
            else fill.setColor(dn ? Color.argb(a, 120, 130, 150) : Color.argb((int) (a * 0.8f), 40, 46, 62));
            stroke.setColor(Color.argb(a, 255, 255, 255));
            stroke.setStrokeWidth(1.2f * dp);
            if (b.round) {
                c.drawCircle(b.r.centerX(), b.r.centerY(), b.r.width() / 2f, fill);
                c.drawCircle(b.r.centerX(), b.r.centerY(), b.r.width() / 2f, stroke);
            } else {
                c.drawRoundRect(b.r, 8 * dp, 8 * dp, fill);
                c.drawRoundRect(b.r, 8 * dp, 8 * dp, stroke);
            }
            text.setTextSize(Math.min(b.r.height() * 0.42f, 18 * dp));
            text.setColor(Color.argb(Math.min(255, a + 90), 255, 255, 255));
            c.drawText(b.label, b.r.centerX(), b.r.centerY() + text.getTextSize() * 0.36f, text);
        }
    }

    private void drawArrow(Canvas c, int dir, boolean down, int a) {
        double ang = Math.toRadians(-dir * 90);
        float d = dpadR * 0.62f, s = dpadR * 0.2f;
        float cx = dpadX + (float) Math.cos(ang) * d, cy = dpadY + (float) Math.sin(ang) * d;
        fill.setColor(down ? Color.argb(255, 255, 210, 90) : Color.argb(a, 230, 230, 240));
        android.graphics.Path p = new android.graphics.Path();
        p.moveTo(cx + (float) Math.cos(ang) * s, cy + (float) Math.sin(ang) * s);
        p.lineTo(cx + (float) Math.cos(ang + 2.4) * s, cy + (float) Math.sin(ang + 2.4) * s);
        p.lineTo(cx + (float) Math.cos(ang - 2.4) * s, cy + (float) Math.sin(ang - 2.4) * s);
        p.close();
        c.drawPath(p, fill);
    }

    private boolean isDown(int key) {
        int i = idx(key);
        return i >= 0 && keyCount[i] > 0;
    }

    private static int idx(int key) {
        if (key < 0 && key >= -10) return -key;          // 1..10
        if (key >= 35 && key <= 57) return 20 + key - 35; // 20..42
        return -1;
    }

    // ================= phím =================
    private void press(int key) {
        int i = idx(key);
        if (i < 0) return;
        if (keyCount[i]++ == 0) {
            EventLoop.get().keyDown(key);
            if (vibrate) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
    }

    private void release(int key) {
        int i = idx(key);
        if (i < 0 || keyCount[i] == 0) return;
        if (--keyCount[i] == 0) EventLoop.get().keyUp(key);
    }

    void releaseAll() {
        for (int i = 0; i < pointerKeys.size(); i++) for (int k : pointerKeys.valueAt(i)) release(k);
        pointerKeys.clear();
        for (int i = 0; i < pointerBtn.size(); i++) {
            Btn b = pointerBtn.valueAt(i);
            b.down = false;
            if (b.key != 0) release(b.key);
        }
        pointerBtn.clear();
        invalidate();
    }

    private int[] dpadKeys(float x, float y) {
        float dx = x - dpadX, dy = y - dpadY;
        float dist = (float) Math.hypot(dx, dy);
        if (dist < dpadR * 0.18f) return new int[0];
        double ang = Math.toDegrees(Math.atan2(-dy, dx));
        if (ang < 0) ang += 360;
        int sector = (int) (((ang + 22.5) % 360) / 45);
        switch (sector) {
            case 0: return new int[]{K_RIGHT};
            case 1: return new int[]{K_UP, K_RIGHT};
            case 2: return new int[]{K_UP};
            case 3: return new int[]{K_UP, K_LEFT};
            case 4: return new int[]{K_LEFT};
            case 5: return new int[]{K_DOWN, K_LEFT};
            case 6: return new int[]{K_DOWN};
            default: return new int[]{K_DOWN, K_RIGHT};
        }
    }

    private boolean inDpad(float x, float y) {
        return Math.hypot(x - dpadX, y - dpadY) <= dpadR * 1.35f;
    }

    private Btn hit(float x, float y) {
        float slop = 4 * getResources().getDisplayMetrics().density;
        for (Btn b : buttons) {
            if (b.round) {
                if (Math.hypot(x - b.r.centerX(), y - b.r.centerY()) <= b.r.width() / 2f + slop) return b;
            } else if (x >= b.r.left - slop && x <= b.r.right + slop && y >= b.r.top - slop && y <= b.r.bottom + slop) {
                return b;
            }
        }
        return null;
    }

    private void setDpad(int pid, int[] keys) {
        int[] old = pointerKeys.get(pid);
        if (old != null) {
            for (int k : keys) if (!contains(old, k)) press(k);
            for (int k : old) if (!contains(keys, k)) release(k);
        } else {
            for (int k : keys) press(k);
        }
        pointerKeys.put(pid, keys);
    }

    private static boolean contains(int[] a, int v) {
        for (int x : a) if (x == v) return true;
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        int ai = e.getActionIndex();
        switch (act) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int pid = e.getPointerId(ai);
                float x = e.getX(ai), y = e.getY(ai);
                Btn b = hit(x, y);
                if (b != null) {
                    b.down = true;
                    pointerBtn.put(pid, b);
                    if (b.key != 0) press(b.key);
                    else if (b.special == 1) { if (vibrate) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); }
                } else if (inDpad(x, y)) {
                    setDpad(pid, dpadKeys(x, y));
                } else if (gameRect.contains(x, y) && gamePointer < 0) {
                    gamePointer = pid;
                    EventLoop.get().pointer(0, gx(x), gy(y));
                }
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getPointerCount(); i++) {
                    int pid = e.getPointerId(i);
                    float x = e.getX(i), y = e.getY(i);
                    if (pointerKeys.get(pid) != null) {
                        setDpad(pid, dpadKeys(x, y));
                    } else if (pid == gamePointer) {
                        EventLoop.get().pointer(1, gx(x), gy(y));
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL: {
                int pid = e.getPointerId(ai);
                endPointer(pid, e.getX(ai), e.getY(ai), act == MotionEvent.ACTION_CANCEL);
                if (act != MotionEvent.ACTION_POINTER_UP) {
                    // chốt an toàn: nhả hết
                    for (int i = pointerKeys.size() - 1; i >= 0; i--) endPointer(pointerKeys.keyAt(i), 0, 0, true);
                    for (int i = pointerBtn.size() - 1; i >= 0; i--) endPointer(pointerBtn.keyAt(i), 0, 0, true);
                }
                break;
            }
        }
        invalidate();
        return true;
    }

    private void endPointer(int pid, float x, float y, boolean cancel) {
        int[] keys = pointerKeys.get(pid);
        if (keys != null) {
            for (int k : keys) release(k);
            pointerKeys.remove(pid);
        }
        Btn b = pointerBtn.get(pid);
        if (b != null) {
            b.down = false;
            pointerBtn.remove(pid);
            if (b.key != 0) release(b.key);
            else if (!cancel && b.special == 1) listener.onOpenMenu();
            else if (!cancel && b.special == 2) { showKeypad = !showKeypad; relayout(); }
        }
        if (pid == gamePointer) {
            gamePointer = -1;
            EventLoop.get().pointer(2, gx(x), gy(y));
        }
    }

    private int gx(float x) { return Math.max(0, Math.min(EventLoop.W - 1, (int) ((x - gameRect.left) * EventLoop.W / gameRect.width()))); }
    private int gy(float y) { return Math.max(0, Math.min(EventLoop.H - 1, (int) ((y - gameRect.top) * EventLoop.H / gameRect.height()))); }

    // ================= bàn phím/tay cầm vật lý =================
    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        int k = map(code);
        if (k == 0) return super.onKeyDown(code, e);
        if (e.getRepeatCount() == 0) press(k);
        return true;
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent e) {
        int k = map(code);
        if (k == 0) return super.onKeyUp(code, e);
        release(k);
        return true;
    }

    private static int map(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_W: return K_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_S: return K_DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_A: return K_LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_D: return K_RIGHT;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_J: return K_FIRE;
            case KeyEvent.KEYCODE_BUTTON_B: case KeyEvent.KEYCODE_K: case KeyEvent.KEYCODE_SPACE: return K_UP;
            case KeyEvent.KEYCODE_BUTTON_START: case KeyEvent.KEYCODE_Q: return K_SL;
            case KeyEvent.KEYCODE_BUTTON_SELECT: case KeyEvent.KEYCODE_E: return K_SR;
            case KeyEvent.KEYCODE_STAR: return 42;
            case KeyEvent.KEYCODE_POUND: return 35;
        }
        if (code >= KeyEvent.KEYCODE_0 && code <= KeyEvent.KEYCODE_9) return 48 + code - KeyEvent.KEYCODE_0;
        return 0;
    }
}
