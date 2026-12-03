import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

import javax.imageio.ImageIO;

import vn.hp.ns3.core.Cheat;
import vn.hp.ns3.core.EventLoop;
import vn.hp.ns3.core.Launcher;
import vn.hp.ns3.core.Platform;

/**
 * Chạy game trên máy tính không màn hình để kiểm thử lớp giả lập.
 * java DesktopRun <thư_mục_tài_nguyên> <thư_mục_ảnh_ra> "<kịch bản>"
 * Kịch bản: các lệnh cách nhau dấu ;  ví dụ  "w3000;k-5;w500;shot menu;h-4:2000"
 *   wN = chờ N ms, kC = bấm nhả phím C, hC:N = giữ phím C N ms, shot tên = chụp màn
 */
public class DesktopRun extends Platform {
    final File res, out, data;
    volatile int[] last;

    DesktopRun(File res, File out) {
        this.res = res;
        this.out = out;
        this.data = new File(out, "data");
        data.mkdirs();
    }

    public InputStream openResource(String p) {
        if (p.startsWith("/")) p = p.substring(1);
        File f = new File(res, p);
        try { return f.isFile() ? new FileInputStream(f) : null; } catch (Exception e) { return null; }
    }

    public int[] decodeImage(byte[] d, int off, int len, int[] wh) {
        try {
            BufferedImage im = ImageIO.read(new ByteArrayInputStream(d, off, len));
            wh[0] = im.getWidth(); wh[1] = im.getHeight();
            return im.getRGB(0, 0, wh[0], wh[1], null, 0, wh[0]);
        } catch (Exception e) { return null; }
    }

    java.awt.Font font(int style, int size) {
        int px = size == 8 ? 11 : size == 16 ? 16 : 13;
        return new java.awt.Font("SansSerif", (style & 1) != 0 ? java.awt.Font.BOLD : java.awt.Font.PLAIN, px);
    }

    FontMetrics fm(int style, int size) {
        Graphics2D g = new BufferedImage(1, 1, 2).createGraphics();
        return g.getFontMetrics(font(style, size));
    }

    public int fontHeight(int st, int sz) { return fm(st, sz).getHeight(); }
    public int fontBaseline(int st, int sz) { return fm(st, sz).getAscent(); }
    public int stringWidth(String s, int st, int sz) { return fm(st, sz).stringWidth(s); }

    public int[] renderText(String s, int st, int sz, int color, int[] wh) {
        FontMetrics m = fm(st, sz);
        int w = Math.max(1, m.stringWidth(s)), h = m.getHeight();
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(font(st, sz));
        g.setColor(new Color(color));
        g.drawString(s, 0, m.getAscent());
        wh[0] = w; wh[1] = h;
        return im.getRGB(0, 0, w, h, null, 0, w);
    }

    public File dataDir() { return data; }
    public Audio createAudio(byte[] d, String t) { return null; }
    public void present(int[] f, int w, int h) { last = f.clone(); }
    public void exit() { System.out.println("EXIT"); System.exit(0); }

    void shot(String name) throws Exception {
        int[] f = last;
        if (f == null) { System.out.println("chưa có khung hình"); return; }
        BufferedImage im = new BufferedImage(EventLoop.W, EventLoop.H, BufferedImage.TYPE_INT_RGB);
        im.setRGB(0, 0, EventLoop.W, EventLoop.H, f, 0, EventLoop.W);
        ImageIO.write(im, "png", new File(out, name + ".png"));
        System.out.println("shot " + name);
    }

    public static void main(String[] a) throws Exception {
        DesktopRun p = new DesktopRun(new File(a[0]), new File(a[1]));
        if (a.length > 3) {
            for (String kv : a[3].split(",")) {
                String[] s = kv.split("=");
                Cheat.class.getField(s[0]).set(null, s[1].equals("true") ? (Object) true :
                        s[1].equals("false") ? (Object) false : (Object) Integer.parseInt(s[1]));
            }
        }
        String res = System.getProperty("res");
        if (res != null) { String[] r = res.split("x"); EventLoop.configure(Integer.parseInt(r[0]), Integer.parseInt(r[1])); }
        Launcher.start(p);
        EventLoop ev = EventLoop.get();
        for (String cmd : a[2].split(";")) {
            cmd = cmd.trim();
            if (cmd.isEmpty()) continue;
            if (cmd.startsWith("w")) Thread.sleep(Long.parseLong(cmd.substring(1)));
            else if (cmd.startsWith("k")) {
                int k = Integer.parseInt(cmd.substring(1));
                ev.keyDown(k); Thread.sleep(120); ev.keyUp(k); Thread.sleep(150);
            } else if (cmd.startsWith("h")) {
                String[] s = cmd.substring(1).split(":");
                int k = Integer.parseInt(s[0]);
                ev.keyDown(k); Thread.sleep(Long.parseLong(s[1])); ev.keyUp(k);
            } else if (cmd.startsWith("shot ")) p.shot(cmd.substring(5));
            else if (cmd.startsWith("print ")) {
                for (String f : cmd.substring(6).split(",")) {
                    String[] cf = f.split("\\.");
                    Object v = vn.hp.ns3.core.Game.get(cf[0], cf[1]);
                    if (v instanceof int[]) v = java.util.Arrays.toString((int[]) v);
                    if (v instanceof boolean[]) v = java.util.Arrays.toString((boolean[]) v);
                    System.out.println(f + " = " + v);
                }
            } else if (cmd.equals("testdrop")) {
                int x = vn.hp.ns3.core.Game.getInt("h", "ag"), y = vn.hp.ns3.core.Game.getInt("h", "ah");
                vn.hp.ns3.core.Hook.exp(5);
                vn.hp.ns3.core.Hook.money(x, y - 10, 0, -2, 30);
                vn.hp.ns3.core.Hook.exp(5);
                vn.hp.ns3.core.Hook.item(x, y - 10, 0, -2, 80, 1);
            } else if (cmd.startsWith("set ")) {
                String[] s = cmd.substring(4).split("=");
                String[] cf = s[0].split("\\.");
                vn.hp.ns3.core.Game.setInt(cf[0], cf[1], Integer.parseInt(s[1]));
            }
        }
        System.exit(0);
    }
}
