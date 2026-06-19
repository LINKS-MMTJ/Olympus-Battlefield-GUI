package olympus;

import java.util.HashMap;
import java.util.Map;

/**
 * 战绩档案 —— 多线程共享资源。
 * 底层使用 HashMap<String,Integer> 存储「神明名称 → 胜场数」，
 * 所有读写方法以 synchronized 保护，保证并发安全。
 * （复用实验7，未改动）
 */
class BattleArchive {
    private final Map<String, Integer> records = new HashMap<>();

    /** 记录一次胜利 */
    public synchronized void recordWin(String godName) {
        records.put(godName, records.getOrDefault(godName, 0) + 1);
    }

    /** 查询某神明胜场 */
    public synchronized int getWins(String godName) {
        return records.getOrDefault(godName, 0);
    }

    public synchronized boolean isEmpty() {
        return records.isEmpty();
    }

    /** 返回「神明 → 胜场」快照 */
    public synchronized Map<String, Integer> getAllRecords() {
        return new HashMap<>(records);
    }

    /** 获取胜场最高的 MVP（无记录返回"暂无"） */
    public synchronized String getMVP() {
        if (records.isEmpty()) return "暂无";
        String mvp = null;
        int max = -1;
        for (Map.Entry<String, Integer> e : records.entrySet()) {
            if (e.getValue() > max) {
                max = e.getValue();
                mvp = e.getKey();
            }
        }
        return mvp + "（" + max + " 胜）";
    }
}
