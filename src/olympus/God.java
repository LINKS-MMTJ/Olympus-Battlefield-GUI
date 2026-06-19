package olympus;

import java.util.Random;

/**
 * 神明实体类 —— 奥林匹斯诸神，按神力等级分级（高/中/低阶）。
 * 实现 Comparable 接口，按等级降序排列；基于名称判等。
 * （复用实验7，未改动）
 */
class God implements Comparable<God> {
    private final String name;
    private int hp;
    private final int maxHp;
    private final int attack;   // 攻击力上限（实际伤害 0~attack）
    private final int level;    // 神力等级 5~10

    public God(String name, int hp, int attack, int level) {
        this.name = name;
        this.hp = hp;
        this.maxHp = hp;
        this.attack = attack;
        this.level = level;
    }

    /** 拷贝构造：创建属性相同但 HP 独立的副本（每场战斗独立血量） */
    public God(God other) {
        this.name = other.name;
        this.hp = other.hp;
        this.maxHp = other.maxHp;
        this.attack = other.attack;
        this.level = other.level;
    }

    /** 攻击泰坦，造成 0~attack 随机伤害，返回实际伤害值（供 GUI 展示） */
    public int attack(Titan t) {
        int damage = new Random().nextInt(attack + 1);
        t.reduceHp(damage);
        return damage;
    }

    /** 受到伤害，扣减 HP（不低于 0） */
    public void reduceHp(int damage) {
        hp -= damage;
        if (hp < 0) hp = 0;
    }

    /** 恢复满血 */
    public void healFull() {
        hp = maxHp;
    }

    // ---- getter ----
    public String getName()   { return name; }
    public int    getHp()     { return hp; }
    public int    getMaxHp()  { return maxHp; }
    public int    getAttack() { return attack; }
    public int    getLevel()  { return level; }

    /** 阶位：高阶(Lv≥9) / 中阶(Lv7~8) / 低阶(Lv≤6) */
    public String getTier() {
        if (level >= 9) return "高阶";
        if (level >= 7) return "中阶";
        return "低阶";
    }

    /** 按等级降序排列，等级相同按名称升序 */
    @Override
    public int compareTo(God other) {
        int cmp = Integer.compare(other.level, this.level);
        return cmp != 0 ? cmp : this.name.compareTo(other.name);
    }

    /** 基于名称判等（同名神明视为同一神明） */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof God)) return false;
        return name.equals(((God) o).name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name + "[HP=" + hp + ", ATK=0~" + attack + ", Lv." + level + "]";
    }
}
