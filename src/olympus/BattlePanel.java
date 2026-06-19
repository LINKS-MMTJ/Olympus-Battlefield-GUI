package olympus;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.Random;

/**
 * 单挑泰坦面板 —— 整合 BattleArena、控制按钮与战斗日志。
 *
 * [v3新增] 键盘快捷键：
 *   Space → 攻击
 *   A     → 开启/关闭自动战斗
 *   E     → 遭遇泰坦（在非战斗态生效）
 *   Esc   → 撤退（在战斗态生效）
 * [v3改动] 自动战斗回合间隔从 320ms 缩短为 240ms
 */
class BattlePanel extends GradientPanel {

    // ---- 共享数据 ----
    private final God[]       roster;
    private final LootWarehouse warehouse;
    private final BattleArchive archive;
    private final String[]    titanNames;
    private final String[]    lootTypes;

    // ---- 当前战斗状态 ----
    private God    currentGod;
    private Titan  currentTitan;
    private int    roundCounter;
    private boolean battleInProgress;
    private volatile boolean autoBattleActive;   // volatile 保证跨线程可见

    // ---- 子组件 ----
    private final BattleArena arena = new BattleArena();

    private final JComboBox<String> godComboBox     = new JComboBox<>();
    private final ThemedButton      encounterButton = new ThemedButton("遭遇泰坦", Theme.DIVINE, new Color(56, 96, 160));
    private final ThemedButton      attackButton    = new ThemedButton("攻击",     Theme.GOLD_DEEP, new Color(150, 110, 30));
    private final ThemedButton      autoButton      = new ThemedButton("自动战斗", new Color(110, 90, 160), new Color(70, 56, 120));
    private final ThemedButton      retreatButton   = new ThemedButton("撤退",     new Color(160, 70, 70), new Color(110, 44, 44));

    private final JTextArea logTextArea = new JTextArea();


    // ==================== 构造 ====================

    BattlePanel(God[] roster, LootWarehouse warehouse, BattleArchive archive,
                String[] titanNames, String[] lootTypes) {
        super(Theme.PANEL_BG, Theme.NIGHT_BOT);
        this.roster    = roster;
        this.warehouse = warehouse;
        this.archive   = archive;
        this.titanNames = titanNames;
        this.lootTypes  = lootTypes;

        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        setLayout(new BorderLayout(10, 10));

        // ---- 标题 ----
        JLabel title = new JLabel("◆ 单挑泰坦 —— 回合制对战", SwingConstants.CENTER);
        title.setFont(Theme.yaHei(Font.BOLD, 20));
        title.setForeground(Theme.GOLD);
        add(title, BorderLayout.NORTH);

        // ---- 中央：动画竞技场 ----
        add(arena, BorderLayout.CENTER);

        // ---- 底部：控制条 + 日志 ----
        JPanel bottomArea = new JPanel(new BorderLayout(8, 6));
        bottomArea.setOpaque(false);
        bottomArea.add(buildControlBar(), BorderLayout.NORTH);

        logTextArea.setEditable(false);
        logTextArea.setFont(Theme.yaHei(Font.PLAIN, 13));
        logTextArea.setBackground(new Color(16, 18, 34));
        logTextArea.setForeground(Theme.TEXT);
        logTextArea.setCaretColor(Theme.TEXT);
        logTextArea.setLineWrap(true);
        logTextArea.setWrapStyleWord(true);

        appendLog("  欢迎来到神域战场！选择一位神明，点击「遭遇泰坦」开战。\n");
        // [v3] 提示快捷键
        appendLog("  快捷键：Space=攻击  A=自动开关  E=遭遇泰坦  Esc=撤退\n\n");

        JScrollPane logScroll = new JScrollPane(logTextArea);
        logScroll.setPreferredSize(new Dimension(0, 110));
        logScroll.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Theme.LINE), "战斗日志",
            TitledBorder.DEFAULT_JUSTIFICATION,
            TitledBorder.DEFAULT_POSITION,
            Theme.yaHei(Font.BOLD, 13), Theme.TEXT_DIM));
        bottomArea.add(logScroll, BorderLayout.CENTER);
        add(bottomArea, BorderLayout.SOUTH);

        setBattleControlsEnabled(false);
        wireButtonEvents();
        // [v3新增] 注册键盘快捷键
        registerKeyboardShortcuts();
    }

    // ==================== UI 构建 ====================

    private JPanel buildControlBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));
        bar.setOpaque(false);

        // 填充下拉框
        for (God g : roster) {
            godComboBox.addItem(g.getName());
        }
        godComboBox.setFont(Theme.yaHei(Font.BOLD, 14));
        godComboBox.setForeground(Theme.GOLD);
        godComboBox.setBackground(new Color(40, 44, 80));
        godComboBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(120, 140, 185), 1),
            BorderFactory.createEmptyBorder(3, 8, 3, 8)));
        // 下拉列表渲染器（深底白字 + 选中蓝底）
        godComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);
                lbl.setFont(Theme.yaHei(Font.BOLD, 14));
                lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
                if (isSelected) {
                    lbl.setBackground(new Color(70, 100, 170));
                    lbl.setForeground(Color.WHITE);
                } else {
                    lbl.setBackground(new Color(30, 34, 60));
                    lbl.setForeground(Theme.TEXT);
                }
                return lbl;
            }
        });

        JLabel selectLabel = new JLabel("选择神明");
        selectLabel.setForeground(Theme.TEXT_DIM);
        selectLabel.setFont(Theme.yaHei(Font.BOLD, 13));

        bar.add(selectLabel);
        bar.add(godComboBox);
        bar.add(encounterButton);
        bar.add(attackButton);
        bar.add(autoButton);
        bar.add(retreatButton);
        return bar;
    }

    private void wireButtonEvents() {
        encounterButton.addActionListener(e -> safe(this::onEncounter));
        attackButton   .addActionListener(e -> safe(this::onAttack));
        autoButton     .addActionListener(e -> safe(this::onToggleAuto));
        retreatButton  .addActionListener(e -> safe(this::onRetreat));
    }

    // [v3新增]
    /** 注册全局键盘快捷键 */
    private void registerKeyboardShortcuts() {
        InputMap  im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("SPACE"), "attack");
        am.put("attack", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (battleInProgress && !arena.isAnimating()) onAttack();
            }
        });

        im.put(KeyStroke.getKeyStroke("A"), "auto");
        am.put("auto", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (battleInProgress) onToggleAuto();
            }
        });

        im.put(KeyStroke.getKeyStroke("E"), "encounter");
        am.put("encounter", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!battleInProgress) onEncounter();
            }
        });

        im.put(KeyStroke.getKeyStroke("ESCAPE"), "retreat");
        am.put("retreat", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (battleInProgress) onRetreat();
            }
        });
    }

    /** 统一异常处理，防止意外异常导致 UI 卡死 */
    private void safe(Runnable action) {
        try {
            action.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "操作发生异常：" + ex.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }


    // ==================== 战斗流程 ====================

    /** 遭遇泰坦：选取神明副本 + 随机泰坦，进入战斗状态 */
    private void onEncounter() {
        int idx = godComboBox.getSelectedIndex();
        if (idx < 0) {
            showInfo("请先在下拉框中选择一位神明！");
            return;
        }

        currentGod   = new God(roster[idx]);
        Random rand  = new Random();
        String tName = titanNames[rand.nextInt(titanNames.length)];
        currentTitan = new Titan(tName,
            rand.nextInt(301) + 300,    // HP: 300~600
            rand.nextInt(51)  + 15);    // ATK: 15~65

        roundCounter      = 0;
        battleInProgress  = true;

        arena.setFighters(currentGod, currentTitan);

        appendLog("════════════════════════════════════════\n");
        appendLog(String.format("【开战】%s (HP %d)  VS  %s (HP %d)\n",
            currentGod.getName(), currentGod.getMaxHp(),
            currentTitan.getName(), currentTitan.getMaxHp()));
        setBattleControlsEnabled(true);
    }

    /** 手动攻击：计算一回合计划并播放动画 */
    private void onAttack() {
        if (!battleInProgress || arena.isAnimating()) return;
        executeOneRound();
    }

    /** 切换自动战斗开关 */
    private void onToggleAuto() {
        if (!battleInProgress) return;
        autoBattleActive = !autoBattleActive;
        if (autoBattleActive) {
            autoButton.setText("停止自动");
            if (!arena.isAnimating()) {
                executeOneRound();
            }
        } else {
            autoButton.setText("自动战斗");
        }
    }

    /** 撤退：终止战斗（不计胜负） */
    private void onRetreat() {
        if (!battleInProgress) return;
        autoBattleActive = false;
        autoButton.setText("自动战斗");
        arena.abort();

        String name = (currentGod != null) ? currentGod.getName() : "神明";
        appendLog("  … " + name + " 选择撤退，本场战斗终止。\n");
        appendLog("════════════════════════════════════════\n");
        resetToIdle();
    }

    // ==================== 回合计算与动画播放 ====================

    /**
     * 计算一回合计划。
     * 注意：此处只计算伤害与死亡标记，不修改 entity HP。
     * HP 由 BattleArena 在命中瞬间调用 entity.reduceHp() 完成。
     */
    private BattleArena.RoundPlan computeRoundPlan() {
        BattleArena.RoundPlan plan = new BattleArena.RoundPlan();
        plan.round = ++roundCounter;
        Random rand = new Random();

        // 神明攻击
        plan.godDamage = rand.nextInt(currentGod.getAttack() + 1);
        int titanHpAfterHit = currentTitan.getHp() - plan.godDamage;

        plan.godHitLog = String.format("  第 %d 回合  %s 出击 → 对 %s 造成 %d 点伤害\n",
            plan.round, currentGod.getName(), currentTitan.getName(), plan.godDamage);

        if (titanHpAfterHit <= 0) {
            // 泰坦被击杀
            plan.titanDies  = true;
            plan.titanDamage = 0;
            plan.godDies    = false;
            plan.titanDiesLog = String.format("  ★ %s 轰然倒下！%s 获得胜利！\n",
                currentTitan.getName(), currentGod.getName());
        } else {
            // 泰坦存活 → 反击
            plan.titanDies = false;
            plan.titanDamage = rand.nextInt(currentTitan.getMaxAttack() + 1);
            plan.godDies = (currentGod.getHp() - plan.titanDamage) <= 0;

            plan.titanHitLog = String.format("  第 %d 回合  %s 反击 → 对 %s 造成 %d 点伤害\n",
                plan.round, currentTitan.getName(), currentGod.getName(), plan.titanDamage);
            if (plan.godDies) {
                plan.godDiesLog = String.format("  ✗ %s 力竭倒地，此战落败……\n", currentGod.getName());
            }
        }
        return plan;
    }

    /** 执行一个完整回合（计算计划 → 播放动画） */
    private void executeOneRound() {
        if (arena.isAnimating() || !battleInProgress) return;
        disableControlsDuringAnimation();

        BattleArena.RoundPlan plan = computeRoundPlan();
        arena.setLogCallback(this::appendLog);
        arena.playRound(plan, () -> onRoundAnimationDone(plan));
    }

    /** 一回合动画完成后处理：判定胜负/继续自动/恢复手动 */
    private void onRoundAnimationDone(BattleArena.RoundPlan plan) {
        if (plan.titanDies || plan.godDies) {
            concludeBattle(!plan.godDies);      // godWon = true if titanDies
        }
        // [v3改动] 自动间隔从 320ms 缩短到 240ms
        else if (autoBattleActive && battleInProgress) {
            Timer nextRoundTimer = new Timer(240, e -> {
                ((Timer) e.getSource()).stop();
                if (autoBattleActive && battleInProgress && !arena.isAnimating()) {
                    executeOneRound();
                } else if (battleInProgress) {
                    setBattleControlsEnabled(true);
                }
            });
            nextRoundTimer.setRepeats(false);
            nextRoundTimer.start();
        }
        else if (battleInProgress) {
            setBattleControlsEnabled(true);
        }
    }

    /** 战斗结束：记录战果，延迟后重置 */
    private void concludeBattle(boolean godWon) {
        battleInProgress = false;
        autoBattleActive = false;
        autoButton.setText("自动战斗");

        if (godWon) {
            archive.recordWin(currentGod.getName());
            String loot = lootTypes[new Random().nextInt(lootTypes.length)];
            warehouse.addLoot(loot);
            appendLog(String.format("  ★ 战利品入库：%s   |   %s 累计胜场：%d\n",
                loot, currentGod.getName(), archive.getWins(currentGod.getName())));
            appendLog("  （切换至「战利品」「战绩」可查看最新统计）\n");
        } else {
            appendLog("  泰坦全身而退，神域暂安。\n");
        }
        appendLog("════════════════════════════════════════\n");

        // 延迟 900ms 重置，让玩家看到结果
        Timer resetTimer = new Timer(900, e -> {
            ((Timer) e.getSource()).stop();
            resetToIdle();
        });
        resetTimer.setRepeats(false);
        resetTimer.start();
    }

    /** 重置为未开战状态 */
    private void resetToIdle() {
        battleInProgress = false;
        currentGod  = null;
        currentTitan = null;
        arena.clearFighters();
        setBattleControlsEnabled(false);
    }


    // ==================== 控件状态管理 ====================

    private void setBattleControlsEnabled(boolean inBattle) {
        encounterButton.setEnabled(!inBattle);
        godComboBox.setEnabled(!inBattle);
        attackButton.setEnabled(inBattle);
        autoButton.setEnabled(inBattle);
        retreatButton.setEnabled(inBattle);
        autoButton.setText("自动战斗");       // 复位文字
    }

    /** 动画期间禁用手动攻击，但保留自动开关和撤退 */
    private void disableControlsDuringAnimation() {
        encounterButton.setEnabled(false);
        godComboBox.setEnabled(false);
        attackButton.setEnabled(false);
        autoButton.setEnabled(true);
        retreatButton.setEnabled(true);
    }

    // ==================== 日志与弹窗 ====================

    private void appendLog(String text) {
        logTextArea.append(text);
        logTextArea.setCaretPosition(logTextArea.getDocument().getLength());
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(this, msg, "提示", JOptionPane.INFORMATION_MESSAGE);
    }

    /** 窗口关闭时清理（回收自动战斗线程/定时器） */
    void cleanup() {
        autoBattleActive = false;
        arena.abort();
    }
}
