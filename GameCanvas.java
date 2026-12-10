import assets.*;
import core.app.*;
import core.combat.*;
import core.coop.*;
import core.debug.*;
import core.fx.*;
import core.input.*;
import core.item.*;
import core.map.*;
import core.monster.*;
import core.net.*;
import core.npc.*;
import core.player.*;
import core.quest.*;
import core.render.*;
import core.save.*;
import core.story.*;
import core.ui.*;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;

/**
 * Canvas chính của game (tên gốc khi bị làm rối: {@code b}). Chỉ còn vòng lặp {@link #run()}
 * (gọi cập nhật của các module trong {@code core.*} theo {@link GameState}), {@link #paint(Graphics)}
 * (gọi phần vẽ tương ứng) và nhận phím / chạm. Logic của từng phần nằm trong {@code core.*}:
 * nhân vật ({@code PlayerController}, {@code PlayerInput}), quái và boss ({@code MonsterAI},
 * {@code NinjaAI}, {@code BossAI}), bạn học và cô bé ({@code ClassmateAI}, {@code GirlAI}),
 * sát thương ({@code Combat}), cảnh diễn ({@code Cutscene}), lưu / tải ({@code SaveGame})...
 */
public final class GameCanvas extends Canvas implements Runnable {
    private static int frameDurationMs = 40;
    /** Chơi mạng, máy chạy chậm hơn server: số frame mô phỏng chạy bù tối đa trong một frame. */
    private static final int MAX_CATCH_UP = 4;
    private static GameCanvas instance;

    static {
        RiverMonster.part2OffsetX = -22;
        RiverMonster.part3OffsetX = 18;
        RiverMonster.part1OffsetX = -10;
        RiverMonster.part2OffsetY = -19;
        RiverMonster.part3OffsetY = -12;
        RiverMonster.part1OffsetY = -26;
        Skills.lightness = false;
        Skills.doubleJump = false;
        Skills.darts = false;
        Skills.burrow = false;
        Skills.motorbikeLicense = false;
        Skills.doubleStrength = false;
        Skills.dive = false;
        Skills.runOnWater = false;
        Skills.transform = false;
        Story.goldenBatQuestDone = false;
        Story.tonikuQuestDone = false;
        Story.girlWaiting = false;
        Story.girlOutingDone = false;
        Skills.tripleJump = false;
        Skills.dartsLevel2 = false;
        Skills.sprint = false;
        Skills.standOnWater = false;
        Skills.hide = false;
        Story.gameCompleted = false;
        Story.sakuraEscorting = false;
        Girl.following = false;
        Girl.mapId = -1;
        FinalBoss.damage = 500;
        FinalBoss.width = 60;
        FinalBoss.height = 60;
        RiverMonster.damage = 20;
        RiverMonster.height = 60;
        RiverMonster.width = 50;
        Dialogue.visible = false;
        Monsters.groupSpriteSets = null;
    }

    private static void updateTutorial() {
        if (++GameState.tick == 10000) {
            GameState.tick = 0;
        }

        MapEvent.update();
        if (!Cutscene.update()) {
            ClassmateAI.update();
            PlayerController.update();
            Dialogue.typeTick();
        }
    }

    public static void start() {
        GameCanvas canvas = new GameCanvas();
        App.canvas = canvas;
        MapEvent.update();
        Save.backgroundIndex = Save.getBackgroundIndex();
        Save.setBackgroundIndex(Save.backgroundIndex == 0 ? 1 : 0);
        LogoScreen.load();
        GameState.current = GameState.LOGO;
        (new Thread(canvas)).start();
    }

    public GameCanvas() {
        setFullScreenMode(true);
        System.gc();
        instance = this;
        Input.motorolaKeys = getKeyCode(Canvas.FIRE) == Input.MOTOROLA_CODE_FIRE;
        Viewport.screenWidth = getWidth();
        Viewport.screenHeight = getHeight();
        Viewport.screenCenterX = Viewport.screenWidth / 2;
        Viewport.screenCenterY = Viewport.screenHeight / 2;
        Input.clearHeld();
    }

    protected final void keyPressed(int keyCode) {
        // Chơi nhiều người: không có mã cheat (áp dụng ngay ở máy này, không qua bundle, sẽ làm trạng thái
        // các máy lệch nhau).
        int cheat = Coop.active ? CheatCodes.RESULT_NOT_TRIGGERED : CheatCodes.onKeyPressed(keyCode);
        if (cheat != CheatCodes.RESULT_NOT_TRIGGERED) {
            if (cheat == CheatCodes.RESULT_GAIN_EXP) {
                Combat.gainExp(CheatCodes.EXP_BONUS);
            }

            Hud.dirty = true;
        }

        keyCode = Input.normalizeKeyCode(keyCode);
        if (acceptsKey(keyCode)) {
            Input.keyDown(keyCode);
        }
    }

    /**
     * Trong cutscene chỉ nhận phím bắn (để đọc lời thoại). Bản gốc chặn cả khi hộp thông báo
     * (vd. "bị trọng thương", đóng bằng phím mềm) đang mở, nên chết trong cutscene là kẹt game.
     */
    private static boolean acceptsKey(int keyCode) {
        return !Cutscene.playing || GameState.current == GameState.MESSAGE || GameState.current == GameState.NET || keyCode == Input.CODE_FIRE
                || Coop.active && CoopUi.isOpen();
    }

    protected final void keyReleased(int keyCode) {
        keyCode = Input.normalizeKeyCode(keyCode);
        if (acceptsKey(keyCode)) {
            Input.keyUp(keyCode);
        }
    }

    protected final void paint(Graphics g) {
        try {
            switch (GameState.current) {
                case GameState.PLAYING:
                    WorldRenderer.draw(g);
                    if (Coop.active) {
                        CoopUi.draw(g);
                    }
                    return;
                case GameState.LOADING:
                    g.setColor(0);
                    g.fillRect(0, 0, Viewport.screenWidth, 21);
                    FontGraph.drawBold(g, "Loading... " + LoadingScreen.progress + "%", Viewport.screenWidth >> 1, 4, FontGraph.ALIGN_CENTER);
                    return;
                case GameState.MAIN_MENU:
                    MainMenu.draw(g);
                    return;
                case GameState.NET:
                    NetScreen.draw(g);
                    return;
                case GameState.LOGO:
                    LogoScreen.draw(g);
                    return;
                case GameState.GAME_MENU:
                    GameMenu.draw(g, Hud.weaponIcons[0]);
                    return;
                case GameState.WORLD_MAP:
                    WorldMap.draw(g, HeroSprites.heads[0], Hud.weaponIcons[0]);
                    return;
                case GameState.MESSAGE:
                    MessageBox.draw(g);
                    return;
                case GameState.INVENTORY:
                    InventoryScreen.drawWithHud(g);
                    return;
                case GameState.SHOP:
                    ShopScreen.drawWithHud(g);
                    return;
                case GameState.SETUP_PROMPT:
                    SetupPrompt.draw(g);
                    return;
                case GameState.TUTORIAL:
                    WorldRenderer.drawTutorial(g);
                    return;
                case GameState.UNUSED_12:
                    WorldRenderer.drawTutorial(g);
                    return;
                default:
                    return;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public final void run() {
        while (App.running) {
            long frameStart = System.currentTimeMillis();
            switch (GameState.current) {
                case GameState.PLAYING:
                    if (Coop.active) {
                        // Giao diện riêng của máy (menu, cửa hàng...): game không dừng. Mô phỏng chỉ chạy
                        // khi đã có bundle của frame (phím, lệnh của mọi người).
                        CoopUi.update();
                        if (NetSession.updatePlaying()) {
                            break;
                        }

                        if (CoopFeed.ready()) {
                            updatePlaying();
                            for (int i = 0; i < MAX_CATCH_UP && GameState.current == GameState.PLAYING && CoopFeed.behind() && CoopFeed.ready(); ++i) {
                                updatePlaying();
                            }
                        }
                    } else {
                        updatePlaying();
                    }
                    break;
                case GameState.LOADING:
                    if (LoadingScreen.progress < LoadingScreen.target) {
                        LoadingScreen.progress += 5;
                    }
                    break;
                case GameState.MAIN_MENU:
                    MainMenu.update();
                    break;
                case GameState.NET:
                    NetScreen.update();
                    break;
                case GameState.LOGO:
                    if (LogoScreen.update()) {
                        SetupPrompt.open();
                        GameState.current = GameState.SETUP_PROMPT;
                    }

                    Viewport.screenWidth = instance.getWidth();
                    Viewport.screenHeight = instance.getHeight();
                    break;
                case GameState.GAME_MENU:
                    updateGameMenu();
                    break;
                case GameState.WORLD_MAP:
                    if (WorldMap.update() == WorldMap.RESULT_CLOSE) {
                        TileRenderer.ensureMapImages();
                        GameState.current = GameState.PLAYING;
                    }
                    break;
                case GameState.MESSAGE:
                    switch (MessageBox.update()) {
                        case MessageBox.RESULT_LEFT:
                            MessageBox.onConfirmed();
                            break;
                        case MessageBox.RESULT_RIGHT:
                            if (MessageBox.type == MessageType.TRAVEL_CONFIRM) {
                                GameState.current = GameState.WORLD_MAP;
                            } else if (MessageBox.type == MessageType.SHOP_NOTICE) {
                                GameState.current = GameState.SHOP;
                            }
                            break;
                    }

                    Hud.dirty = true;
                    break;
                case GameState.INVENTORY:
                    InventoryScreen.update();
                    break;
                case GameState.SHOP:
                    switch (ShopScreen.update()) {
                        case ShopScreen.RESULT_CLOSE:
                            TileRenderer.ensureMapImages();
                            GameState.current = GameState.PLAYING;
                            Hud.dirty = true;
                            break;
                        case ShopScreen.RESULT_SWORD_PURCHASED:
                            ShopScreen.onSwordPurchased(Inventory.swordLevel);
                            break;
                    }
                    break;
                case GameState.SETUP_PROMPT:
                    if (SetupPrompt.done) {
                        SetupPrompt.image = null;
                        MainMenu.start();
                    }

                    SetupPrompt.update();
                    break;
                case GameState.TUTORIAL:
                    updateTutorial();
                    break;
                case GameState.UNUSED_12:
                    updateTutorial();
                    break;
            }

            // Chơi nhiều người: vẽ với nhân vật của máy này được nạp (HUD, nhân vật, menu). Không làm khi
            // đang nạp map: thread nạp map cũng đổi nhân vật được nạp.
            boolean drawMe = Coop.active && GameState.current != GameState.LOADING;
            if (drawMe) {
                PlayerSlots.select(Coop.me);
            }

            repaint();
            serviceRepaints();
            if (drawMe) {
                PlayerSlots.select(Coop.anchor);
            }

            while (System.currentTimeMillis() - frameStart < (long) frameDurationMs) {
                Thread.yield();
            }
        }

        if (NetSession.online()) {
            // Chơi mạng: save nằm trên server, không ghi save chơi đơn của máy.
            NetSession.onAppExit();
        } else {
            if (Coop.active) {
                Coop.beforeSaveAndExit();
            }

            SaveGame.save();
        }

        App.midlet.notifyDestroyed();
    }

    /** Một frame khi đang chơi: rời map ở mép, sự kiện / cutscene, lời thoại hoặc phím, rồi cập nhật camera, hiệu ứng, nhân vật, bạn học, quái, boss và đồ rơi. */
    private static void updatePlaying() {
        if (++GameState.tick == 10000) {
            GameState.tick = 0;
        }

        if (Coop.active && CoopFeed.apply()) {
            return;
        }

        if (Coop.active ? Coop.leaveAtEdge() : MapExits.leaveAtEdge()) {
            return;
        }

        MapEvent.update();
        Dialogue.typeTick();
        if (Cutscene.update()) {
            return;
        }

        if (!Settings.lowGraphics) {
            Sky.updateClouds(GameState.tick, Viewport.viewWidth);
        }

        if (Dialogue.visible && !(Coop.active && Coop.npcTalk)) {
            // Chơi nhiều người: sang trang khi mọi người đã nhấn phím bắn hoặc hết giờ (lời thoại của
            // cutscene đã được Cutscene.update xử lý).
            if (Coop.active ? !Cutscene.dialogueOpen() && CoopDialogue.step() : Input.pressed[Input.KEY_FIRE]) {
                Input.clearPressed();
                Dialogue.advance();
                if (Dialogue.isFinished()) {
                    Dialogue.visible = false;
                    QuestAction.onDialogueFinished();
                }
            }

            Hud.dirty = true;
        } else if (Coop.active) {
            Coop.updateInput();
        } else {
            PlayerInput.update();
        }

        if (Coop.active) {
            Coop.updateCameras();
        } else {
            Camera.update();
        }

        TileRenderer.updateVisibleRange();
        Crates.update();
        Motorbikes.update();
        if (Coop.active) {
            Coop.animateTeammateBikes();
        }

        FloatingText.update();
        WaterSplash.update(GameState.tick);
        Dust.update();
        Blood.update();

        Combat.updateDarts();

        if (Projectiles.update(Player.x, Player.y, Player.halfWidth, Player.halfHeight, Camera.x, Camera.y, Player.action == PlayerAction.ATTACK && Player.weapon == 0)) {
            Combat.damagePlayer(Projectiles.hitDamage, Projectiles.hitDirection);
        }

        Aura.update();

        if (ArcProjectiles.update(Player.x, Player.y, Player.halfWidth, Player.halfHeight, Camera.y)) {
            Combat.damagePlayer(ArcProjectiles.hitDamage, ArcProjectiles.hitDirection);
        }

        if (Coop.active) {
            Coop.hitTeammates();
        }

        GuideMarker.update();
        if (Coop.active) {
            Coop.updatePlayers();
        } else {
            PlayerController.update();
        }
        if (Coop.active) {
            Coop.updateGirl();
        } else {
            GirlAI.update();
        }
        ClassmateAI.update();
        Dog.update();

        MonsterAI.update();
        NinjaAI.update();
        if (Coop.active) {
            Coop.updateBosses();
        } else {
            BossAI.updateBoarBoss();
            BossAI.updateRiverMonster();
            BossAI.updateFinalBoss();
            if (Toniku.active) {
                ClassmateAI.updateTonikuFight();
            }
        }

        if (MoneyDrops.update(Player.x, Player.y, Player.height)) {
            Hud.dirty = true;
        }

        if (PotionDrops.update(Player.x, Player.y, Player.height)) {
            Hud.dirty = true;
        }

        QuestItem.update();
        if (Coop.active) {
            Coop.pickUpItems();
        }
        Notice.update();
    }

    /** Menu trong game: đóng, dùng vật phẩm, bản đồ, bật / tắt nhạc, lưu và thoát (chỉ khi đang đứng yên). */
    private static void updateGameMenu() {
        switch (GameMenu.update()) {
            case GameMenu.RESULT_CLOSE:
                UiFrame.release();
                TileRenderer.ensureMapImages();
                GameState.current = GameState.PLAYING;
                Hud.dirty = true;
                break;
            case GameMenu.ITEM_USE_ITEM:
                InventoryScreen.open();
                GameState.current = GameState.INVENTORY;
                break;
            case GameMenu.ITEM_WORLD_MAP:
                WorldMap.open(GameMap.id);
                GameState.current = GameState.WORLD_MAP;
                break;
            case GameMenu.ITEM_MUSIC:
                Sound.setEnabled(Sound.disabled, GameMap.id);
                break;
            case GameMenu.ITEM_SAVE_AND_EXIT:
                if (Player.action != PlayerAction.STAND) {
                    UiFrame.release();
                    TileRenderer.ensureMapImages();
                    MessageBox.show(MessageType.GAME_NOTICE);
                    MessageBox.setText("Bạn chỉ có thể lưu và thoát khi nhân vật đang đứng yên.");
                    MessageBox.y = Viewport.viewCenterY - 40;
                    GameState.current = GameState.MESSAGE;
                } else {
                    App.running = false;
                }
                break;
        }
    }
}
