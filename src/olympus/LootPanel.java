package olympus;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 战利品统计面板 —— 深色主题 JTable 展示种类与数量。
 *
 * [v3新增] 第一列（战利品名）添加宝石图标渲染。
 */
class LootPanel extends GradientPanel {

    private final LootWarehouse warehouse;
    private final DefaultTableModel tableModel;
    private final JLabel totalLabel = new JLabel("合计：0 件");

    LootPanel(LootWarehouse warehouse) {
        super(Theme.PANEL_BG, Theme.NIGHT_BOT);
        this.warehouse = warehouse;
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        setLayout(new BorderLayout(10, 10));

        // ---- 标题 ----
        JLabel title = new JLabel("● 战利品仓库");
        title.setFont(Theme.yaHei(Font.BOLD, 20));
        title.setForeground(Theme.GOLD);
        add(title, BorderLayout.NORTH);

        // ---- 表格 ----
        String[] columns = {"战利品", "数量"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = styledTable(tableModel, new int[]{260, 100});

        // [v3新增] 战利品名列宝石图标渲染
        table.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected,
                    boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    t, value, isSelected, hasFocus, row, col);
                lbl.setIcon(Icons.gemIcon(Theme.GOLD_DEEP));
                lbl.setIconTextGap(8);
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
                return lbl;
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        // ---- 底部合计栏 ----
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        bottom.setOpaque(false);
        totalLabel.setFont(Theme.yaHei(Font.BOLD, 14));
        totalLabel.setForeground(Theme.TEXT);

        ThemedButton refreshButton = new ThemedButton(
            "刷新", Theme.GOLD_DEEP, new Color(150, 110, 30));
        refreshButton.setPreferredSize(new Dimension(90, 32));
        refreshButton.addActionListener(e -> refresh());

        bottom.add(totalLabel);
        bottom.add(refreshButton);
        add(bottom, BorderLayout.SOUTH);

        refresh();
    }

    /** 刷新表格：从仓库读取快照，按数量降序排列 */
    void refresh() {
        tableModel.setRowCount(0);
        Map<String, Integer> lootMap = warehouse.getAllLoot();
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(lootMap.entrySet());
        entries.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        int total = 0;
        for (Map.Entry<String, Integer> e : entries) {
            tableModel.addRow(new Object[]{ e.getKey(), e.getValue() });
            total += e.getValue();
        }
        if (entries.isEmpty()) {
            tableModel.addRow(new Object[]{ "（仓库空空如也，去战胜泰坦获取战利品吧）", 0 });
        }
        totalLabel.setText("合计：" + total + " 件    种类：" + entries.size());
    }

    /**
     * 构建深色主题通用表格。
     * 设置暗底亮字、金色表头、网格线颜色。
     */
    static JTable styledTable(DefaultTableModel model, int[] colWidths) {
        JTable table = new JTable(model);
        table.setRowHeight(30);
        table.setFont(Theme.yaHei(Font.PLAIN, 14));
        table.setForeground(Theme.TEXT);
        table.setBackground(new Color(20, 22, 42));
        table.setSelectionBackground(new Color(70, 90, 150));
        table.setSelectionForeground(Color.WHITE);
        table.setGridColor(Theme.LINE);
        table.setFillsViewportHeight(true);

        // 表头
        table.getTableHeader().setFont(Theme.yaHei(Font.BOLD, 14));
        table.getTableHeader().setBackground(new Color(34, 38, 68));
        table.getTableHeader().setForeground(Theme.GOLD);

        // 居中
        UI.centerColumns(table, model.getColumnCount());

        // 列宽
        for (int c = 0; c < colWidths.length && c < table.getColumnCount(); c++) {
            table.getColumnModel().getColumn(c).setPreferredWidth(colWidths[c]);
        }
        return table;
    }
}
