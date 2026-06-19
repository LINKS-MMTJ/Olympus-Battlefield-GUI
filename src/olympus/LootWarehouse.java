package olympus;

import java.util.HashMap;
import java.util.Map;

/**
 * 战利品仓库 —— 多线程共享资源。
 * 底层使用 HashBag 统计战利品，所有读写方法以 synchronized 保护，保证并发安全。
 * （复用实验7，未改动）
 */
class LootWarehouse {
    private final Bag<String> bag = new HashBag<>();

    public synchronized void addLoot(String item) {
        bag.add(item);
    }

    public synchronized boolean isEmpty() {
        return bag.isEmpty();
    }

    /** 返回「战利品 → 数量」快照，供 GUI 安全读取 */
    public synchronized Map<String, Integer> getAllLoot() {
        Map<String, Integer> result = new HashMap<>();
        for (String item : bag.uniqueSet()) {
            result.put(item, bag.getCount(item));
        }
        return result;
    }
}
