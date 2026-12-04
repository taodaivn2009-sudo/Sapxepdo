# Tài liệu khảo sát tương thích — Minecraft 1.6.4 + Legacy Fabric + BTW CE 3.1.1

Tài liệu này tổng hợp các class, field, method, descriptor và cấu trúc Container được **xác minh trực tiếp bằng `javap -p -s -c`** từ tệp remapped `build_BTW/BTW_dev/BTW_dev.zip` (tạo ra từ `maven.modrinth:btwce:3.1.1:intermediary` + `btw.community:mappings:1.0.3` + `com.mojang:minecraft:1.6.4`).

---

## 1. Kiến trúc Build & Mappings thực tế của BTW CE 3.1.1

Khảo sát từ template chính thức `BTW-Community/BTW-gradle-fabric-example` (nhánh `CE-3.0.0`):
- **Lưu ý phát hiện:** Repo tên `BTW-Addon-Template` không tồn tại trên org `BTW-Community`; template chính thức cho BTW CE 3.x là **`BTW-Community/BTW-gradle-fabric-example`** (nhánh `CE-3.0.0`).
- **Gradle Wrapper:** Gradle `8.6`, Java Toolchain **Java 17** (`sourceCompatibility = targetCompatibility = JavaVersion.VERSION_17`).
- **Fabric Loom:** `fabric-loom` phiên bản `1.4-SNAPSHOT` (resolve `1.4.6` từ repo `https://BTW-Community.github.io/BTW-gradle`), sử dụng Legacy Fabric Intermediary `https://maven.legacyfabric.net/net/legacyfabric/intermediary/%1$s/intermediary-%1$s-v2.jar`.
- **Artifact BTW CE 3.1.1:**
  - `maven.modrinth:btwce:3.1.1:intermediary` (có mặt trên `https://api.modrinth.com/maven`)
  - `btw.community:mappings:1.0.3` (từ `https://btw-community.github.io/btw-mvn/`)
- **Cơ chế `BTWJarReplacer` & `install.sh`:**
  - Trước khi chạy `./gradlew build`, bắt buộc chạy `./install.sh` để tải `btwce:3.1.1:intermediary`, dùng `libs/tiny-remapper-0.8.6+local-fat.jar` remap sang `named`, gộp vào `build_BTW/BTW_dev/BTW_dev.zip` cho `BTWJarReplacer` thay thế jar phát triển.
  - Khi build cuối cùng, `remapJar` sẽ tự động remap các tham chiếu class/method Minecraft về Intermediary và tạo file `btwipn-refmap.json`.
- **Thuần Client-Side (`fabric.mod.json`):**
  - Khai báo `"environment": "client"` và dùng Fabric entrypoint `"client"` (`ClientModInitializer`) thay vì kế thừa `BTWAddon` (dù `api.BTWAddon.<init>()` mặc định `isRequiredClientAndServer = false` và `shouldVersionCheck = false`, dùng thuần `ClientModInitializer` bảo đảm 0% rủi ro gửi/đăng ký packet hoặc gọi hook server).

---

## 2. Xác minh Class, Field, Method & Descriptor (MC 1.6.4 + BTW CE 3.1.1)

### `net.minecraft.src.GuiContainer` (extends `net.minecraft.src.GuiScreen`)
- **Fields:**
  - `protected int xSize` (`I`)
  - `protected int ySize` (`I`)
  - `protected int guiLeft` (`I`)
  - `protected int guiTop` (`I`)
  - `public net.minecraft.src.Container inventorySlots` (`Lnet/minecraft/src/Container;`)
  - `private net.minecraft.src.Slot theSlot` (`Lnet/minecraft/src/Slot;`)
- **Public getters bổ sung bởi BTW CE 3.1.1:**
  - `public int getGuiLeft()` (`()I`)
  - `public int getGuiTop()` (`()I`)
  - `public int getxSize()` (`()I`)
  - `public int getySize()` (`()I`)
  - `public net.minecraft.src.Slot getTheSlot()` (`()Lnet/minecraft/src/Slot;`)
- **Methods trọng yếu cho Mixin:**
  - `public void drawScreen(int mouseX, int mouseY, float partialTicks)` (`(IIF)V`) — lưu ý BTW CE 3.1.1 tích hợp EMI (`emi.dev.emi.emi.Hooks.renderBackground`, `renderForegroundPre`, `renderForegroundPost`) bên trong `drawScreen`.
  - `protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)` (`(II)V`)
  - `protected void drawCreativeTabHoveringText(String text, int x, int y)` (`(Ljava/lang/String;II)V`)
  - `protected void func_102021_a(List lines, int x, int y)` (`(Ljava/util/List;II)V`)
  - `private void drawSlotInventory(Slot slot)` (`(Lnet/minecraft/src/Slot;)V`)
  - `private Slot getSlotAtPosition(int mouseX, int mouseY)` (`(II)Lnet/minecraft/src/Slot;`)
  - `protected void mouseClicked(int mouseX, int mouseY, int button)` (`(III)V`)
  - `protected void keyTyped(char typedChar, int keyCode)` (`(CI)V`)
  - `public void onGuiClosed()` (`()V`)
  - `public void updateScreen()` (`()V`)

### `net.minecraft.src.GuiInventory` & `net.minecraft.src.GuiChest`
- `GuiInventory extends InventoryEffectRenderer` (extends `GuiContainer`):
  - BTW bổ sung `private void drawSecondaryOutputIndicator()` vẽ cạnh slot crafting output `(144+20, 36+5)` -> không đè vùng phía trên túi đồ chính (`y = 70..82`, slots chính bắt đầu tại `y = 84`).
- `GuiChest extends GuiContainer`:
  - `private IInventory upperChestInventory`, `private IInventory lowerChestInventory`, `private int inventoryRows`.

### `net.minecraft.src.Container`, `Slot`, `InventoryPlayer`
- `Container`:
  - `public java.util.List inventorySlots` (`Ljava/util/List;`, danh sách `Slot`)
  - `public int windowId` (`I`)
  - `public Slot getSlot(int slotNumber)` (`(I)Lnet/minecraft/src/Slot;`)
  - `public ItemStack slotClick(int slotId, int clickedButton, int mode, EntityPlayer player)` (`(IIILnet/minecraft/src/EntityPlayer;)Lnet/minecraft/src/ItemStack;`)
- `Slot`:
  - `public final IInventory inventory` (`Lnet/minecraft/src/IInventory;`)
  - `public int slotNumber` (`I`) — chỉ số toàn cục trong `Container`, dùng truyền trực tiếp vào `windowClick`.
  - `public int xDisplayPosition`, `public int yDisplayPosition` (`I`)
  - `public int getSlotIndex()` (`()I`) — chỉ số cục bộ trong `IInventory` (với `InventoryPlayer`: `0..8` = Hotbar, `9..35` = 27 ô túi chính, `36..39` = Giáp).
  - `public ItemStack getStack()` (`()Lnet/minecraft/src/ItemStack;`)
  - `public boolean getHasStack()` (`()Z`)
  - `public boolean isItemValid(ItemStack)` (`(Lnet/minecraft/src/ItemStack;)Z`)
  - `public boolean canTakeStack(EntityPlayer)` (`(Lnet/minecraft/src/EntityPlayer;)Z`)
  - `public int getSlotStackLimit()` (`()I`)
- `InventoryPlayer`:
  - `public ItemStack[] mainInventory` (36 ô: `0..8` hotbar, `9..35` main)
  - `public ItemStack[] armorInventory` (4 ô)
  - `public ItemStack getItemStack()` (`()Lnet/minecraft/src/ItemStack;`) — vật phẩm đang cầm trên con trỏ chuột.

### `net.minecraft.src.PlayerControllerMP`
- `public ItemStack windowClick(int windowId, int slotId, int mouseButton, int mode, EntityPlayer player)`
  - Descriptor: `(IIIILnet/minecraft/src/EntityPlayer;)Lnet/minecraft/src/ItemStack;`
  - Nội bộ gọi `openContainer.getNextTransactionID(...)`, `openContainer.slotClick(slotId, mouseButton, mode, player)`, và gửi `new Packet102WindowClick(windowId, slotId, mouseButton, mode, resultStack, txId)` lên server.
- Các giá trị `mode` & `mouseButton` xác minh từ `Container.slotClick`:
  - `mode = 0, button = 0`: Click chuột trái thông thường (nhấc stack / đặt stack / gộp stack / hoán đổi với con trỏ chuột).
  - `mode = 0, button = 1`: Click chuột phải (nhấc nửa stack / đặt 1 item).
  - `mode = 1, button = 0`: Shift + Click trái (Quick Move — gọi `Container.transferStackInSlot`).

### `net.minecraft.src.ItemStack`
- `public int itemID` (`I`)
- `public int stackSize` (`I`)
- `private int itemDamage` — **lưu ý: `private` trong 1.6.4**, truy cập qua `public int getItemDamage()` (`()I`)!
- `public NBTTagCompound stackTagCompound` (`Lnet/minecraft/src/NBTTagCompound;`)
- `public int getMaxStackSize()` (`()I`) — phản ánh giới hạn stack thực tế của BTW (1, 8, 16, 64...).
- `public boolean isStackable()` (`()Z`)
- `public static boolean areItemStackTagsEqual(ItemStack a, ItemStack b)` (`(Lnet/minecraft/src/ItemStack;Lnet/minecraft/src/ItemStack;)Z`) — xử lý an toàn cả hai hoặc một bên `null`.
- `public String getDisplayName()` (`()Ljava/lang/String;`)

### `net.minecraft.src.Minecraft` & `SoundManager`
- `public static Minecraft getMinecraft()`
- `public PlayerControllerMP playerController`
- `public WorldClient theWorld`
- `public EntityClientPlayerMP thePlayer` (`thePlayer.openContainer`, `thePlayer.inventory`)
- `public GuiScreen currentScreen`
- `public final File mcDataDir` (thư mục gốc game chứa thư mục `config/`)
- `public SoundManager sndManager` -> `playSoundFX("random.click", 1.0F, 1.0F)`
- `public void runTick()` (`()V`) — điểm tiêm client tick cho `ClickActionQueue`.

---

## 3. Phân loại đầy đủ Container trong MC 1.6.4 + BTW CE 3.1.1 (Whitelist Policy)

### A. Túi đồ người chơi (CHỈ sắp xếp 27 ô túi chính, ẩn nút rương)
| Class | Ghi chú xác minh từ bytecode |
|---|---|
| `net.minecraft.src.ContainerPlayer` | Slot `0`: Crafting Output; `1..4`: Crafting 2x2; `5..8`: Armor; `9..35`: Túi chính (27 ô); `36..44`: Hotbar (9 ô). |
| `btw.inventory.container.PlayerContainer` | Kế thừa trực tiếp `ContainerPlayer` (BTW override `transferStackInSlot`). |

### B. Container lưu trữ thuần túy được WHITELIST (Sắp xếp rương + Move Matching + Move All + Sắp xếp túi)
| Class | GUI tương ứng | Cấu trúc slot xác minh |
|---|---|---|
| `net.minecraft.src.ContainerChest` | `GuiChest` | Rương đơn (27), Rương đôi (54), Ender Chest (27), Chest Minecart (27). Các ô container ở `0 .. numRows*9 - 1`, tiếp theo là 27 ô túi chính và 9 ô hotbar. |
| `btw.inventory.container.HamperContainer` | `btw.client.gui.HamperGui` (`ySize = 167`) | Kế thừa `btw.inventory.container.InventoryContainer`. 3x3 = **9 ô lưu trữ thuần túy** (`0..8`, `x=62..98, y=17..53`), túi chính bắt đầu tại `y=85`. |
| `btw.inventory.container.HopperContainer` | `btw.client.gui.HopperGui` (`ySize = 211`) | 3x3 = **9 ô lưu trữ** (`0..8`, `x=62..98, y=60..96`) + **1 ô lọc `SlotHopperFilter`** tại `slotNumber = 9` (`slotIndex = 18`, `x=80, y=37`). Bytecode `transferStackInSlot` xác nhận Shift-click từ túi chỉ nạp vào `[0, 9)`. **Mod loại trừ tuyệt đối `SlotHopperFilter`** khỏi mọi thao tác Sắp xếp & Chuyển đồ. |
| `net.minecraft.src.ContainerHopper` | `GuiHopper` | Hopper vanilla (5 ô `0..4`) trong trường hợp tồn tại. |

### C. Container bị CHẶN HOÀN TOÀN (Máy móc, chế tạo, hoặc không phải kho lưu trữ thuần)
| Class | Lý do chặn |
|---|---|
| `btw.inventory.container.CookingVesselContainer` | Cauldron & Crucible (`CookingVesselGui`) — máy nấu/nung, thứ tự/nội dung ảnh hưởng công thức và tiến độ nấu. |
| `btw.inventory.container.BlockDispenserContainer` | Block Dispenser (`BlockDispenserGui`) — phân phối tuần tự theo chỉ số slot, sắp xếp sẽ phá vỡ mạch tự động hóa. |
| `btw.inventory.container.PulleyContainer` | Pulley (`PulleyGui`) — 4 ô chuyên chứa dây thừng/xích. |
| `btw.inventory.container.SoulforgeContainer` | Soulforge / Anvil (`CraftingGuiSoulforge`, `CraftingGuiAnvil`) — bàn chế tạo 4x4. |
| `btw.inventory.container.WorkbenchContainer` | Crafting Table (`CraftingGuiWorkbench`) — bàn chế tạo 3x3. |
| `btw.inventory.container.InfernalEnchanterContainer` | Infernal Enchanter (`InfernalEnchanterGui`) — bàn phù phép. |
| `btw.inventory.container.ItemRenameContainer` | Đổi tên vật phẩm (`RenameItemGui`). |
| `net.minecraft.src.ContainerFurnace` | Lò nung Vanilla & BTW Brick Oven (`furnaceBrickContainerID` dùng `GuiFurnace`). |
| `net.minecraft.src.ContainerDispenser`, `ContainerBrewingStand`, `ContainerBeacon`, `ContainerEnchantment`, `ContainerMerchant`, `ContainerRepair`, `ContainerWorkbench`, `ContainerHorseInventory`, `ContainerCreative`, `ContainerSheep` | Không phải kho lưu trữ thuần túy hoặc có ô thiết bị/sản phẩm đặc thù. |

### D. Khối BTW KHÔNG có GUI Container (xác minh từ `BTWContainers` & `btw.block`)
- **Wicker Basket (`WickerBasketBlock` / `WickerBasketTileEntity`)**: Không mở GUI `Container` (chứa trực tiếp 1 stack trên thế giới bằng thao tác chuột phải). Kho dạng giỏ có GUI trong BTW CE 3.1.1 là **Hamper (`HamperContainer`)**.
- **Mill Stone (`MillstoneBlock` / `MillstoneTileEntity`)**: Không có GUI `Container` (nạp/lấy nguyên liệu trực tiếp bằng chuột phải).
