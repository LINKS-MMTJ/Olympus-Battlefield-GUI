package olympus;

import java.util.Random;

/**
 * 泰坦实体类 —— 神域边境游荡的泰坦残部。
 * （复用实验7，未改动）
 */
class Titan {
    private final String name;
    private int hp;
    private final int maxHp;
    private final int maxAttack;  // 攻击力上限（实际反击伤害 0~maxAttack）

    public Titan(String name, int hp, int maxAttack) {
        this.name = name;
        this.hp = hp;
        this.maxHp = hp;
        this.maxAttack = maxAttack;
    }

    /** 反击神明，造成 0~maxAttack 随机伤害，返回实际伤害值 */
    public int attack(God g) {
        int damage = new Random().nextInt(maxAttack + 1);
        g.reduceHp(damage);
        return damage;
    }

    /** 受到伤害，扣减 HP（不低于 0） */
    public void reduceHp(int damage) {
        hp -= damage;
        if (hp < 0) hp = 0;
    }

    // ---- getter ----
    public String getName()     { return name; }
    public int    getHp()       { return hp; }
    public int    getMaxHp()    { return maxHp; }
    public int    getMaxAttack(){ return maxAttack; }

    @Override
    public String toString() {
        return name + "[HP=" + hp + ", ATK=0~" + maxAttack + "]";
    }
}
