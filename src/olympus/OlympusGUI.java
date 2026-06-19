package olympus;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 主窗口 —— 侧边导航栏 + CardLayout 内容区 + 底部状态栏。
 * 后台「神域守护者」守护线程定期巡视并更新状态栏（演示守护线程与 EDT 安全更新）。
 *
 * 入口：public static void main(String[] args)
 */
public class OlympusGUI extends JFrame {

    // ==================== 全局常量（神明 / 泰坦 / 战利品数据） ====================

    private static final Object[][] GOD_DATA = {
        {"宙斯",       1000, 70, 10},
        {"波塞冬",     900,  65, 9},
        {"雅典娜",     850,  60, 9},
        {"哈迪斯",     950,  70, 9},
        {"赫拉",       750,  50, 8},
        {"阿波罗",     800,  55, 8},
        {"阿耳忒弥斯", 780,  60, 8},
        {"阿瑞斯",     820,  75, 7},
        {"赫尔墨斯",   600,  45, 6},
        {"赫菲斯托斯", 650,  50, 6},
        {"狄俄尼索斯", 680,  40, 5},
    };

    private static final String[] TITAN_NAMES = {
        "克洛诺斯(Cronus)",     "俄刻阿诺斯(Oceanus)",   "许珀里翁(Hyperion)",
        "伊阿珀托斯(Iapetus)",  "科俄斯(Coeus)",         "克瑞俄斯(Crius)",
        "忒亚(Theia)",          "谟涅摩绪涅(Mnemosyne)"
    };

    private static final String[] LOOT_TYPES = {
        "雷霆碎片", "远古锁链", "泰坦之血", "奥林匹斯银币"
    };

    // ==================== 共享资源 ====================

    private final LootWarehouse warehouse = new LootWarehouse();
    private final BattleArchive archive   = new BattleArchive();
    private final God[] roster;

    // ==================== UI 组件 ====================

    private final JLabel statusLabel = new JLabel(" 神域战场已就绪");
    private Thread        guardianThread;
    private BattlePanel   battlePanel;
    private LootPanel     lootPanel;
    private ArchivePanel  archivePanel;
    private CardLayout    cardLayout;
    private JPanel        contentPane;
    private final List<NavButton> navButtonList = new ArrayList<>();

    // ==================== 构造 ====================

    public OlympusGUI() {
        super("奥林匹斯神域战场 —— v4 太空版（实验8）");

        // ---- 初始化神明数组（按等级降序排列） ----
        roster = new God[GOD_DATA.length];
        for (int i = 0; i < GOD_DATA.length; i++) {
            Object[] d = GOD_DATA[i];
            roster[i] = new God((String) d[0], (int) d[1], (int) d[2], (int) d[3]);
        }
        Arrays.sort(roster);

        // ---- 窗口基础属性 ----
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 680);
        setMinimumSize(new Dimension(880, 580));
        setLocationRelativeTo(null);

        // ---- 根面板：夜空渐变背景 ----
        GradientPanel root = new GradientPanel(Theme.NIGHT_TOP, Theme.NIGHT_BOT);
        root.setLayout(new BorderLayout(0, 0));
        setContentPane(root);

        // ---- 左侧导航栏 ----
        root.add(buildSidebar(), BorderLayout.WEST);

        // ---- 中央内容区（CardLayout 切换） ----
        this.cardLayout  = new CardLayout();
        this.contentPane = new JPanel(cardLayout);
        contentPane.setOpaque(false);

        battlePanel   = new BattlePanel(roster, warehouse, archive, TITAN_NAMES, LOOT_TYPES);
        lootPanel     = new LootPanel(warehouse);
        archivePanel  = new ArchivePanel(archive);

        contentPane.add(new GodRosterPanel(roster), "roster");
        contentPane.add(battlePanel,                "battle");
        contentPane.add(lootPanel,                  "loot");
        contentPane.add(archivePanel,               "archive");

        root.add(contentPane, BorderLayout.CENTER);

        // ---- 底部状态栏 ----
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
            BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        statusLabel.setFont(Theme.yaHei(Font.PLAIN, 12));
        statusLabel.setForeground(Theme.TEXT_DIM);
        root.add(statusLabel, BorderLayout.SOUTH);

        // ---- 初始化：切换到名册页 ----
        switchTo("roster");

        // ---- 启动守护线程 ----
        startGuardian();

        // ---- 窗口关闭时回收资源 ----
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopGuardian();
                if (battlePanel != null) {
                    battlePanel.cleanup();
                }
            }
        });
    }

    // ==================== 侧边导航栏 ====================

    private JPanel buildSidebar() {
        GradientPanel sidebar = new GradientPanel(
            new Color(16, 18, 36), new Color(12, 14, 30));
        sidebar.setPreferredSize(new Dimension(184, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(18, 0, 18, 0));

        // Logo
        JLabel logo = new JLabel("⚡ 奥林匹斯", SwingConstants.CENTER);
        logo.setFont(Theme.yaHei(Font.BOLD, 20));
        logo.setForeground(Theme.GOLD);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub  = new JLabel("神域战场 v4", SwingConstants.CENTER);
        sub.setFont(Theme.yaHei(Font.PLAIN, 12));
        sub.setForeground(Theme.TEXT_DIM);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        sidebar.add(logo);
        sidebar.add(Box.createVerticalStrut(2));
        sidebar.add(sub);
        sidebar.add(Box.createVerticalStrut(22));

        // 导航按钮
        addNavButton(sidebar, "诸神名册", "roster",   Icons::roster);
        addNavButton(sidebar, "单挑泰坦", "battle",   Icons::battle);
        addNavButton(sidebar, "战利品库", "loot",     Icons::loot);
        addNavButton(sidebar, "战绩排行", "archive",  Icons::archive);

        sidebar.add(Box.createVerticalGlue());

        // [v3] 底部快捷键提示
        JLabel hint = new JLabel(
            "<html><div style='text-align:center;'>快捷键<br/>"
            + "Space 攻击  |  A 自动<br/>"
            + "E 遭遇  |  Esc 撤退</div></html>",
            SwingConstants.CENTER);
        hint.setFont(Theme.yaHei(Font.PLAIN, 11));
        hint.setForeground(Theme.TEXT_DIM);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebar.add(hint);

        return sidebar;
    }

    private void addNavButton(JPanel parent, String label, String key,
                              NavButton.IconPainter icon) {
        NavButton btn = new NavButton(label, icon);
        btn.addActionListener(e -> switchTo(key));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(184, 56));
        parent.add(btn);
        navButtonList.add(btn);
        parent.add(Box.createVerticalStrut(6));
    }

    // ==================== 页面切换 ====================

    private void switchTo(String key) {
        cardLayout.show(contentPane, key);

        // 更新导航按钮选中态
        for (NavButton btn : navButtonList) {
            btn.setActive(false);
        }
        int idx;
        switch (key) {
            case "roster":  idx = 0; break;
            case "battle":  idx = 1; break;
            case "loot":    idx = 2; break;
            case "archive": idx = 3; break;
            default:        idx = -1;
        }
        if (idx >= 0 && idx < navButtonList.size()) {
            navButtonList.get(idx).setActive(true);
        }

        // 自动刷新数据面板
        if ("loot".equals(key))    lootPanel.refresh();
        if ("archive".equals(key)) archivePanel.refresh();
    }

    // ==================== 守护线程（演示多线程） ====================

    /**
     * 启动「神域守护者」守护线程。
     * 每 2 秒通过 SwingUtilities.invokeLater 安全更新状态栏文字。
     */
    private void startGuardian() {
        guardianThread = new Thread(() -> {
            int tick = 0;
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(2000);
                    tick++;
                    final int n = tick;
                    SwingUtilities.invokeLater(() ->
                        statusLabel.setText(
                            " 神域守护者巡视 #" + n + " —— 神域边境秩序正常")
                    );
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "神域守护者");
        guardianThread.setDaemon(true);   // 守护线程：所有用户线程结束后自动终止
        guardianThread.start();
    }

    private void stopGuardian() {
        if (guardianThread != null) {
            guardianThread.interrupt();
        }
    }

    // ==================== 入口 ====================

    /**
     * 程序主入口。
     * 在事件分发线程（EDT）上构建并显示主窗口。
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // 使用系统原生外观，边缘贴合系统风格
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // 回退到默认跨平台外观，不影响功能
            }
            new OlympusGUI().setVisible(true);
        });
    }
}
