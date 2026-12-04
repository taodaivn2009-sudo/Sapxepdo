# BTW Inventory Profiles (`btwipn`)

Mod **thuần Client-Side** cho **Minecraft 1.6.4 (Legacy Fabric)** tương thích hoàn toàn với **Better Than Wolves Community Edition (BTW CE) 3.1.1**, mang các tính năng sắp xếp túi đồ, gom stack, chuyển đồ nhanh, khóa ô an toàn và **tự nạp đồ (Auto-Refill)** chuẩn 1.6.4/BTW mà **không gây desync** và **không cần cài phía Server**.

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
   - Mọi thao tác Sắp xếp, Move Matching, Move All và Tự nạp đồ (mặc định) đều bỏ qua hoàn toàn các ô đã khóa.
   - Hiển thị khung viền vàng + biểu tượng ổ khóa nhỏ ở góc trên-trái ô (không che số lượng stack).
   - Tự động lưu vào file cấu hình cục bộ và nạp lại mỗi lần mở game.
5. **Tự nạp đồ an toàn (Auto-Refill chuẩn 1.6.4 & BTW CE 3.1.1):**
   - **Hoán đổi nguyên tử 1 bước (`mode = 2`):** Sử dụng trực tiếp chế độ Hotbar Swap của `Container.slotClick` trên `inventoryContainer` (`windowId = 0`) qua `ClickActionQueue`, không dùng con trỏ chuột và **tuyệt đối không làm rơi vật phẩm**.
   - **Hỗ trợ cả cạn vật phẩm, vỡ công cụ và vỏ rỗng:**
     - Tự nạp khi đặt hết block, ăn/uống hết, bắn hết hoặc **vỡ công cụ**.
     - Hỗ trợ tự nạp khi dùng xong đồ để lại vỏ rỗng (`bowlEmpty`, `bucketEmpty`, `glassBottle`) — `mode = 2` đẩy vỏ rỗng vào đúng ô túi đồ vừa lấy vật phẩm thay thế (không ném vỏ ra đất).
     - Không tự đổi công cụ trước khi vỡ để tránh gián đoạn nhịp đào/đập và tránh desync trên server.
   - **Ưu tiên tìm vật phẩm thay thế (trong 27 ô túi chính):**
     - *Block / Vật phẩm tiêu hao:* khớp chính xác `itemID` + `itemDamage` + `stackTagCompound` (NBT), ưu tiên stack ít nhất để gom gọn túi.
     - *Công cụ / Vũ khí:* ưu tiên khớp đúng `itemID` trước; nếu không còn, tự tìm công cụ cùng nhóm chuẩn BTW CE 3.1.1 (`PickaxeItem`/`MattockItem`, `AxeItem`/`BattleAxeItem`, `ShovelItem`, `HoeItem`, `ItemSword`, `ChiselItem`, `ClubItem`, `ItemShears`, `ItemBow`, `FireStarterItem`), ưu tiên độ bền cao nhất (hoặc thấp nhất theo cấu hình).
   - **Lớp bảo vệ chống kích hoạt nhầm & chống rollback server:**
     - Chỉ kích hoạt ngoài màn hình chơi chính (`mc.currentScreen == null`) khi con trỏ túi trống.
     - **Tuyệt đối bỏ qua** khi người chơi tự bấm ném đồ (`Q` / `Ctrl+Q` qua hook `EntityClientPlayerMP.dropOneItem`), đổi ô hotbar, chết/hồi sinh, đổi chiều không gian, mới vào server, hoặc vừa đóng GUI trong vòng `5 tick`.
     - Chờ trễ mặc định **`2 tick`** (cấu hình `1–10 tick`) trước khi kiểm tra lại lần cuối và gửi lệnh nạp đồ, tránh trường hợp server rollback block.
6. **Whitelist Container nghiêm ngặt (đã kiểm chứng từ bytecode BTW CE 3.1.1):**
   - **Được phép:** Túi đồ người chơi (`ContainerPlayer` / `PlayerContainer`), Rương đơn/đôi/Ender Chest/Chest Minecart (`ContainerChest`), **Hamper** (`HamperContainer`), **Hopper của BTW** (`HopperContainer` — chỉ 9 ô chứa `0..8`, tự động bỏ qua ô lọc `SlotHopperFilter`), Vanilla Hopper (`ContainerHopper`).
   - **Bị chặn hoàn toàn để tránh kẹt đồ:** Cauldron & Crucible (`CookingVesselContainer`), Block Dispenser, Pulley, Soulforge, Workbench, Infernal Enchanter, Furnace/Brick Oven, Dispenser, Brewing Stand, Anvil/Repair, Creative Inventory...
   - Xem chi tiết phân tích kỹ thuật từ bytecode tại [`DOCS_COMPAT.md`](./DOCS_COMPAT.md).

---

## 3. Hướng dẫn nút bấm & phím tắt

### Trong GUI (Túi đồ & Kho chứa hỗ trợ)
Các nút bấm nhỏ gọn được đặt tự động theo tọa độ tương đối trong tiêu đề GUI (tương thích hoàn toàn với giao diện BTW và EMI):

- **Hàng túi đồ người chơi (luôn hiển thị ở túi đồ & kho được hỗ trợ):**
  - **Nút Sắp xếp túi đồ (`≡`):** Click trái để gom stack & sắp xếp 27 ô túi chính (bỏ qua ô khóa). **Click phải** để đổi nhanh kiểu sắp xếp (`ID vật phẩm` → `Tên A-Z` → `Số lượng giảm dần`).
  - **Nút Chế độ khóa ô (biểu tượng ổ khóa):** Click để bật/tắt chế độ chọn khóa trực tiếp bằng chuột trái lên các ô túi chính.
  - **Nút Tự nạp đồ (biểu tượng mũi tên nạp, viền xanh lá khi bật):** Click để bật/tắt nhanh tính năng Auto-Refill và lưu ngay vào config.
- **Hàng kho chứa (chỉ hiển thị khi mở Rương / Hamper / Hopper, tự động ẩn ở túi cá nhân):**
  - **Nút Sắp xếp rương/kho (`≡`):** Click trái để gom stack & sắp xếp kho. **Click phải** để đổi kiểu sắp xếp.
  - **Nút Chuyển đồ trùng khớp (`↑_`):** Chuyển vật phẩm trùng loại từ túi vào kho.
  - **Nút Chuyển hết vào kho (`⇑`):** Chuyển toàn bộ túi chính (chưa khóa) vào kho.
  - **Nút Lấy hết về túi (`⇓`):** Lấy toàn bộ vật phẩm lưu trữ từ kho về túi.

### Phím tắt nhanh
- **Trong GUI:** Giữ **`Alt + Click trái`** trực tiếp lên bất kỳ ô nào trong 27 ô túi chính để khóa/mở khóa ô ngay lập tức.
- **Ngoài màn hình chơi chính:** Bấm **`Alt + R`** để bật/tắt nhanh **Tự nạp đồ (Auto-Refill)** — mod sẽ hiển thị thông báo cục bộ trong khung chat client (không gửi tin nhắn lên server).

---

## 4. File cấu hình

Mod tự động tạo và lưu cấu hình tại:

```text
<thư_mục_game>/config/btwipn.properties
```

Danh sách đầy đủ các tùy chọn:

```properties
# Tốc độ thực thi lệnh windowClick (1..10, mặc định 2 an toàn cho server ping cao)
clicksPerTick=2

# Chế độ sắp xếp: ID | NAME | COUNT
sortMode=ID

# Danh sách chỉ số ô InventoryPlayer bị khóa (9..35)
lockedSlots=9,10,17

# --- Tự nạp đồ (Auto-Refill) ---
# Bật/tắt toàn bộ tính năng tự nạp đồ
autoRefillEnabled=true

# Tự nạp công cụ/vũ khí sau khi vỡ
autoRefillTools=true

# Tự nạp block, thức ăn và vật phẩm tiêu hao khi dùng hết (hoặc còn vỏ rỗng)
autoRefillBlocksAndItems=true

# Khi vỡ công cụ và hết đúng loại, cho phép nạp công cụ cùng nhóm (VD: cuốc đá -> cuốc sắt)
autoRefillSameToolGroup=true

# Độ trễ an toàn trước khi nạp đồ chống rollback server (1..10 tick, mặc định 2)
autoRefillDelayTicks=2

# Bỏ qua các ô đang khóa trong túi khi tìm vật phẩm thay thế
autoRefillIgnoreLockedSlots=true

# Ưu tiên công cụ có độ bền cao nhất (true) hay sắp hỏng nhất (false)
autoRefillPreferHighestDurability=true
```

---

## 5. Quy trình phát hành tự động (GitHub Actions & Releases)

Workflow `.github/workflows/build-and-release.yml` quản lý phiên bản tập trung từ một nguồn duy nhất trong `gradle.properties` (`mod_version`) và tự động tạo bản phát hành theo phiên bản:

1. **Mỗi lần push lên `main`/`master` (hoặc Pull Request / chạy tay):**
   - Tự động biên dịch bằng JDK 17 (Temurin) qua `./install.sh && ./gradlew --no-daemon build`.
   - Tạo file JAR đã remap theo chuẩn tên: `btwipn-<mod_version>-btw3.1.1-mc1.6.4.jar`.
   - Tự động kiểm tra bắt buộc sự tồn tại và nội dung non-empty của `btwipn-refmap.json` bên trong file `.jar` (nếu thiếu/rỗng workflow sẽ báo lỗi ngay).
   - Luôn đính kèm file `.jar` vào mục **Actions → Artifacts**.
2. **Tạo GitHub Release tự động theo `mod_version`:**
   - Đọc `mod_version` từ `gradle.properties` và suy ra tag `v<mod_version>` (ví dụ `mod_version=1.1.0` → tag `v1.1.0`).
   - Nếu tag/Release `v<mod_version>` **chưa tồn tại**: tự động gắn tag, gom danh sách commit thay đổi kể từ tag trước làm changelog, tạo GitHub Release mới và đính kèm sẵn file `btwipn-<mod_version>-btw3.1.1-mc1.6.4.jar`.
   - Nếu tag/Release `v<mod_version>` **đã tồn tại**: giữ nguyên Release cũ, không tạo trùng và in lời nhắc tăng `mod_version` trong log.
   - Hỗ trợ cả trường hợp bạn tự push tag thủ công dạng `v*` (`git tag v1.2.0 && git push origin v1.2.0`) mà không gây trùng lặp.

### Cách phát hành phiên bản mới (chỉ 2 bước)
1. Mở file `gradle.properties` và tăng giá trị `mod_version` (ví dụ từ `1.1.0` lên `1.2.0`).
2. Commit và `git push origin main` — GitHub Actions sẽ tự động build, kiểm tra refmap, gắn tag `v1.2.0` và phát hành Release kèm file `btwipn-1.2.0-btw3.1.1-mc1.6.4.jar`.

---

## 6. Cách cài đặt & Tự biên dịch

### Cài đặt file `.jar`
1. Tải file `btwipn-<mod_version>-btw3.1.1-mc1.6.4.jar` từ mục **Releases** (hoặc **Actions → Artifacts**) trên GitHub.
2. Chép trực tiếp vào thư mục `mods/` phía Client của instance Minecraft 1.6.4 (Legacy Fabric + BTW CE 3.1.1).
3. Khởi động game bằng Java 17 (không cần cài lên server).

### Tự biên dịch từ mã nguồn
Yêu cầu cài sẵn **JDK 17**, `zip` và `unzip`:

```bash
chmod +x install.sh gradlew
./install.sh
./gradlew build
```

File `.jar` đã remap sẵn sàng sử dụng sẽ nằm tại `build/libs/btwipn-1.1.0-btw3.1.1-mc1.6.4.jar` (không dùng file `-sources.jar`).
