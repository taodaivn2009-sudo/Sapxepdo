# BTW Inventory Profiles (`btwipn`)

Mod **thuần Client-Side** cho **Minecraft 1.6.4 (Legacy Fabric)** tương thích hoàn toàn với **Better Than Wolves Community Edition (BTW CE) 3.1.1**, mang các tính năng sắp xếp túi đồ, gom stack, chuyển đồ nhanh và khóa ô an toàn (lấy cảm hứng từ *Inventory Profiles Next*) lên BTW mà **không gây desync** và **không cần cài phía Server**.

---

## 1. Yêu cầu phiên bản

- **Minecraft:** `1.6.4`
- **Mod Loader:** Legacy Fabric Loader `>= 0.14.19` (khuyến nghị `0.18.4`)
- **Mod nền tảng:** Better Than Wolves CE `3.1.1`
- **Java Runtime:** Java `17`
- **Môi trường:** Thuần Client-Side (`"environment": "client"`) — hoạt động ổn định cả ở **Singleplayer** lẫn khi vào **Dedicated Server chạy BTW CE 3.1.1 không cài mod này**.

---

## 2. Tính năng cốt lõi & Bảo vệ an toàn

1. **Hàng đợi thao tác an toàn (`ClickActionQueue`):**
   - 100% thao tác đều đi qua `PlayerControllerMP.windowClick(...)` để Server xác thực như thao tác thật, tuyệt đối không sửa trực tiếp mảng `ItemStack[]`.
   - Giãn cách theo client tick (mặc định **2 thao tác/tick**, tùy chỉnh `1–10` trong config).
   - Tự động **HỦY ngay lập tức** nếu đóng GUI, `windowId` thay đổi, mất kết nối, đang cầm đồ trên con trỏ chuột khi bắt đầu, hoặc trạng thái ô bị thay đổi bất ngờ (ví dụ Hopper hút đồ hoặc người khác mở rương cùng lúc).
   - Hỗ trợ sắp xếp an toàn kể cả khi rương/túi **đầy 100% (0 ô trống)** bằng thuật toán hoán vị theo chu trình sử dụng ô con trỏ làm bộ nhớ tạm.
2. **Gom stack & Sắp xếp chuẩn BTW CE 3.1.1:**
   - Gom các stack chưa đầy trước khi sắp xếp, đối chiếu nghiêm ngặt `itemID`, `itemDamage` (metadata) và `stackTagCompound` (NBT).
   - Tuân thủ tuyệt đối `ItemStack.getMaxStackSize()` của BTW (hỗ trợ giới hạn stack 1, 8, 16, 64...).
   - **Túi đồ cá nhân:** chỉ sắp xếp 27 ô túi chính, không bao giờ động vào 9 ô Hotbar, 4 ô Giáp hoặc 4 ô Crafting 2x2.
   - Hỗ trợ 3 kiểu sắp xếp: **ID vật phẩm** (mặc định), **Tên A-Z**, **Số lượng giảm dần**.
3. **Chuyển đồ nhanh (Shift-Click `mode = 1`):**
   - **Chuyển đồ trùng khớp (Move Matching):** đẩy vật phẩm chưa bị khóa từ túi chính sang kho nếu kho đã có sẵn loại tương ứng.
   - **Chuyển tất cả vào kho (Move All In):** đẩy toàn bộ vật phẩm chưa bị khóa từ túi chính (trừ hotbar) vào kho.
   - **Lấy tất cả về túi (Move All Out):** kéo toàn bộ vật phẩm từ các ô lưu trữ của kho về túi.
4. **Khóa ô đồ (Locked Slots):**
   - Mọi thao tác Sắp xếp, Move Matching và Move All đều bỏ qua hoàn toàn các ô đã khóa.
   - Hiển thị khung viền vàng + biểu tượng ổ khóa nhỏ ở góc trên-trái ô (không che số lượng stack).
   - Tự động lưu vào file cấu hình cục bộ và nạp lại mỗi lần mở game.
5. **Whitelist Container nghiêm ngặt (đã kiểm chứng từ bytecode BTW CE 3.1.1):**
   - **Được phép:** Túi đồ người chơi (`ContainerPlayer` / `PlayerContainer`), Rương đơn/đôi/Ender Chest/Chest Minecart (`ContainerChest`), **Hamper** (`HamperContainer`), **Hopper của BTW** (`HopperContainer` — chỉ 9 ô chứa `0..8`, tự động bỏ qua ô lọc `SlotHopperFilter`), Vanilla Hopper (`ContainerHopper`).
   - **Bị chặn hoàn toàn để tránh kẹt đồ:** Cauldron & Crucible (`CookingVesselContainer`), Block Dispenser, Pulley, Soulforge, Workbench, Infernal Enchanter, Furnace/Brick Oven, Dispenser, Brewing Stand, Anvil/Repair, Creative Inventory...
   - Xem chi tiết phân tích kỹ thuật tại [`DOCS_COMPAT.md`](./DOCS_COMPAT.md).

---

## 3. Hướng dẫn nút bấm & phím tắt trong GUI

Các nút bấm nhỏ gọn được đặt tự động theo tọa độ tương đối trong tiêu đề GUI (tương thích hoàn toàn với giao diện BTW và EMI):

- **Hàng túi đồ người chơi (luôn hiển thị ở túi đồ & kho được hỗ trợ):**
  - **Nút Sắp xếp túi đồ (`≡`):** Click trái để gom stack & sắp xếp 27 ô túi chính (bỏ qua ô khóa). **Click phải** để đổi nhanh kiểu sắp xếp (`ID vật phẩm` → `Tên A-Z` → `Số lượng giảm dần`).
  - **Nút Chế độ khóa ô (biểu tượng ổ khóa):** Click để bật/tắt chế độ chọn khóa trực tiếp bằng chuột trái lên các ô túi chính.
- **Hàng kho chứa (chỉ hiển thị khi mở Rương / Hamper / Hopper, tự động ẩn ở túi cá nhân):**
  - **Nút Sắp xếp rương/kho (`≡`):** Click trái để gom stack & sắp xếp kho. **Click phải** để đổi kiểu sắp xếp.
  - **Nút Chuyển đồ trùng khớp (`↑_`):** Chuyển vật phẩm trùng loại từ túi vào kho.
  - **Nút Chuyển hết vào kho (`⇑`):** Chuyển toàn bộ túi chính (chưa khóa) vào kho.
  - **Nút Lấy hết về túi (`⇓`):** Lấy toàn bộ vật phẩm lưu trữ từ kho về túi.
- **Phím tắt khóa nhanh ô đồ:**
  - Giữ **`Alt + Click trái`** trực tiếp lên bất kỳ ô nào trong 27 ô túi chính để khóa/mở khóa ngay lập tức mà không cần bật chế độ khóa.

---

## 4. File cấu hình

Mod tự động tạo và lưu cấu hình tại:

```text
<thư_mục_game>/config/btwipn.properties
```

Ví dụ nội dung:

```properties
# Tốc độ thực thi lệnh windowClick (1..10, mặc định 2 an toàn cho server ping cao)
clicksPerTick=2
# Chế độ sắp xếp: ID | NAME | COUNT
sortMode=ID
# Danh sách chỉ số ô InventoryPlayer bị khóa (9..35)
lockedSlots=9,10,17
```

---

## 5. Cách cài đặt & Tải file `.jar`

### Tải từ GitHub Actions (mỗi lần push code)
1. Mở tab **Actions** trên repository GitHub.
2. Chọn lần chạy mới nhất của workflow **Build BTW Inventory Profiles** có dấu tích xanh.
3. Kéo xuống mục **Artifacts** và tải `btw-inventory-profiles-jar`.
4. Giải nén lấy file `btw-inventory-profiles-<version>+BTW-3.1.1.jar` và thả vào thư mục `mods/` của instance Minecraft 1.6.4 (Legacy Fabric + BTW CE 3.1.1).

### Tải từ GitHub Releases (bản phát hành theo tag `v*`)
1. Mở mục **Releases** bên phải trang repository.
2. Tải trực tiếp file `btw-inventory-profiles-<version>+BTW-3.1.1.jar` đính kèm trong bản phát hành mới nhất.
3. Chép vào thư mục `mods/` phía Client và khởi động game bằng Java 17.

### Tự biên dịch từ mã nguồn
Yêu cầu cài sẵn **JDK 17**, `zip` và `unzip`:

```bash
chmod +x install.sh gradlew
./install.sh
./gradlew build
```

File `.jar` đã remap sẵn sàng sử dụng sẽ nằm tại `build/libs/btw-inventory-profiles-1.0.0+BTW-3.1.1.jar` (không dùng file `-sources.jar`).
