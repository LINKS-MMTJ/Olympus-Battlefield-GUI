package olympus;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 战绩排行面板 —— 深色主题 JTable 按胜场降序展示。
 * 第一行渲染金牌图标；底部显示 MVP。
 */
class ArchivePanel extends GradientPanel {

    private final BattleArchive archive;
    private final DefaultTableModel tableModel;
    private final JLabel mvpLabel = new JLabel("★ 全场 MVP：暂无");

    ArchivePanel(BattleArchive archive) {
        super(Theme.PANEL_BG, Theme.NIGHT_BOT);
        this.archive = archive;
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        setLayout(new BorderLayout(10, 10));

        // ---- 标题 ----
        JLabel title = new JLabel("▲ 战绩排行");
        title.setFont(Theme.yaHei(Font.BOLD, 20));
        title.setForeground(Theme.GOLD);
        add(title, BorderLayout.NORTH);

        // ---- 表格 ----
        String[] columns = {"排名", "神明", "胜场"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = LootPanel.styledTable(tableModel, new int[]{80, 200, 100});

        // 神明列：第一名显示金牌图标
        table.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected,
                    boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    t, value, isSelected, hasFocus, row, col);
                if (row == 0) {
                    lbl.setIcon(Icons.medalIcon(Theme.GOLD));
                } else {
                    lbl.setIcon(null);
                }
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
                lbl.setIconTextGap(8);
                return lbl;
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        // ---- 底部 MVP ----
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        bottom.setOpaque(false);
        mvpLabel.setFont(Theme.yaHei(Font.BOLD, 15));
        mvpLabel.setForeground(Theme.GOLD);

        ThemedButton refreshButton = new ThemedButton(
            "刷新", Theme.GOLD_DEEP, new Color(150, 110, 30));
        refreshButton.setPreferredSize(new Dimension(90, 32));
        refreshButton.addActionListener(e -> refresh());

        bottom.add(mvpLabel);
        bottom.add(refreshButton);
        add(bottom, BorderLayout.SOUTH);

        refresh();
    }

    /** 刷新表格：读取快照，按胜场降序排列并计算排名 */
    void refresh() {
        tableModel.setRowCount(0);
        Map<String, Integer> records = archive.getAllRecords();
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(records.entrySet());
        entries.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        int rank = 1;
        for (Map.Entry<String, Integer> e : entries) {
            tableModel.addRow(new Object[]{ rank++, e.getKey(), e.getValue() });
        }
        if (entries.isEmpty()) {
            tableModel.addRow(new Object[]{ "—", "（暂无战绩，快去战胜泰坦吧）", 0 });
        }
        mvpLabel.setText("★ 全场 MVP：" + archive.getMVP());
    }
}
