# Test tự động trên emulator

Chạy game thật trong MicroEmulator. Một hook nhỏ được chèn vào đầu mỗi frame (chỉ trong jar test,
không đụng tới code game trong repo) để:

- đặt trạng thái game trực tiếp (cờ cốt truyện, kỹ năng, vị trí, xe máy...) thay vì chơi lại từ đầu,
  hoặc nạp file save có sẵn qua RecordStore;
- giả lập phím qua đúng `keyPressed` / `keyReleased` của game (các luật chặn phím trong cutscene vẫn áp dụng);
- kiểm tra điều kiện (PASS / FAIL) và ghi dấu vân tay toàn bộ trạng thái game mỗi frame (`trace.txt`).

Hạt ngẫu nhiên (`GameState.tick`) được cố định nên mỗi kịch bản cho kết quả giống hệt nhau giữa các lần chạy.

## Cần có

- JDK 11+ (`javac`, `jar`, `java`), Python 3, `Xvfb`; ImageMagick (`import`) nếu kịch bản có lệnh `shot`.
- `NS_LIB`: thư mục chứa `midpapi20-2.0.4.jar` và `cldcapi11-2.0.4.jar` (MIDP 2.0 / CLDC 1.1 API).
- `NS_EMU`: đường dẫn `microemulator-2.0.4.jar` (bản standalone của MicroEmulator 2.0.4).
- `NS_SV` (chỉ cho `scenarios/net/`): đường dẫn `ninja-sv.jar` (server, repo Ninja-School-SV).

Mã nguồn hook để đuôi `.java.in` để bản build J2ME thật không compile nhầm (hook dùng reflection của J2SE).

## Cách dùng

```bash
# 1. Build jar test (từ working tree, hoặc từ một commit)
tools/test/build_test.sh WORKTREE /tmp/ns/cur
tools/test/build_test.sh HEAD~1 /tmp/ns/base

# 2. Kịch bản kẹt cutscene: mọi dòng phải là "failures=0"
tools/test/run_all.sh /tmp/ns/cur tools/test/out/cutscene tools/test/scenarios/cutscene/*.txt

# 3. Hồi quy: so trace từng frame giữa hai bản build ("ALL SAME" = hành vi không đổi)
tools/test/regress.sh /tmp/ns/base /tmp/ns/cur clean1
```

Kết quả nằm trong `tools/test/out/` (không commit): `log.txt` (PASS/FAIL), `trace.txt`, `end.txt` (trạng thái cuối), ảnh chụp.

## Bộ kịch bản

`scenarios/cutscene/` — cutscene có lời thoại bắt đầu khi nhân vật không đứng yên:

| Kịch bản | Nội dung |
|---|---|
| `bike_final` | Đi xe máy từ map 18 vào map boss cuối 95 (lỗi được báo) |
| `bike_final_load` | Nạp save do bản gốc ghi khi vào map 95 trên xe (`saves/final_bike.sav`) |
| `cs_ride95/96/97/0_escort/3_escort/9_outing` | Đi xe vào các map có sự kiện cốt truyện |
| `cs_death95` | Chết trong lúc cutscene đang chạy |
| `cs_walk95`, `cs_crouch95`, `cs_burrow95`, `cs_underwater95`, `cs_transform95` | Các trạng thái khác của nhân vật |

`scenarios/regression/` — chơi tự động (phím ngẫu nhiên có hạt cố định, lệnh `fight` đánh boss):
mở đầu, hướng dẫn, làng (có menu), xe máy, các map quái / ninja, 4 boss và cutscene sau trận
(boss cuối chạy tới lễ tốt nghiệp), hộ tống, cảnh kết, lưu / nạp game.

`scenarios/save/` — nạp file save đã sửa để test thẳng phần code vừa đổi, không phải chơi lại:

| Kịch bản | Save | Nội dung |
|---|---|---|
| `village` | `saves/village_edit.sav` (map 2, HP 40, MP 10, bình thuốc {0,3,1,2,0,4}, cầm phi tiêu) | menu chính, HUD, phím `*` / `#` uống thuốc, phím 0 đổi vũ khí, nhà / tre / bụi cây parallax khi đi |
| `training` | `saves/training_edit.sav` (map 1) | đánh quái: số sát thương, tiền, bình thuốc rơi ra |
| `saveload` | `village_edit.sav`, rồi map 1 | lưu / nạp lại: map có xe máy đỗ (dữ liệu xe được ghi nhưng bỏ qua khi nạp), map có thùng gỗ đã bị đẩy; giữ lại bản ghi `*_resaved.sav` để so từng byte giữa hai bản build (trừ 4 byte đầu là thời gian chơi theo đồng hồ thật) |
| `ui` | `village_edit.sav` | bản đồ thế giới (đẩy con trỏ ra cả 4 mép), hộp thoại của hiệu trưởng ở map 0 |
| `monsters` | `saves/transform_edit.sav` (map 1, đang biến hình, HP 3000) | nạp save đang biến hình, phím 7 tắt / bật biến hình, camera chạm mép trái / phải; đổi sang map 4, 5, 6, 8, 11, 12 (NPC một người, quái chiếm ô trống), đứng cạnh cóc xanh / quỷ một chân / nhện / ma / chuột / thổ dân để bị đánh. Trước mỗi lần đổi map đặt lại toạ độ nhân vật, nếu không nhân vật giữ toạ độ cũ, rơi vào lối ra và bị chuyển sang map khác |
| `talk` | `training_edit.sav`, chuyển sang map 0 | nói chuyện với cả 6 NPC ở trường, với 2 bộ kỹ năng (ít kỹ năng / đủ kỹ năng, cấp 16) để đi qua các nhánh nhiệm vụ khác nhau; menu trong game: đóng, bản đồ, nhạc, vật phẩm, lưu và thoát khi không đứng yên (bị từ chối) |
| `skills` | `saves/skills_edit.sav` (map 1, đủ mọi kỹ năng, cấp 16, HP / MP 3000), chuyển sang map 0 | chơi ngẫu nhiên (monkey có seed) ở trường, sông Watamaro (map 7), làng (map 2), bãi tập (map 1): chạy trên nước, chìm, đi dưới nước, độn thổ, nhảy 2 / 3 lần, chuỗi đòn chém, xe máy; lưu lại và so bản ghi `skills_resaved.sav` |
| `bike` | `saves/final_bike.sav` (map 95, đang cưỡi xe) | nạp từ menu chính lúc mới mở game và nạp lại trong game (bỏ qua phần dữ liệu xe đã ghi); chạy xe, nhảy và rơi trên xe; lưu lại và so bản ghi `bike_resaved.sav` |
| `bots` | `transform_edit.sav`: đồng đội do bot điều khiển (`set Coop.bots true`): nhân vật của máy không đánh, bot tự chém quái ở bãi tập (EXP tăng) và đi theo nhân vật của máy sang trái rồi sang phải |
| `mksave` | — | cho game tự ghi save mẫu `village.sav`, `training.sav` (bản gốc trước khi sửa) |

Chạy trên hai bản build rồi so trace và ảnh chụp (`compare -metric AE` của ImageMagick, 0 = giống hệt):

```bash
tools/test/regress.sh /tmp/ns/base /tmp/ns/cur save1 tools/test/scenarios/save/village.txt tools/test/scenarios/save/training.txt
```

Sửa save bằng `savetool.py` (thứ tự trường đọc từ `SaveGame.save()`):

```bash
python3 tools/test/savetool.py core/save/SaveGame.java tools/test/saves/village.sav --show
python3 tools/test/savetool.py core/save/SaveGame.java tools/test/saves/village.sav /tmp/ns/my.sav PlayerStats.hp=40 'Inventory.potionCounts[1]=3'
```

Không sửa `GameMap.id` trong save: dữ liệu thùng gỗ / quái trong bản ghi thuộc về map đã lưu, nạp sang map khác
sẽ lỗi (NullPointerException ở `Crates.update`). Muốn test ở map khác thì nạp save rồi `call MapLoader.change N`.

`scenarios/coop/` — chơi nhiều người (`core/coop`). Chỉ chạy trên bản build mới (bản cũ chưa có co-op),
kết quả đọc từ các dòng `check` (mọi dòng phải PASS). Bật co-op bằng `call Coop.start 4`; nhân vật của máy
(lệnh `key`) là slot `Coop.me` (mặc định 0, đặt trước `Coop.start`), các slot khác bấm phím bằng `pkey SLOT CODE [hold]`
(qua `core/net/Loopback`, như phím từ máy khác gửi tới; `pkey` cho slot của máy là bàn phím của máy)
hoặc do bot điều khiển (`set Coop.bots true`, bot đi theo nhân vật của máy). Trạng thái từng nhân vật
đọc ở `PlayerSlots.x[i]`, `PlayerSlots.hp[i]`...; riêng nhân vật slot 0 đang được nạp nên đọc ở `Player.*`
và `PlayerStats.*` cho chắc chắn mới nhất.

| Kịch bản | Nội dung |
|---|---|
| `slots` | 4 người ở map 1: mỗi người di chuyển / nhảy bằng phím riêng, bàn phím thật chỉ điều khiển slot 0, phím mềm trái của người khác không mở menu, của máy thì mở menu riêng của máy (`CoopUi.screen`), game không dừng; tắt co-op quay về chơi đơn |
| `view` | `transform_edit.sav`: vẽ đồng đội kèm số thứ tự, mỗi người một bộ ảnh đầu (người 2 hết biến hình, nhân vật của máy vẫn biến hình), thanh HP / MP đồng đội ở góc trên bên phải |
| `target` | `transform_edit.sav`: đồng đội nhặt tiền / bình thuốc (hồi cho người nhặt), bị đạn thẳng / đạn vòng cung bắn trúng, cô gái đi theo người gần nhất (chơi đơn lại thì quay về nhân vật của máy), cóc xanh ở map 4 đánh đồng đội đứng cạnh nó; chọn mục tiêu bỏ qua người ẩn thân và người đã chết |
| `death` | `transform_edit.sav` (điểm hồi sinh của save này là 0, 0): một người chết thì chờ riêng 15 giây (375 frame tính từ lúc HP về 0, số giây hiện ở thanh đồng đội) rồi hồi sinh ở điểm đầu map với 1/3 HP / MP, không bị trừ EXP; nhân vật của máy chết thì camera theo đồng đội còn sống (phím trái / phải đổi người), giữa màn hình hiện "hồi sinh sau N"; cả đội cùng chết thì chạy luồng trọng thương của bản gốc một lần (EXP giảm một nửa một lần, mọi người về điểm đầu map với 1/3 HP, thông báo không dừng game); lên cấp thì người sống hồi đầy, người chết hồi sinh với đầy HP / MP; bắt đầu cutscene thì người chết hồi sinh ngay |
| `scale` | `transform_edit.sav`: HP và HP tối đa của kẻ địch nhân số người chơi, sát thương giữ nguyên (4 người: 1000 → 4000, đòn 100 vẫn mất 100, đòn 1 mất 1); đổi số người giữ tỉ lệ HP còn lại (làm tròn lên); đổi map thì map mới nhân HP (cả ninja, kể cả khi ninja hồi sinh), HP boss mang theo không bị nhân hai lần; save tự động ghi HP gốc |
| `scale_save` | `transform_edit.sav`: save luôn ghi HP gốc, nạp thì HP nhân số người lúc nạp: save tự động khi 4 người → nạp khi 2 người (Toniku, boss cuối x2); "Lưu và thoát" khi 2 người với boss lợn rừng đã mất máu → nạp khi 4 người (500/1200 thành 2000/4800); save khi chơi đơn → nạp khi 3 người (x3) |
| `map` | `transform_edit.sav`: đồng đội ra mép trái map 1 thì cả đội sang map 5, tới cùng điểm vào; người đang chờ hồi sinh được hồi sinh ở đó với 1/3 HP; ai cũng giữ HP của mình; save tự động của map mới ghi HP của người khởi xướng (đọc lại bằng `call SaveGame.load`) |
| `feed` | `transform_edit.sav`, từ bước 2c: mỗi frame mô phỏng chạy đúng một bundle (`CoopFeed.frame`), phím của máy cũng chỉ vào nhân vật qua bundle; người rời (`call Loopback.leave SLOT`) thì HP kẻ địch theo số người mới, slot trống không nhận phím, không vẽ; người neo rời thì người có mặt có slot nhỏ nhất làm neo; người cuối cùng không rời được; người chết rời thì được hồi sinh trước; người vào (`call Loopback.join SLOT`) xuất hiện ở chỗ người neo với đầy HP / MP; thông số thời gian từ server (`call Loopback.config KHÓA GIÂY`, giá trị sai bị bỏ) đổi thời gian chờ hồi sinh |
| `snapshot` | `transform_edit.sav`, từ bước 2d, 4 người ở map 9 như `sync/play.txt` (người 1 hết biến hình): chụp snapshot (`call Loopback.capture N`, giữ lại N bundle tiếp theo) rồi khôi phục (`call Loopback.restore`: nạp lại map của snapshot, khôi phục, chạy lại đúng N bundle đó) thì mọi trường mô phỏng giống hệt lúc trước (`mark` / `same`): khôi phục ngay chỗ chụp; sau 150 frame có phím của mọi slot và bàn phím máy, đồng đội đang chờ hồi sinh, ninja bị hạ; khôi phục khi cả đội đã sang map khác (ảnh đầu biến hình của từng người vẫn đúng) |
| `snapshot_more` | `final_bike.sav`: mọi người cưỡi xe, chụp rồi chạy 80 frame, sang map 2, khôi phục (map 95 với 4 xe); map 0: người 2 đang nói chuyện với lính gác, chụp giữa lời thoại, khôi phục thì lời thoại và người nói chuyện như cũ |
| `bike` | `final_bike.sav` (map 95, đang cưỡi xe): bật co-op thì mỗi đồng đội có xe riêng, có hiệu ứng chạy; đổi sang map 2 vẫn cưỡi xe riêng; save tự động chỉ ghi các xe của map (xe đỗ + xe của người khởi xướng, như chơi đơn); xe đỗ đã có người cưỡi thì người khác đáp lên cũng không lấy được; nạp save như menu chính (`Save.pendingLoad` + `MapLoader.change`) thì mọi người nhận HP, vị trí của save và ai cũng có xe |
| `sync_me0`, `sync_me2`, `sync_me3` | `sync/play.txt` (`transform_edit.sav`, 4 người ở xa nhau trên map 9 có ninja, phím từng slot bằng `pkey`) với máy này chơi slot 0 / 2 / 3; `trace sim` chỉ băm trạng thái mô phỏng. Chạy với cỡ màn hình khác nhau thì hash từng frame của 3 lần chạy phải giống hệt (so cột `ALL` của `trace.txt`); phi tiêu chỉ người 4 nhìn thấy vẫn còn dù màn hình của máy ở chỗ khác; (2b) menu của máy đang mở, lệnh của người khác (uống bình, mua hàng) và thông báo lên cấp không làm lệch trạng thái; (2c) người slot 1 rời rồi vào lại, đổi thời gian hồi sinh |
| `ui` | (2b) `training_edit.sav`: menu / túi đồ / thông báo / bản đồ thế giới của máy không dừng game, trong lúc mở nhân vật của máy đứng yên, đồng đội vẫn chơi; uống bình (bình dùng chung) và "Lưu" là lệnh chạy trong mô phỏng; thông báo lên cấp hiện đè lên menu, đóng thì quay lại menu; "Lưu" khi đang nhảy bị từ chối; đồng đội chuyển vùng (lệnh như gửi từ máy khác) thì bản đồ đang mở được đóng, trả tiền chung, cả đội tới cùng chỗ; không đủ tiền thì chỉ người chuyển thấy thông báo |
| `talk` | (2b) `training_edit.sav`, map 0: chỉ người nói chuyện với NPC đọc lời thoại (phím bắn), người khác vẫn chơi, thấy bong bóng và không nói chuyện được tới khi xong; menu vẫn mở được khi người khác nói chuyện; cửa hàng chỉ mở trên máy của người nói chuyện với người bán, mua bằng tiền chung (không đủ tiền thì có thông báo), đồng đội mua kiếm thì cả đội có kiếm, thông báo chỉ cho người mua; đổi map thì cửa hàng đóng |
| `vote` | (2g) `transform_edit.sav`, 4 người: ra lối ra map / chuyển vùng phải bỏ phiếu (`CoopVote`; phiếu của người khác: `call Loopback.command SLOT 5 MÃ 1|0 0`); người mở tính là "Có", người tới cùng lối ra cũng là "Có", người ở lối ra đứng lại ở mép map (lối ra dưới đáy: đứng im ngay trên đáy); máy bỏ phiếu bằng phím mềm trái / phải (thanh bỏ phiếu trên cùng, kể cả khi đang mở bản đồ); quá nửa "Có" thì cả đội đi; đủ "Không" thì thôi ngay, hết giờ thì người chưa bỏ phiếu tính là "Không", sau đó 3 giây không mở được cuộc mới; người đã chết vẫn bỏ phiếu và được hồi sinh ở map mới; tiền chuyển vùng chỉ trừ khi thông qua (không còn đủ tiền thì không đi); người mở rời phiên thì hủy; còn một người thì đi ngay |
| `dialogue` | (2g) `transform_edit.sav`, 3 người, map 3 khi đang đưa em gái cô Ayumi: lời thoại cutscene sang trang khi mọi người đã nhấn phím bắn (`CoopDialogue.ready`), hoặc hết `timer_dialogue` (5 giây, tính từ lúc trang hiện hết); nhấn lúc trang đang hiện dần thì hiện hết trang, không tính là sẵn sàng; sự kiện map chờ nhân vật đi qua x = 2784 được người 2 kích hoạt, người neo (nhân vật cutscene điều khiển) tới chỗ người 2 |

```bash
tools/test/run_test.sh /tmp/ns/cur tools/test/scenarios/coop/slots.txt /tmp/ns/out/slots
```

```bash
# 2a: cùng chuỗi phím, khác slot của máy và khác cỡ màn hình (NS_SCREEN=RộngxCao) => cùng trạng thái
tools/test/run_test.sh /tmp/ns/cur tools/test/scenarios/coop/sync_me0.txt /tmp/ns/out/a
NS_SCREEN=240x320 tools/test/run_test.sh /tmp/ns/cur tools/test/scenarios/coop/sync_me2.txt /tmp/ns/out/b
NS_SCREEN=128x160 tools/test/run_test.sh /tmp/ns/cur tools/test/scenarios/coop/sync_me3.txt /tmp/ns/out/c
```

Mỗi bước co-op còn phải chạy lại toàn bộ `regression/` và `save/` (chơi đơn) và cho kết quả giống hệt bản trước.

Từ bước 2a, phần logic dùng khung nhìn logic cỡ cố định của từng người (`core/coop/LogicView`): đạn chỉ biến mất
khi ra khỏi khung nhìn của mọi người, cô gái xuất hiện ở mép khung nhìn của người cô đi theo. Camera của máy
(`Camera`) chỉ dùng để vẽ và theo nhân vật của máy (`Coop.me`).

Từ bước 2b, khi chơi nhiều người game không dừng vì giao diện: menu, túi đồ, bản đồ thế giới, cửa hàng và hộp
thông báo là giao diện riêng của máy (`core/ui/CoopUi`, `CoopUi.screen` thay cho `GameState.current`, luôn là
`PLAYING`). Thay đổi trạng thái chung từ giao diện đi qua lệnh (`core/coop/CoopCommands`; test gửi lệnh của
người khác bằng `call Loopback.command SLOT LOẠI a b c`).

Từ bước 2c, mọi thứ vào mô phỏng (phím, lệnh, người vào / rời, thông số thời gian) chỉ đến từ bundle của từng
frame (`core/coop/CoopFeed`, định dạng ở javadoc của lớp). Khi chưa có mạng, `core/net/Loopback` tự ghép bundle
mỗi frame như server; số slot cố định theo số người lúc `Coop.start`, slot trống có `PlayerSlots.present[i]` là false.

Từ bước 2d, người vào giữa chừng nhận snapshot (`core/coop/Snapshot`: toàn bộ trạng thái mô phỏng giữa hai
frame) rồi chạy các bundle từ frame của snapshot. Mỗi lớp có trạng thái mô phỏng liệt kê nó trong hàm
`snapshot(Snapshot)`; thêm trường trạng thái mới thì phải thêm vào hàm đó, nếu không `snapshot` / `snapshot_more`
sẽ báo trường lệch (lệnh `same` in ra tên trường). Chỉ các bundle được chạy lại: test không được `set` trạng
thái trong khoảng giữa `Loopback.capture` và lúc giữ đủ bundle.

`scenarios/net/` — chơi mạng (bước 2f) với server thật: jar của repo Ninja-School-SV (`./build.sh` trong repo đó
tạo `build/ninja-sv.jar`), đường dẫn đặt ở biến `NS_SV`. Lệnh `server start TÊN [new] [khóa=giá_trị...]` chạy
server trong thư mục `OUT/TÊN` (`save=FILE` dùng `OUT/FILE` làm save của phiên), `peer ...` là máy chơi giả nói đúng
giao thức qua socket thật (`harness/NetPeer.java.in`), điều kiện `log~CHỮ` đọc log server (`_` là dấu cách).
Chạy với nhịp 40 ms / frame như máy thật (tham số thứ 5 của `run_test.sh`):

| Kịch bản | Nội dung |
|---|---|
| `basic` | game mới (máy này vào đầu tiên: cảnh mở đầu, thông số thời gian từ server), rời phiên về menu; chơi tiếp save của phiên (snapshot chụp từ save chơi đơn), phím của máy đi qua server; máy giả vào giữa chừng (máy này trả lời server xin snapshot), phím của máy giả điều khiển slot 1; lệnh "Lưu" ghi save trên server; máy giả rớt mạng thì rời game; server tắt thì báo mất kết nối, phím mềm trái về menu; chơi tiếp save server vừa ghi; sảnh chờ dữ liệu game, rồi vào giữa chừng với 90 bundle phải chạy bù; server đủ người thì bị từ chối; sau tất cả, trạng thái mô phỏng như ở menu chính lúc đầu (chơi đơn không bị ảnh hưởng) |
| `reconnect` | bước 2h: máy này rớt mạng (lệnh `netdrop`: đóng socket, không báo server) lúc chơi cùng máy giả: game đứng ở màn chơi với khung "Mất kết nối", tự nối lại vào slot cũ bằng mã nối lại, nhận snapshot từ máy giả, phím đi qua server; thoát ứng dụng (không báo rời phiên) rồi kết nối lại thì lấy lại slot đang được giữ nhờ mã đã nhớ (bản ghi `netcode`); server tắt rồi chạy lại từ save: tự nối lại, chơi tiếp save; server tắt hẳn: thử nối lại 30 giây rồi báo lỗi; rời phiên thì quên mã |

```bash
NS_SV=/path/ninja-sv.jar tools/test/run_test.sh /tmp/ns/cur tools/test/scenarios/net/basic.txt /tmp/ns/out/net 81 40
NS_SV=/path/ninja-sv.jar tools/test/run_test.sh /tmp/ns/cur tools/test/scenarios/net/reconnect.txt /tmp/ns/out/reconnect 81 40
```

`scenarios/duo/` — bước 2i: hai emulator thật chơi cùng nhau qua server thật (`run_duo.sh`: máy A chạy `a.txt`,
máy B chạy `b.txt`, cùng lúc; hai kịch bản chờ nhau bằng lệnh `signal TÊN` / điều kiện `sig~TÊN`). Mỗi máy ghi
mọi hash trạng thái gửi lên server vào `hashes.txt` và toàn bộ trường mô phỏng ở mỗi frame thứ 50 vào
`sim_CỔNG_FRAME.txt`; cuối cùng `run_duo.sh` so hash của hai máy theo từng frame (`HASH OK n frames` = hai bản
mô phỏng giống hệt nhau ở mọi frame đó; lệch thì in các trường khác nhau). Nội dung: game mới, B vào giữa cảnh
mở đầu, lời thoại đi tiếp khi cả hai bấm; chơi tiếp save ở bãi tập, hai máy bấm phím ngẫu nhiên (đánh, chết,
hồi sinh, ẩn thân, đổi vũ khí...), A ra lối trái mở bỏ phiếu, B bấm "Có", cả đội sang map 5; B rớt mạng rồi tự
nối lại; bấm ngẫu nhiên tiếp; A lưu trên server; hai người rời phiên. `NS_SCREEN_A` / `NS_SCREEN_B`: cỡ màn hình
của từng máy; `NS_TIMEOUT_MS`: giới hạn thời gian chạy (mặc định 5 phút, kịch bản này cần khoảng 3-4 phút).

```bash
NS_SV=/path/ninja-sv.jar NS_TIMEOUT_MS=1200000 NS_SCREEN_B=240x320 tools/test/run_duo.sh /tmp/ns/cur tools/test/scenarios/duo/a.txt tools/test/scenarios/duo/b.txt /tmp/ns/out/duo
```

Từ bước 2f, chơi mạng không ghi save chơi đơn của máy (`SaveGame.save`): lệnh "Lưu" và save tự động khi vào map
gửi snapshot lên server. Trạng thái lúc ở menu chính được chụp khi vào game và khôi phục khi quay về.

Lệnh kịch bản: xem đầu file `harness/TestHook.java.in` (lệnh `server` / `peer`: `harness/NetPeer.java.in`).

## Ghi chú

- Kịch bản `reg_town0` bấm cả phím mềm nên có thể chọn "Lưu và thoát": game kết thúc giữa chừng và log
  ghi `FAIL game thread stopped`. Điều này tất định, chỉ cần hai bản build giống nhau.
- Ảnh chụp lấy theo thời điểm thật nên khi máy quá tải có thể lệch một frame so với trace; nếu trace giống
  nhau mà ảnh khác, chạy lại kịch bản đó khi máy rảnh.
- Field chỉ có ở một trong hai bản build (vừa thêm / vừa xóa) không tính là khác biệt khi so dump; `tracediff.py`
  chỉ liệt kê tên chúng.
- Một số field bị loại khỏi trace vì được ghi từ luồng vẽ hoặc theo đồng hồ thật (`Hud.dirty`,
  `TileRenderer.parallax*`, `PlayTime`, `LoadingScreen`...), xem `NO_TRACE` trong hook.
