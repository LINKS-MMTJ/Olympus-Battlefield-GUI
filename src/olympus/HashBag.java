package olympus;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 基于 HashMap 的 Bag 接口实现 —— 内部维护「元素 → 出现次数」的映射。
 * （复用实验6/7，未改动）
 */
class HashBag<E> implements Bag<E> {
    private final Map<E, Integer> map = new HashMap<>();

    @Override
    public void add(E item) {
        map.put(item, map.getOrDefault(item, 0) + 1);
    }

    @Override
    public int getCount(E item) {
        return map.getOrDefault(item, 0);
    }

    @Override
    public Set<E> uniqueSet() {
        return map.keySet();
    }

    @Override
    public boolean isEmpty() {
        return map.isEmpty();
    }

    @Override
    public int size() {
        int total = 0;
        for (int count : map.values()) {
            total += count;
        }
        return total;
    }
}
