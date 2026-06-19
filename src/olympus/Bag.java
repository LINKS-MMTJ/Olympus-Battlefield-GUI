package olympus;

import java.util.Set;

/**
 * 可计数的多重集合（Bag）接口。
 * 允许同一元素多次出现并维护计数，与 Apache Commons Collections Bag 接口一致。
 * （复用实验6/7，未改动）
 */
interface Bag<E> {
    void add(E item);
    int getCount(E item);
    Set<E> uniqueSet();
    boolean isEmpty();
    int size();
}
