package olympus;

import javax.swing.*;
import java.awt.*;

/**
 * 诸神名册面板 —— 以 4 列卡片网格展示全部 11 位神明。
 */
class GodRosterPanel extends GradientPanel {

    GodRosterPanel(God[] roster) {
        super(Theme.PANEL_BG, Theme.NIGHT_BOT);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        setLayout(new BorderLayout(8, 10));

        // ---- 标题行 ----
        JLabel title = new JLabel("奥林匹斯诸神名册");
        title.setFont(Theme.yaHei(Font.BOLD, 20));
        title.setForeground(Theme.GOLD);

        JLabel subtitle = new JLabel("共 " + roster.length + " 位神明，按神力阶位排布");
        subtitle.setFont(Theme.yaHei(Font.PLAIN, 12));
        subtitle.setForeground(Theme.TEXT_DIM);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(subtitle, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ---- 卡片网格（4 列自适应行数） ----
        JPanel grid = new JPanel(new GridLayout(0, 4, 14, 14));
        grid.setOpaque(false);
        for (God g : roster) {
            grid.add(new GodCard(g));
        }

        JScrollPane scrollPane = new JScrollPane(grid);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        // ---- 阶位图例 ----
        add(buildLegend(), BorderLayout.SOUTH);
    }

    private JPanel buildLegend() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 4));
        panel.setOpaque(false);
        panel.add(legendChip("高阶 Lv.9~10", Theme.GOLD));
        panel.add(legendChip("中阶 Lv.7~8",  Theme.DIVINE));
        panel.add(legendChip("低阶 Lv.5~6",  new Color(120, 200, 130)));
        return panel;
    }

    private JLabel legendChip(String text, Color color) {
        JLabel chip = new JLabel("  " + text + "  ");
        chip.setOpaque(true);
        chip.setBackground(new Color(color.getRed(), color.getGreen(), color.getBlue(), 60));
        chip.setForeground(color);
        chip.setFont(Theme.yaHei(Font.PLAIN, 12));
        chip.setBorder(BorderFactory.createLineBorder(color, 1));
        return chip;
    }
}
