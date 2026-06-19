package olympus;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * 动画竞技场 —— 自绘战场场景 + 回合动画状态机。
 *
 * 驱动方式：javax.swing.Timer（16ms ≈ 62fps），所有状态更新均发生在
 * 事件分发线程（EDT），天然线程安全，无需手动 invokeLater。
 *
 * 动画阶段序列（一次完整回合）：
 *   GOD_LUNGE → GOD_IMPACT → (若泰坦未死) TITAN_LUNGE → TITAN_IMPACT
 *   → (若一方阵亡) OUTCOME → IDLE
 *
 * [v3增强] 相比 v2 新增/改动：
 *   - 星点闪烁（每帧 alpha 正弦波动）
 *   - 浮游尘埃粒子（缓慢飘浮，增强氛围）
 *   - 命中冲击波扩散环（从命中点扩散的椭圆光环）
 *   - 屏幕边缘闪白覆盖（命中瞬间全屏微闪）
 *   - HP 血条平滑插值（0.32 速率滑向目标值）
 *   - 攻击冲刺拖尾粒子（GOD_LUNGE / TITAN_LUNGE 阶段产生）
 *   - 第 N 回合计数器
 *   - 神殿剪影预缓存（避免每帧重建 GeneralPath）
 *   - GOD_IMPACT / TITAN_IMPACT 阶段缩短为 16 帧（原 22 帧）
 *
 * [v4新增] 太空背景：星云光晕、巨行星（环纹+光环）、动态宇宙飞船、深空渐变
 */
class BattleArena extends JPanel {

    /** 动画阶段枚举 */
    enum Phase {
        IDLE,
        GOD_LUNGE, GOD_IMPACT,      // 神明冲刺 → 命中
        TITAN_LUNGE, TITAN_IMPACT,  // 泰坦冲刺 → 反击命中
        OUTCOME                      // 胜负结果动画
    }

    // ---- 阶段状态机 ----
    private Phase phase = Phase.IDLE;
    private int phaseTick;          // 当前阶段已过 tick 数
    private int phaseDuration;      // 当前阶段总 tick 数
    private boolean animating;
    private Runnable onComplete;    // 动画序列结束回调（由 BattlePanel 设置）
    private Consumer<String> logCallback = s -> {};

    // ---- 当前战斗者引用（由 BattlePanel 设置） ----
    private God currentGod;
    private Titan currentTitan;

    // ---- 回合计划（由 BattlePanel 计算） ----
    private RoundPlan activePlan;

    // ---- HP 显示（目标值 + 平滑插值后的显示值） ----
    // [v3] 改为 float 显示值，每帧向目标值插值
    private float targetGodHp, targetTitanHp;
    private float displayGodHp, displayTitanHp;

    // ---- 动画变形状态 ----
    private float godOffsetX, titanOffsetX;   // 冲刺偏移
    private float godShakeX, titanShakeX;     // 受击抖动
    private int   godFlashFrames, titanFlashFrames; // 受击闪白剩余帧数
    private float godAlpha = 1f, titanAlpha = 1f;   // 淡出透明度
    private float godScale = 1f, titanScale = 1f;   // 缩放

    // ---- 胜负动画 ----
    private boolean isVictory;
    private String  victoryText;
    private float   victoryTextAlpha;

    // ---- 回合计数（[v3新增] 显示于竞技场顶部） ----
    private int roundNumber;

    // ---- 粒子 / 飘字 / 冲击波环 ----
    private final List<float[]> burstParticles = new ArrayList<>();   // {x, y, vx, vy, life, maxLife, size, r, g, b}
    private final List<float[]> damageTexts   = new ArrayList<>();   // {x, y, vy, life, maxLife, value, r, g, b}
    // [v3新增] 冲击波扩散环 {x, y, radius, life, maxLife, r, g, b}
    private final List<float[]> hitRings      = new ArrayList<>();

    // ---- [v3新增] 屏幕闪白 ----
    private float screenFlashAlpha;
    private Color screenFlashColor = Color.WHITE;

    // ---- [v3新增] 浮游尘埃粒子 {x, y, vx, vy, life, maxLife, size, alpha} ----
    private final List<float[]> dustMotes = new ArrayList<>();

    // ---- [v3新增] 星点闪烁计数器 ----
    private int twinkleTick;

    // ---- [v4] 太空飞船系统 {x, y, vx, vy, size, type, phase} ----
    // type: 0=UFO飞碟  1=战斗机  2=巡洋舰
    private final List<float[]> spaceShips = new ArrayList<>();

    // ---- 静态星点列表（构造时生成，避免高频随机） ----
    private final List<int[]> starPositions = new ArrayList<>();

    // ---- 动画定时器（javax.swing.Timer 在 EDT 上触发） ----
    private final Timer animTimer = new Timer(16, e -> tick());

    // 用于随机数但避免每帧 new Random()
    private final Random rng = new Random(42);

    // ==================== 构造与初始化 ====================

    BattleArena() {
        setOpaque(false);
        setPreferredSize(new Dimension(720, 420));
        // 生成 100 颗静态星点（太空场景需要更多星星）
        for (int i = 0; i < 100; i++) {
            starPositions.add(new int[]{
                rng.nextInt(1000),        // 相对横坐标比例（0~999/1000）
                rng.nextInt(1000),        // 全屏覆盖（原来只覆盖上方70%）
                rng.nextInt(3) + 1        // 星点大小（1~3px）
            });
        }
        // [v4] 初始化 6 艘宇宙飞船
        initSpaceShips();
        // [v3新增] 预填充 14 粒浮游尘埃
        for (int i = 0; i < 14; i++) {
            spawnDust(true);
        }
    }

    /** [v4] 初始化宇宙飞船——不同速度/方向/类型，产生丰富的动态太空场景 */
    private void initSpaceShips() {
        spaceShips.clear();
        // UFO 飞碟：缓慢水平漂移 + 上下浮动
        spaceShips.add(new float[]{100, 60, 0.6f, 0.05f, 28, 0, rng.nextFloat()*10});
        spaceShips.add(new float[]{500, 300, -0.5f, -0.03f, 24, 0, rng.nextFloat()*10});
        // 战斗机：快速水平/斜向掠过
        spaceShips.add(new float[]{200, 120, 2.5f, -0.1f, 16, 1, rng.nextFloat()*10});
        spaceShips.add(new float[]{600, 350, -3.0f, 0.15f, 14, 1, rng.nextFloat()*10});
        // 巡洋舰：缓慢斜向航行
        spaceShips.add(new float[]{400, 80, 0.25f, 0.12f, 42, 2, rng.nextFloat()*10});
        spaceShips.add(new float[]{50, 260, 0.35f, -0.08f, 36, 2, rng.nextFloat()*10});
    }

    // ==================== 对外接口 ====================

    /** 遭遇战斗时设定两位战斗者并初始化显示 */
    void setFighters(God god, Titan titan) {
        this.currentGod = god;
        this.currentTitan = titan;
        targetGodHp   = displayGodHp   = god.getMaxHp();
        targetTitanHp = displayTitanHp = titan.getMaxHp();
        resetAnimState();
        victoryText = null;
        victoryTextAlpha = 0;
        roundNumber = 0;
        repaint();
    }

    /** 清空战斗者（撤退 / 战终后） */
    void clearFighters() {
        currentGod = null;
        currentTitan = null;
        resetAnimState();
        victoryText = null;
        victoryTextAlpha = 0;
        burstParticles.clear();
        damageTexts.clear();
        hitRings.clear();       // [v3]
        screenFlashAlpha = 0;   // [v3]
        roundNumber = 0;
        stopTimer();
        repaint();
    }

    void setLogCallback(Consumer<String> cb) {
        this.logCallback = cb;
    }

    boolean isAnimating() {
        return animating;
    }

    /** 播放一回合的完整动画序列 */
    void playRound(RoundPlan plan, Runnable onComplete) {
        this.activePlan = plan;
        this.onComplete = onComplete;
        this.animating  = true;
        this.roundNumber = plan.round;   // [v3] 记录当前回合号
        enterPhase(Phase.GOD_LUNGE, 18);
        startTimer();
    }

    /** 中止当前动画（撤退 / 窗口关闭），不触发 onComplete 回调 */
    void abort() {
        stopTimer();
        phase = Phase.IDLE;
        animating = false;
        onComplete = null;
        activePlan = null;
        burstParticles.clear();
        damageTexts.clear();
        hitRings.clear();       // [v3]
        screenFlashAlpha = 0;   // [v3]
        resetAnimState();
        repaint();
    }

    // ==================== 动画计时器控制 ====================

    private void startTimer() {
        if (!animTimer.isRunning()) {
            animTimer.start();
        }
    }

    private void stopTimer() {
        if (animTimer.isRunning()) {
            animTimer.stop();
        }
    }

    private void enterPhase(Phase p, int duration) {
        phase = p;
        phaseTick = 0;
        phaseDuration = duration;
    }

    private void resetAnimState() {
        godOffsetX  = titanOffsetX  = 0;
        godShakeX   = titanShakeX   = 0;
        godFlashFrames = titanFlashFrames = 0;
        godAlpha    = titanAlpha    = 1f;
        godScale    = titanScale    = 1f;
    }


    // ==================== 动画主循环 tick() ====================

    private void tick() {
        // [v3新增] 闪烁帧计数器
        twinkleTick++;

        // [v3新增] 屏幕闪白衰减
        if (screenFlashAlpha > 0) {
            screenFlashAlpha = Math.max(0f, screenFlashAlpha - 0.016f);
        }

        // [v3] HP 平滑插值（每帧向目标值移动 32%，产生滑落动画效果）
        displayGodHp   += (targetGodHp   - displayGodHp)   * 0.32f;
        displayTitanHp += (targetTitanHp - displayTitanHp) * 0.32f;
        // 接近目标时直接吸附，避免微小浮点误差
        if (Math.abs(targetGodHp   - displayGodHp)   < 0.5f) displayGodHp   = targetGodHp;
        if (Math.abs(targetTitanHp - displayTitanHp) < 0.5f) displayTitanHp = targetTitanHp;

        // ---- 阶段状态机 ----
        if (phase != Phase.IDLE) {
            phaseTick++;
            double progress = (double) phaseTick / phaseDuration;
            switch (phase) {
                case GOD_LUNGE:
                    // 神明冲刺前突（正弦曲线弹性位移）
                    godOffsetX = (float) (Math.sin(progress * Math.PI) * 70);
                    // [v3新增] 每 3 tick 产生一枚拖尾粒子
                    if (phaseTick % 3 == 0) {
                        spawnTrailParticle(figureX(true) + godOffsetX, figureCY(),
                            new float[]{255, 230, 140});
                    }
                    if (phaseTick >= phaseDuration) {
                        enterPhase(Phase.GOD_IMPACT, 16);   // [v3改动] 22→16
                        applyGodImpact();
                    }
                    break;

                case GOD_IMPACT:
                    // 泰坦受击抖动（幅度渐变衰减）
                    titanShakeX = (float) ((rng.nextDouble() - 0.5) * 12 * (1 - progress));
                    if (phaseTick >= phaseDuration) {
                        titanShakeX = 0;
                        if (activePlan.titanDies) {
                            isVictory   = true;
                            victoryText = "胜  利";
                            enterPhase(Phase.OUTCOME, 70);
                        } else {
                            enterPhase(Phase.TITAN_LUNGE, 18);
                        }
                    }
                    break;

                case TITAN_LUNGE:
                    // 泰坦反击冲刺（向左移动）
                    titanOffsetX = (float) (-Math.sin(progress * Math.PI) * 70);
                    // [v3新增] 泰坦拖尾粒子
                    if (phaseTick % 3 == 0) {
                        spawnTrailParticle(figureX(false) + titanOffsetX, figureCY(),
                            new float[]{220, 90, 80});
                    }
                    if (phaseTick >= phaseDuration) {
                        enterPhase(Phase.TITAN_IMPACT, 16); // [v3改动] 22→16
                        applyTitanImpact();
                    }
                    break;

                case TITAN_IMPACT:
                    // 神明受击抖动
                    godShakeX = (float) ((rng.nextDouble() - 0.5) * 12 * (1 - progress));
                    if (phaseTick >= phaseDuration) {
                        godShakeX = 0;
                        if (activePlan.godDies) {
                            isVictory   = false;
                            victoryText = "败  北";
                            enterPhase(Phase.OUTCOME, 70);
                        } else {
                            finishSequence();
                        }
                    }
                    break;

                case OUTCOME:
                    // [v3] 胜负动画：胜者脉冲放大 → 执行 finishSequence 后才结束
                    performOutcomeAnimation(progress);
                    if (phaseTick >= phaseDuration) {
                        finishSequence();
                    }
                    break;

                default:
                    break;
            }
        }

        // ---- 各子系统更新 ----
        if (godFlashFrames   > 0) godFlashFrames--;
        if (titanFlashFrames > 0) titanFlashFrames--;
        updateBurstParticles();
        updateDamageTexts();
        updateHitRings();      // [v3]
        updateDustMotes();     // [v3]
        updateSpaceShips();    // [v4] 飞船运动

        repaint();

        // 若无动画且粒子全部消散，停止定时器以节约 CPU
        if (phase == Phase.IDLE
            && burstParticles.isEmpty()
            && damageTexts.isEmpty()
            && hitRings.isEmpty()
            && screenFlashAlpha <= 0) {
            stopTimer();
        }
    }

    // ==================== 命中逻辑 ====================

    /** 神明命中泰坦：扣减 HP、播放特效、记录日志 */
    private void applyGodImpact() {
        currentTitan.reduceHp(activePlan.godDamage);
        targetTitanHp = currentTitan.getHp();          // [v3] 目标 HP（显示值平滑滑向此值）
        titanFlashFrames = 7;

        float hitX = figureX(false), hitY = figureCY();
        spawnBurst(hitX, hitY, new float[]{255, 230, 120});           // 金色粒子爆裂
        spawnHitRing(hitX, hitY, new float[]{255, 230, 120});         // [v3] 冲击波扩散环
        spawnDamageText(hitX, hitY - 30, activePlan.godDamage,        // 伤害数字上浮
            new float[]{255, 220, 110});
        screenFlashAlpha = 0.18f;                                      // [v3] 屏幕微闪
        screenFlashColor = new Color(255, 230, 140);

        logCallback.accept(activePlan.godHitLog);
        if (activePlan.titanDies) {
            logCallback.accept(activePlan.titanDiesLog);
        }
    }

    /** 泰坦反击命中神明：扣减 HP、播放特效、记录日志 */
    private void applyTitanImpact() {
        currentGod.reduceHp(activePlan.titanDamage);
        targetGodHp = currentGod.getHp();              // [v3] 目标 HP
        godFlashFrames = 7;

        float hitX = figureX(true), hitY = figureCY();
        spawnBurst(hitX, hitY, new float[]{220, 90, 80});            // 红色粒子爆裂
        spawnHitRing(hitX, hitY, new float[]{220, 90, 80});          // [v3] 冲击波
        spawnDamageText(hitX, hitY - 30, activePlan.titanDamage,
            new float[]{255, 120, 110});
        screenFlashAlpha = 0.15f;                                      // [v3]
        screenFlashColor = new Color(200, 60, 60);

        logCallback.accept(activePlan.titanHitLog);
        if (activePlan.godDies) {
            logCallback.accept(activePlan.godDiesLog);
        }
    }

    /** [v3] 胜负动画：胜者脉冲放大、败者淡出缩小 */
    private void performOutcomeAnimation(double progress) {
        if (isVictory) {
            titanAlpha = (float) Math.max(0f, 1f - progress);
            titanScale = (float) (1f - 0.25 * progress);
            godScale   = (float) (1f + 0.12 * Math.sin(progress * Math.PI * 3));
        } else {
            godAlpha   = (float) Math.max(0f, 1f - progress);
            godScale   = (float) (1f - 0.25 * progress);
            titanScale = (float) (1f + 0.12 * Math.sin(progress * Math.PI * 3));
        }
        victoryTextAlpha = (float) Math.min(1f, progress * 4f);
    }

    /** 动画序列完成：回到 IDLE、触发回调 */
    private void finishSequence() {
        phase = Phase.IDLE;
        animating = false;
        victoryText      = null;
        victoryTextAlpha = 0;
        Runnable cb = onComplete;
        onComplete  = null;
        activePlan  = null;
        resetAnimState();
        if (cb != null) {
            cb.run();
        }
    }


    // ==================== 粒子系统 ====================

    /** [v3新增] 冲刺拖尾粒子（小而短命） */
    private void spawnTrailParticle(float x, float y, float[] rgb) {
        burstParticles.add(new float[]{
            x, y,
            (rng.nextFloat() - 0.5f) * 2f,
            (rng.nextFloat() - 0.8f) * 3f - 1f,
            6 + rng.nextInt(6),     // life
            12,                      // maxLife
            2 + rng.nextFloat() * 2f,// size
            rgb[0], rgb[1], rgb[2]
        });
    }

    /** 命中粒子爆裂（多方向扩散） */
    private void spawnBurst(float x, float y, float[] rgb) {
        for (int i = 0; i < 18; i++) {
            double angle = rng.nextDouble() * Math.PI * 2;
            double speed = 2 + rng.nextDouble() * 4;
            float life = 28 + rng.nextInt(14);
            burstParticles.add(new float[]{
                x, y,
                (float) (Math.cos(angle) * speed),
                (float) (Math.sin(angle) * speed - 1),
                life,                  // life
                life + 2,              // maxLife > life，确保 alpha 在 [0,1] 范围内
                2 + rng.nextFloat() * 3f, // size
                rgb[0], rgb[1], rgb[2]
            });
        }
    }

    /** 伤害数字上浮 */
    private void spawnDamageText(float x, float y, int damage, float[] rgb) {
        damageTexts.add(new float[]{
            x, y,
            -1.4f,          // 上浮速度
            46,              // life
            46,              // maxLife
            damage,          // 实际伤害值
            rgb[0], rgb[1], rgb[2]
        });
    }

    /** [v3新增] 冲击波扩散环 */
    private void spawnHitRing(float x, float y, float[] rgb) {
        hitRings.add(new float[]{
            x, y,
            0,               // 初始半径
            28,              // life
            28,              // maxLife
            rgb[0], rgb[1], rgb[2]
        });
    }

    private void updateBurstParticles() {
        Iterator<float[]> it = burstParticles.iterator();
        while (it.hasNext()) {
            float[] p = it.next();
            p[0] += p[2];    // x += vx
            p[1] += p[3];    // y += vy
            p[3] += 0.25f;   // 重力加速度
            p[4] -= 1;       // life--
            if (p[4] <= 0) it.remove();
        }
    }

    private void updateDamageTexts() {
        Iterator<float[]> it = damageTexts.iterator();
        while (it.hasNext()) {
            float[] t = it.next();
            t[1] += t[2];        // y += vy
            t[2] *= 0.96f;       // 速度衰减
            t[3] -= 1;           // life--
            if (t[3] <= 0) it.remove();
        }
    }

    /** [v3新增] 更新冲击波环（半径增大 + 生命衰减） */
    private void updateHitRings() {
        Iterator<float[]> it = hitRings.iterator();
        while (it.hasNext()) {
            float[] r = it.next();
            r[2] += 1.2f;    // 半径增大
            r[3] -= 1;       // life--
            if (r[3] <= 0) it.remove();
        }
    }


    // ==================== [v3新增] 浮游尘埃粒子 ====================

    private void spawnDust(boolean randomY) {
        float x = rng.nextFloat() * getWidth();
        float y = randomY ? rng.nextFloat() * getHeight() : getHeight() + 10;
        float life = 80 + rng.nextInt(60);
        dustMotes.add(new float[]{
            x, y,
            (rng.nextFloat() - 0.5f) * 0.4f,   // vx（缓慢水平漂移）
            -0.3f - rng.nextFloat() * 0.5f,     // vy（缓慢上升）
            life,                    // life
            life,                    // maxLife = life，确保 alpha 在 [0,1] 范围内
            1.2f + rng.nextFloat() * 2f,        // size
            30 + rng.nextInt(20)                // alpha
        });
    }

    private void updateDustMotes() {
        Iterator<float[]> it = dustMotes.iterator();
        while (it.hasNext()) {
            float[] d = it.next();
            d[0] += d[2];
            d[1] += d[3];
            d[4] -= 1;                           // life--
            if (d[4] <= 0 || d[1] < -20) it.remove();
        }
        // 保持 14 粒恒定数量
        while (dustMotes.size() < 14) {
            spawnDust(true);
        }
    }


    // ==================== 坐标计算 ====================

    private float figureX(boolean isGod) {
        if (getWidth() <= 0) return isGod ? 200 : 500;
        return isGod ? getWidth() * 0.28f : getWidth() * 0.72f;
    }
    private float figureCY() {
        return getHeight() > 0 ? getHeight() * 0.60f : 250;
    }
    private float figureSize() {
        return Math.max(90f, Math.min(150f, getHeight() * 0.34f));
    }


    // ==================== 绘制 paintComponent ====================

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        // ---- [v4] 深空背景 ----
        g2.setPaint(new GradientPaint(0, 0, new Color(8, 10, 28), 0, h, new Color(2, 2, 12)));
        g2.fillRect(0, 0, w, h);

        // ---- [v4] 星云光晕（大范围彩色径向渐变，营造深空气氛） ----
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(w*0.30f, h*0.45f), h*0.7f,
                new float[]{0f, 1f},
                new Color[]{ new Color(40, 30, 80, 45), new Color(40, 30, 80, 0) }));
        g2.fill(new Ellipse2D.Float(w*0.10f, h*0.10f, w*0.6f, h*0.8f));
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(w*0.75f, h*0.30f), h*0.5f,
                new float[]{0f, 1f},
                new Color[]{ new Color(20, 50, 80, 45), new Color(20, 50, 80, 0) }));
        g2.fill(new Ellipse2D.Float(w*0.55f, h*0.05f, w*0.4f, h*0.6f));

        // ---- 星点闪烁（全屏覆盖，太空场景星点更密集） ----
        for (int i = 0; i < starPositions.size(); i++) {
            int[] star = starPositions.get(i);
            int sx = star[0] * w / 1000;
            int sy = star[1] * h / 1000;   // [v4] 全屏分布
            float flicker = (float) (Math.sin(twinkleTick * 0.04 + i * 0.7) * 0.35 + 0.65);
            int alpha = (int) (flicker * 180);
            g2.setColor(new Color(255, 255, 255, alpha));
            g2.fill(new Ellipse2D.Float(sx, sy, star[2], star[2]));
        }

        // ---- [v4] 巨型行星（右上角，带纹理环纹） ----
        drawPlanet(g2, w * 0.83f, h * 0.22f, h * 0.18f);

        // ---- [v4] 宇宙飞船（绘制在所有背景之上、战斗者之下） ----
        for (float[] ship : spaceShips) {
            drawSpaceShip(g2, ship);
        }

        // ---- 战斗者 ----
        float figSize = figureSize();
        float figCY   = figureCY();
        String tier   = (currentGod != null) ? currentGod.getTier() : "中阶";

        if (currentGod != null) {
            drawHpBar(g2, figureX(true), 28, 230,
                displayGodHp, currentGod.getMaxHp(), currentGod.getName(), Theme.DIVINE);
            drawFigure(g2,
                figureX(true)  + godOffsetX  + godShakeX,
                figCY,
                figSize,
                true, godAlpha, godScale, godFlashFrames, tier);
        }
        if (currentTitan != null) {
            drawHpBar(g2, figureX(false), 28, 230,
                displayTitanHp, currentTitan.getMaxHp(), currentTitan.getName(), Theme.TITAN_RED);
            drawFigure(g2,
                figureX(false) + titanOffsetX + titanShakeX,
                figCY,
                figSize,
                false, titanAlpha, titanScale, titanFlashFrames, "");
        }

        // ---- [v3] 回合计数器 ----
        if (roundNumber > 0) {
            g2.setColor(Theme.TEXT_DIM);
            g2.setFont(Theme.yaHei(Font.BOLD, 16));
            UI.centerH(g2, "第 " + roundNumber + " 回合", w / 2f, 24);
        }
        // 未战斗提示
        if (currentGod == null && currentTitan == null) {
            g2.setColor(Theme.TEXT_DIM);
            g2.setFont(Theme.yaHei(Font.PLAIN, 16));
            UI.centerH(g2, "选择神明并点击「遭遇泰坦」开启战斗", w / 2f, h / 2f);
        }

        // ---- [v3] 浮游尘埃 ----
        for (float[] dust : dustMotes) {
            float a = Math.max(0f, Math.min(1f, dust[4] / dust[5]));   // 防御性夹紧，防止值越界
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(new Color(210, 220, 255, (int) (dust[7] * a)));
            g2.fill(new Ellipse2D.Float(
                dust[0] - dust[6] / 2f, dust[1] - dust[6] / 2f, dust[6], dust[6]));
        }
        g2.setComposite(AlphaComposite.SrcOver);

        // ---- 粒子爆裂 ----
        for (float[] p : burstParticles) {
            float a = Math.max(0f, Math.min(1f, p[4] / p[5]));   // 夹紧防止越界
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(new Color((int) p[7], (int) p[8], (int) p[9]));
            g2.fill(new Ellipse2D.Float(
                p[0] - p[6] / 2f, p[1] - p[6] / 2f, p[6], p[6]));
        }
        g2.setComposite(AlphaComposite.SrcOver);

        // ---- [v3] 冲击波扩散环 ----
        for (float[] ring : hitRings) {
            float a = Math.max(0f, Math.min(1f, ring[3] / ring[4]));   // 夹紧防止越界
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(new Color((int) ring[5], (int) ring[6], (int) ring[7], (int) (a * 180)));
            g2.setStroke(new BasicStroke(Math.max(1.2f, 4f * a),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Ellipse2D.Float(
                ring[0] - ring[2], ring[1] - ring[2] * 0.5f, ring[2] * 2, ring[2]));
        }
        g2.setComposite(AlphaComposite.SrcOver);

        // ---- 伤害飘字 ----
        for (float[] t : damageTexts) {
            float a = Math.max(0f, Math.min(1f, t[3] / t[5]));   // 夹紧防止越界
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(new Color((int) t[6], (int) t[7], (int) t[8]));
            g2.setFont(Theme.yaHei(Font.BOLD, 26));
            UI.centerH(g2, "-" + ((int) t[4]), t[0], t[1]);
        }
        g2.setComposite(AlphaComposite.SrcOver);

        // ---- 胜负文字 ----
        if (victoryText != null) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, victoryTextAlpha));
            g2.setFont(Theme.yaHei(Font.BOLD, 72));
            Color rc = isVictory ? Theme.GOLD : Theme.TITAN_RED;
            // 光晕层
            g2.setColor(new Color(rc.getRed(), rc.getGreen(), rc.getBlue(), 70));
            UI.centerH(g2, victoryText, w / 2f + 3, h / 2f + 27);
            // 主体层
            g2.setColor(rc);
            UI.centerH(g2, victoryText, w / 2f, h / 2f);
            g2.setComposite(AlphaComposite.SrcOver);
        }

        // ---- [v3] 屏幕闪白覆盖（最上层） ----
        if (screenFlashAlpha > 0) {
            g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, screenFlashAlpha));
            g2.setColor(screenFlashColor);
            g2.fillRect(0, 0, w, h);
        }

        g2.dispose();
    }


    // ==================== 子绘制方法 ====================

    // ==================== [v4] 宇宙飞船系统 ====================

    /** [v4] 更新所有飞船位置：按速度移动 + 穿越屏幕边界回绕 + UFO 浮动 */
    private void updateSpaceShips() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        for (float[] ship : spaceShips) {
            ship[0] += ship[2];          // x += vx
            ship[1] += ship[3];          // y += vy
            ship[6] += 0.05f;            // 动画相位递进
            // 穿越边界回绕
            float margin = ship[4] * 3f;
            if (ship[2] > 0 && ship[0] > w + margin) ship[0] = -margin;
            if (ship[2] < 0 && ship[0] < -margin) ship[0] = w + margin;
            if (ship[3] > 0 && ship[1] > h + margin) ship[1] = -margin;
            if (ship[3] < 0 && ship[1] < -margin) ship[1] = h + margin;
            // UFO 类型额外上下浮动
            if (ship[5] == 0) ship[1] += (float) Math.sin(ship[6] * 2.5) * 0.35f;
        }
    }

    /** [v4] 按类型分发飞船绘制 */
    private void drawSpaceShip(Graphics2D g, float[] ship) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float phase = ship[6];
        switch ((int) ship[5]) {
            case 0: drawUFO(g2, ship[0], ship[1], ship[4], phase); break;
            case 1: drawFighter(g2, ship[0], ship[1], ship[4], phase, ship[2], ship[3]); break;
            case 2: drawCruiser(g2, ship[0], ship[1], ship[4], phase); break;
        }
        g2.dispose();
    }

    /** [v4] 绘制 UFO 飞碟：宽扁碟身 + 半球舱盖 + 底部旋转光点 + 引擎光晕 */
    private void drawUFO(Graphics2D g, float cx, float cy, float s, float phase) {
        float sx = s * 1.5f, sy = s * 0.3f;
        // 碟身
        g.setPaint(new GradientPaint(cx, cy - sy, new Color(110, 115, 130), cx, cy + sy, new Color(55, 58, 70)));
        g.fill(new Ellipse2D.Float(cx - sx, cy - sy, sx * 2, sy * 2));
        g.setColor(new Color(170, 175, 185, 80)); g.setStroke(new BasicStroke(1.2f));
        g.draw(new Ellipse2D.Float(cx - sx, cy - sy, sx * 2, sy * 2));
        // 舱盖
        g.setPaint(new GradientPaint(cx, cy - sy * 2f, new Color(140, 195, 235, 200), cx, cy, new Color(90, 140, 190, 150)));
        g.fill(new Ellipse2D.Float(cx - s * 0.5f, cy - s * 0.75f, s, s * 0.65f));
        // 底部旋转光点
        for (int i = -3; i <= 3; i++) {
            float px = cx + i * s * 0.38f;
            float lightP = (float) (phase * 3f + i * 0.9f);
            int a = 100 + (int) (90 * Math.sin(lightP));
            g.setColor(new Color(120, 220, 255, Math.max(0, Math.min(255, a))));
            g.fill(new Ellipse2D.Float(px - 2.5f, cy + sy * 0.15f, 5, 5));
        }
        // 引擎光晕
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
        g.setPaint(new RadialGradientPaint(cx, cy + sy, s * 0.65f,
                new float[]{0f, 1f}, new Color[]{new Color(100, 220, 255, 140), new Color(100, 220, 255, 0)}));
        g.fill(new Ellipse2D.Float(cx - s * 0.7f, cy, s * 1.4f, s * 0.5f));
        g.setComposite(AlphaComposite.SrcOver);
    }

    /** [v4] 绘制战斗机：三角机身 + 尾焰光晕（朝向运动方向） */
    private void drawFighter(Graphics2D g, float cx, float cy, float s, float phase, float vx, float vy) {
        float angle = (float) Math.atan2(vy, vx);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.rotate(angle, cx, cy);
        // 机身
        g2.setColor(new Color(185, 190, 200));
        Path2D body = new Path2D.Float();
        body.moveTo(cx + s * 0.8f, cy);                      // 机头
        body.lineTo(cx - s * 0.5f, cy - s * 0.32f);          // 左翼
        body.lineTo(cx - s * 0.35f, cy);
        body.lineTo(cx - s * 0.5f, cy + s * 0.32f);          // 右翼
        body.closePath();
        g2.fill(body);
        g2.setColor(new Color(210, 215, 220, 140)); g2.setStroke(new BasicStroke(1f)); g2.draw(body);
        // 尾焰
        float flameAlpha = 0.6f + 0.3f * (float) Math.sin(phase * 6);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, flameAlpha));
        g2.setPaint(new RadialGradientPaint(cx - s * 0.45f, cy, s * 0.35f,
                new float[]{0f, 1f}, new Color[]{new Color(255, 160, 70, 200), new Color(255, 80, 20, 0)}));
        g2.fill(new Ellipse2D.Float(cx - s * 0.7f, cy - s * 0.15f, s * 0.45f, s * 0.3f));
        g2.setComposite(AlphaComposite.SrcOver);
        g2.dispose();
    }

    /** [v4] 绘制巡洋舰：长船体 + 舰桥 + 天线 + 尾部引擎光晕 */
    private void drawCruiser(Graphics2D g, float cx, float cy, float s, float phase) {
        // 主船体
        g.setPaint(new GradientPaint(cx - s, 0, new Color(100, 105, 120), cx + s, 0, new Color(145, 150, 165)));
        g.fill(new RoundRectangle2D.Float(cx - s * 1.1f, cy - s * 0.16f, s * 2.2f, s * 0.32f, 8, 8));
        g.setColor(new Color(170, 175, 185, 90)); g.setStroke(new BasicStroke(1f));
        g.draw(new RoundRectangle2D.Float(cx - s * 1.1f, cy - s * 0.16f, s * 2.2f, s * 0.32f, 8, 8));
        // 舰桥
        g.setPaint(new GradientPaint(cx, cy - s * 0.4f, new Color(110, 155, 200, 200), cx, cy, new Color(80, 120, 170, 160)));
        g.fill(new RoundRectangle2D.Float(cx - s * 0.2f, cy - s * 0.38f, s * 0.6f, s * 0.26f, 5, 5));
        // 天线
        g.setColor(new Color(190, 195, 205)); g.setStroke(new BasicStroke(1.3f));
        g.draw(new Line2D.Float(cx + s * 0.1f, cy - s * 0.38f, cx + s * 0.25f, cy - s * 0.6f));
        g.fill(new Ellipse2D.Float(cx + s * 0.23f, cy - s * 0.64f, 4, 4));
        // 引擎光晕
        float ga = 0.5f + 0.35f * (float) Math.sin(phase * 3.5f);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ga));
        g.setPaint(new RadialGradientPaint(cx + s * 1.15f, cy, s * 0.3f,
                new float[]{0f, 1f}, new Color[]{new Color(110, 190, 255, 180), new Color(110, 190, 255, 0)}));
        g.fill(new Ellipse2D.Float(cx + s * 0.95f, cy - s * 0.13f, s * 0.35f, s * 0.26f));
        g.setComposite(AlphaComposite.SrcOver);
    }

    /** [v4] 绘制太空行星：径向渐变球体 + 多层环纹 + 可选光环 */
    private void drawPlanet(Graphics2D g, float cx, float cy, float r) {
        // 星体
        g.setPaint(new RadialGradientPaint(cx, cy, r,
                new float[]{0f, 0.65f, 1f},
                new Color[]{new Color(190, 150, 100), new Color(145, 105, 55), new Color(55, 35, 20)}));
        g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        // 环纹（模拟木星/土星条纹）
        for (int i = 0; i < 5; i++) {
            float by = cy - r * 0.55f + i * r * 0.24f;
            float bw = (float) (Math.cos((by - cy) / r * Math.PI / 2.2) * r * 0.92);
            g.setStroke(new BasicStroke(3.5f + i * 1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(210, 175, 108, 75 + i * 16));
            g.draw(new Line2D.Float(cx - bw, by, cx + bw, by));
        }
        // 光环（倾斜椭圆）
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(200, 180, 150, 65));
        g.draw(new Ellipse2D.Float(cx - r * 1.5f, cy - r * 0.15f, r * 3f, r * 0.4f));
        g.setColor(new Color(180, 155, 130, 50));
        g.setStroke(new BasicStroke(3f));
        g.draw(new Ellipse2D.Float(cx - r * 1.4f, cy - r * 0.10f, r * 2.8f, r * 0.3f));
    }

    /** 绘制一位战斗者形象（位移 + 缩放 + 透明度 + 闪白） */
    private void drawFigure(Graphics2D g, float cx, float cy, float size,
            boolean isGod, float alpha, float scale, int flashFrames, String tier) {
        if (alpha <= 0.01f) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(cx, cy);
        g2.scale(scale, scale);
        g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        float flash = (flashFrames > 0) ? flashFrames / 7f : 0f;
        if (isGod) {
            // [v3改动] 传入 tier，使不同阶位神明法袍颜色不同
            Figures.drawGod(g2, size, flash,
                tier.isEmpty() ? "中阶" : tier);
        } else {
            Figures.drawTitan(g2, size, flash);
        }
        g2.dispose();
    }

    /** 绘制 HP 血条（圆角矩形 + 渐变填充 + 文字覆盖） */
    private void drawHpBar(Graphics2D g, float cx, float topY, float barWidth,
            float hp, int maxHp, String name, Color accent) {
        float barH = 16;
        float barX = cx - barWidth / 2f;
        float barY = topY + 12;

        // 名称
        g.setFont(Theme.yaHei(Font.BOLD, 15));
        g.setColor(Theme.TEXT);
        UI.centerH(g, name, cx, topY - 4);

        // 背景槽
        g.setColor(new Color(18, 20, 36, 220));
        g.fill(new RoundRectangle2D.Float(barX, barY, barWidth, barH, 8, 8));

        // HP 填充（按当前比例）
        float ratio = (maxHp <= 0) ? 0f : Math.max(0f, hp / maxHp);
        if (ratio > 0f) {
            Color fillColor = UI.hpColor((int) hp, maxHp);
            g.setPaint(new GradientPaint(
                barX, 0, fillColor, barX + barWidth, 0, fillColor.brighter()));
            g.fill(new RoundRectangle2D.Float(barX, barY, barWidth * ratio, barH, 8, 8));
        }

        // 边框
        g.setColor(accent);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new RoundRectangle2D.Float(barX, barY, barWidth, barH, 8, 8));

        // 数值文字
        g.setColor(Theme.TEXT);
        g.setFont(Theme.yaHei(Font.PLAIN, 12));
        UI.centerH(g, ((int) hp) + " / " + maxHp, cx, barY + barH - 4);
    }


    // ==================== 内部数据类：回合计划 ====================

    /**
     * 一回合战斗计划（由 BattlePanel 计算，BattleArena 据此播放动画）。
     * 包含双方伤害、死亡标记及对应的日志文本。
     */
    static class RoundPlan {
        int     round;
        int     godDamage;
        boolean titanDies;
        int     titanDamage;
        boolean godDies;
        String  godHitLog   = "";
        String  titanDiesLog = "";
        String  titanHitLog  = "";
        String  godDiesLog   = "";
    }
}
