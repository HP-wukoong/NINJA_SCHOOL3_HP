# Ninja School 3 · HP (offline cho Android)

Dựng lại game J2ME **Ninja School 3** (240×320) thành ứng dụng Android chạy offline, điều khiển cảm ứng, tối ưu cho **vivo X200 Pro mini**.

**Chủ sở hữu bản dựng:** Nguyễn Hồ Hoài Phúc (HP-wukoong)

## Tính năng

- Chạy **mã game gốc**, không cần giả lập ngoài: bản HP có lớp giả lập MIDP 2.0 riêng (`javax.microedition.*`) vẽ bằng phần mềm rồi phóng to lên màn hình.
- **Toàn màn hình ngang**: game được chạy ở độ phân giải rộng theo đúng tỉ lệ màn máy (vd 586×240 cho 2640×1080), thấy rộng hơn bản gốc, không viền đen.
- **Nút cảm ứng kiểu Ninja School Online**: cần di chuyển 8 hướng, nút kiếm (icon theo vũ khí đang cầm), đánh liên tục, nhảy, đổi vũ khí, bình HP/MP có số lượng, Menu/Quay lại, ⚙.
- **Chỉnh nút tự do**: kéo để đổi vị trí, 2 ngón hoặc thanh trượt để phóng to/thu nhỏ, độ mờ từng nút, gán 27 chức năng (đánh, combo lên/xuống + đánh, nhảy chéo, phím 0–9...), thêm/nhân bản/xóa nút, về mặc định. Lưu riêng cho ngang/dọc.
- Tầm nhìn Gần/Vừa/Xa, chế độ dọc, cần di chuyển nổi, tránh tai thỏ, giữ màn sáng, rung khi bấm.
- Hỗ trợ tay cầm Bluetooth / bàn phím (WASD, J đánh, K nhảy, Q/E phím mềm, 0–9).
- Nhạc nền MIDI gốc, chỉnh được âm lượng.
- Lưu game như bản gốc (tự lưu thêm khi app ra nền).

### Bảng ⚙ HP (bấm nút **⚙ HP** hoặc phím Back)

| Nhóm | Tùy chỉnh |
|---|---|
| Rơi đồ | Hệ số tiền ×1…×100 · số túi tiền 1…10 · tỉ lệ rơi bình HP/MP (Gốc/10…100%) · số bình mỗi lần · lượng hồi · rơi cả bình MP · hệ số EXP ×1…×20 |
| Nhân vật | Đặt tiền, máu tối đa, mana tối đa, sức công · hồi đầy · +EXP · bất tử · mana vô hạn · khóa tiền · mở bản đầy đủ (qua cấp 27) |
| Cửa hàng miễn phí | 18 món của cửa hàng SMS: bình HP/MP, 5 vũ khí (Fukiya, Hebi, Lôi thiên kiếm, Hàn băng kiếm, Hỏa long kiếm), bùa, ngọc, thú hỗ trợ |
| Khác | Mở khóa mọi bản đồ · lưu ngay · tốc độ game · độ rõ nút · làm mịn hình · hướng màn hình |

Game tự tạm dừng khi mở bảng. Thiết lập được nhớ cho lần sau.

## Cấu trúc

```
game_goc/NinjaSchool3_240x320.jar   JAR gốc
tools/patch_classes.py              vá bytecode: gắn hook rơi đồ/EXP, tăng số ô vật phẩm, đổi chữ thương hiệu
tools/brand.py                      vẽ logo "Hoài Phúc" thay logo WapTai
tools/prepare.sh                    chạy 2 bước trên -> app/libs/ns3-game.jar + app/src/main/assets/game
tools/desktop/DesktopRun.java       chạy game không màn hình trên máy tính để kiểm thử
app/src/main/java/javax/...         lớp giả lập MIDP (lcdui, rms, media, midlet, io)
app/src/main/java/vn/hp/ns3/core    Hook (điểm móc), Cheat (thông số), Game (đọc/ghi biến game)
app/src/main/java/vn/hp/ns3         Activity, GameView (màn + tay cầm), HPMenu (bảng HP)
docs/BIEN_GAME.md                   bảng biến/hàm của game gốc đã giải mã
```

## Build

Mỗi lần push lên `main`, GitHub Actions build APK và tạo Release `v1.0.<số lần build>`.
Ký bằng khóa cố định (secret `HP_KEYSTORE_B64`, `HP_KS_PASS`, `HP_KEY_ALIAS`) để cài đè bản cũ không mất dữ liệu.

Chạy tay trên máy có Android SDK: `bash tools/prepare.sh && gradle assembleRelease`.

> Game gốc thuộc TeaMobi. Bản này chỉ để chơi offline cá nhân.
