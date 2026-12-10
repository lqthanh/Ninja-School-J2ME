package core.coop;

import core.monster.BoarBoss;
import core.monster.FinalBoss;
import core.monster.Monsters;
import core.monster.NinjaStats;
import core.monster.Ninjas;
import core.monster.RiverMonster;
import core.npc.Toniku;

/**
 * HP kẻ địch khi chơi nhiều người: HP (và HP tối đa) của quái, ninja, boss và Toniku nhân với số
 * người chơi, sát thương giữ nguyên. Đổi số người thì HP được quy đổi theo tỉ lệ còn lại.
 *
 * <p>Ngoài lúc chơi nhiều người, và trong save, HP luôn là HP gốc (như chơi đơn): HP được nhân khi
 * bắt đầu chơi / nạp map xong, và quy về HP gốc khi rời map, lưu và thoát hoặc quay về chơi đơn.
 */
public final class EnemyHp {
    private EnemyHp() {
    }

    /** Quy đổi HP mọi kẻ địch từ {@code from} người sang {@code to} người, giữ tỉ lệ HP còn lại. */
    public static void rescale(int from, int to) {
        if (from == to) {
            return;
        }

        for (int i = 0; i < Monsters.count; ++i) {
            Monsters.hp[i] = convert(Monsters.hp[i], from, to);
            Monsters.maxHp[i] = convert(Monsters.maxHp[i], from, to);
        }

        for (int i = 0; i < Ninjas.count; ++i) {
            Ninjas.hp[i] = convert(Ninjas.hp[i], from, to);
        }

        BoarBoss.hp = convert(BoarBoss.hp, from, to);
        BoarBoss.maxHp = convert(BoarBoss.maxHp, from, to);
        RiverMonster.hp = convert(RiverMonster.hp, from, to);
        RiverMonster.maxHp = convert(RiverMonster.maxHp, from, to);
        FinalBoss.hp = convert(FinalBoss.hp, from, to);
        FinalBoss.maxHp = convert(FinalBoss.maxHp, from, to);
        Toniku.hp = convert(Toniku.hp, from, to);
        Toniku.maxHp = convert(Toniku.maxHp, from, to);
    }

    /** HP gốc (chơi một người) ứng với HP {@code hp} hiện tại. */
    public static int base(int hp) {
        return convert(hp, PlayerSlots.players, 1);
    }

    /** Ninja thứ {@code i} vừa hồi sinh với HP gốc: nhân với số người chơi. */
    public static void onNinjaRespawn(int i) {
        Ninjas.hp[i] *= PlayerSlots.players;
    }

    /** HP tối đa của ninja loại {@code type} (dùng cho thanh máu). */
    public static int ninjaMaxHp(int type) {
        return NinjaStats.maxHp[type] * PlayerSlots.players;
    }

    /** {@code hp * to / from}, làm tròn lên để kẻ địch còn sống (HP > 0) không thành đã bị hạ. */
    private static int convert(int hp, int from, int to) {
        return hp <= 0 ? hp : (hp * to + from - 1) / from;
    }
}
