# Bảng biến & hàm của game gốc (đã giải mã)

Tên lớp/biến bị làm rối (a, b, h, q...). Đây là những gì đã xác định được.

## Lớp
| Lớp | Vai trò |
|---|---|
| `Midlet` | MIDlet chính, luồng tải màn (`run`), nhạc nền, font bitmap, RMS |
| `q` | Canvas chính: vòng lặp game, vẽ, phím, menu, cửa hàng, lưu/tải |
| `h` | Nhân vật người chơi |
| `a` | Quái vật (`a.c(int)` = quái chết → EXP + rơi đồ) |
| `i` | Boss / sự kiện (rơi 5 túi tiền) |
| `b` | Màn kích hoạt/dùng thử, gửi "SMS" mua đồ (`b.a(String,String,int)`) |
| `g` | Luồng mua đồ SMS: case 1–18 cộng đồ |
| `k` | Bản đồ (đọc file `m/*`) |

## Biến
| Biến | Ý nghĩa |
|---|---|
| `q.ae` | Tiền ($) |
| `q.B` | Trạng thái màn: 1 = đang chơi, 7 = thông báo, 10/11/13 = menu/tải |
| `q.bJ` | Thời gian 1 khung (ms), mặc định 40 |
| `q.br[]` | Bản đồ đã mở |
| `q.bl[0][0..5]` | Số bình HP nhỏ/vừa/to, MP nhỏ/vừa/to |
| `q.bl[1][..]`, `q.bl[2][..]` | Bùa, ngọc, thú hỗ trợ |
| `q.aW` | Cờ cần lưu; `q.a()` = lưu game |
| `q.af` + `q.ag/ah/ai/dj/dk/dm/dn` | Ô túi tiền đang rơi (mặc định 5 ô) |
| `q.Y` + `q.Z/aa/ab/cZ/da/db/dc/cY` | Ô bình đang rơi (mặc định 5 ô; `cY` 0 = HP, 1 = MP) |
| `h.ay` / `h.az` | Máu hiện tại / tối đa |
| `h.aA` / `h.aB` | Mana hiện tại / tối đa |
| `h.aw` | Sức công |
| `h.aM` / `h.aN` | Cấp / EXP |
| `h.af` | Vũ khí đang cầm |
| `b.a` | Đã kích hoạt bản đầy đủ (chặn lên cấp 27 nếu false) |

## Hàm
| Hàm | Ý nghĩa |
|---|---|
| `q.a(x,y,vx,vy,tiền)` | Tạo túi tiền rơi |
| `q.a(x,y,vx,vy,lượng,loại)` | Tạo bình rơi (`loại`=1 bị bỏ qua trong bản gốc) |
| `h.d(exp)` | Cộng EXP, tự lên cấp |
| `q.b(min,max)` | Số ngẫu nhiên |

## Rơi đồ gốc khi quái chết (`a.c`)
Dựa vào bộ đếm khung `q.aq % 20`: > 15 → bình HP (50% bị bỏ), = 15 → túi tiền lớn, còn lại → 2 túi tiền nhỏ.

## Mã bí mật gốc (bấm số rồi #)
`1984` học hết kỹ năng · `33538` HP/MP vô hạn · `33305` sát thương lớn · `1589` mở mọi bản đồ · `8463` xem thời gian chơi.
