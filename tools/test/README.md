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

Lệnh kịch bản: xem đầu file `harness/TestHook.java.in`.

## Ghi chú

- Kịch bản `reg_town0` bấm cả phím mềm nên có thể chọn "Lưu và thoát": game kết thúc giữa chừng và log
  ghi `FAIL game thread stopped`. Điều này tất định, chỉ cần hai bản build giống nhau.
- Một số field bị loại khỏi trace vì được ghi từ luồng vẽ hoặc theo đồng hồ thật (`Hud.dirty`,
  `TileRenderer.parallax*`, `PlayTime`, `LoadingScreen`...), xem `NO_TRACE` trong hook.
