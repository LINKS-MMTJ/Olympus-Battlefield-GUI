# 实验8 图形用户界面 —— 奥林匹斯神域战场（GUI v4 太空版）

基于实验7「神域战场」业务逻辑，改造为 Java Swing 图形界面应用。
历代升级：v1 基础 Swing → v2 深色主题+动画 → v3 动画增强 → **v4 太空背景**。
源码按类拆分为 20 个独立文件，位于 `olympus` 包下，注释完整、无外部依赖。

---

## 一、启动入口

> **入口类：`olympus.OlympusGUI`** —— 含 `main` 方法。

### 命令行

```bash
cd exp8
javac -encoding UTF-8 src/olympus/*.java
java -cp src olympus.OlympusGUI
```

### IDE

打开 `src/olympus/OlympusGUI.java` → 右键 → **Run 'OlympusGUI.main()'**

> 要求：JDK 8 及以上，无任何第三方库。

---

## 二、v3 → v4 升级清单

| 模块 | v3 动画增强版 | v4 太空版（当前） |
|------|-------------|-----------------|
| ★ 战斗场景主题 | 夜空 + 月亮 + 神殿剪影 + 地面 | **深空渐变 + 星云光晕 + 巨行星（环纹+光环）+ 动态宇宙飞船** |
| ★ 星点 | 60颗，仅上方70%覆盖 | **100颗，全屏分布**，闪烁保留 |
| ★ 宇宙飞船 | 无 | **6艘飞船 3种类型**持续飞行动画（UFO飞碟/战斗机/巡洋舰） |
| ★ 飞船运动 | 无 | 匀速移动 + 屏幕边界回绕 + **UFO正弦浮动** + **引擎脉冲光晕** |
| ★ 行星 | 无 | 右上角巨行星：径向渐变球体 + 5层环纹 + 倾斜光环 |
| ★ 星云 | 无 | 两团紫色/蓝色半透明径向渐变光晕 |
| 战斗者/HP/动画 | 不变 | 保留 v3 全部战斗动画系统 |
| 其余功能 | 不变 | 名册卡片 / 侧边导航 / 快捷键 / 战利品&战绩 / 守护线程 |

---

## 三、界面功能

### 侧边导航栏（左侧）
- 四个自绘图标按钮：诸神名册 / 单挑泰坦 / 战利品库 / 战绩排行
- 选中项金色高亮 + 左侧指示线；悬停半透明高光
- 底部显示快捷键提示

### 快捷键
| 按键 | 功能 | 生效时机 |
|------|------|---------|
| **Space** | 攻击 | 战斗中 |
| **A** | 切换自动战斗 | 战斗中 |
| **E** | 遭遇泰坦 | 非战斗态 |
| **Esc** | 撤退 | 战斗中 |

### 诸神名册
- 11 位神明以卡片网格展示（4 列），每张卡片包含自绘头像、名称、阶位徽章、生命/攻击属性
- 头像法袍按阶位着色（高阶金蓝 / 中阶天蓝 / 低阶翠绿）；卡片悬停高光 + ToolTip

### 单挑泰坦（核心，★ 太空场景）
- **太空竞技场**：深空渐变 → 星云光晕 → 100颗闪烁星点 → 巨行星 → **6艘动态飞船**
- 飞船类型：
  - 🛸 **UFO 飞碟**（2艘）：宽扁碟身+半球舱盖+底部旋转光点+引擎光晕，缓慢漂移+上下浮动
  - ✈ **战斗机**（2架）：三角机身朝向运动方向+脉冲尾焰，快速掠过
  - 🚀 **巡洋舰**（2艘）：长船体+舰桥+天线+尾部引擎光晕，缓慢巡航
- 战斗动画（保留 v3 全部）：冲刺+拖尾 → 命中闪白+震屏+冲击波环 → 伤害数字+粒子爆裂+屏幕微闪 → HP平滑滑落 → 胜负动画
- 自动战斗含完整动画 + 快捷键控制

### 战利品库 / 战绩排行
- 深色主题 JTable，金色表头，宝石/奖牌图标渲染，MVP 金色高亮

### 状态栏
- 守护线程每 2 秒更新巡视状态

---

## 四、文件结构

```
exp8/
├── .gitignore
├── README.md
└── src/
    └── olympus/
        ├── Bag.java              ← 可计数多重集合接口
        ├── HashBag.java          ← Bag 的 HashMap 实现
        ├── God.java              ← 神明实体类
        ├── Titan.java            ← 泰坦实体类
        ├── LootWarehouse.java    ← 战利品仓库（线程安全）
        ├── BattleArchive.java    ← 战绩档案（线程安全）
        ├── Theme.java            ← 主题配色与字体常量
        ├── UI.java               ← Swing/Java2D 绘图辅助
        ├── Figures.java          ← Java2D 自绘神明/泰坦形象
        ├── Icons.java            ← 自绘导航图标与表格图标
        ├── GradientPanel.java    ← 渐变背景面板基类
        ├── ThemedButton.java     ← 自绘圆角渐变按钮
        ├── NavButton.java        ← 侧边导航图标按钮
        ├── GodCard.java          ← 神明信息卡片
        ├── GodRosterPanel.java   ← 诸神名册面板
        ├── BattleArena.java      ← 动画竞技场核心（62fps 状态机）
        ├── BattlePanel.java      ← 单挑泰坦面板 + 快捷键
        ├── LootPanel.java        ← 战利品统计面板
        ├── ArchivePanel.java     ← 战绩排行面板
        └── OlympusGUI.java       ← 主窗口入口（含 main）
```

`olympus` 包内类职责一览：

| # | 类 | 职责 | 版本 |
|---|-----|------|------|
| 1~2 | `Bag<E>` / `HashBag<E>` | 可计数多重集合 | 复用实验6/7 |
| 3~4 | `God` / `Titan` | 神明/泰坦实体类 | 复用实验7 |
| 5~6 | `LootWarehouse` / `BattleArchive` | synchronized 仓库与档案 | 复用实验7 |
| 7 | `Theme` | 主题配色/字体 + robeTop() | v3 |
| 8 | `UI` | 绘图辅助 + lerp() | v3 |
| 9 | `Figures` | Java2D 神明/泰坦形象 + 阶位法袍 | v3 |
| 10 | `Icons` | 自绘导航与表格图标 | v2 |
| 11 | `GradientPanel` | 渐变背景面板基类 | v2 |
| 12 | `ThemedButton` | 自绘圆角渐变按钮 | v2 |
| 13 | `NavButton` | 侧边导航图标按钮 | v2 |
| 14 | `GodCard` | 神明卡片 + ToolTip | v3 |
| 15 | `GodRosterPanel` | 卡片网格名册面板 | v2 |
| 16 | `BattleArena` | **动画竞技场核心 + ★ v4 太空背景/飞船系统** | v4 |
| 17 | `BattlePanel` | 单挑泰坦面板 + 键盘快捷键 | v3 |
| 18 | `LootPanel` | 战利品面板 + 宝石图标 | v3 |
| 19 | `ArchivePanel` | 战绩排行面板 | v2 |
| 20 | `OlympusGUI` | **主窗口入口**（侧边导航 + CardLayout + 守护线程） | v3 |

---

## 五、常见问题

**Q1：中文乱码？** 编译加 `-encoding UTF-8`，运行加 `-Dfile.encoding=UTF-8`。

**Q2：找不到入口？** 确保打开 `OlympusGUI.java`，运行 `public class OlympusGUI` 的 `main`。

**Q3：下拉框看不清？** 已修复——高对比度金色粗体字+深蓝背景+可见边框。

**Q4：按钮无反应？** 需先点击「遭遇泰坦」进入战斗，或使用快捷键 E 遭遇。

**Q5：快捷键不生效？** 确保当前活跃窗口是 GUI 程序本身（点击窗口后按快捷键）。

**Q6：飞船不飞？** 飞船持续运动中，切换到「单挑泰坦」页签即可看到——无需进入战斗。

---

## 六、知识点覆盖

- **Java2D**：Graphics2D / GradientPaint / RadialGradientPaint / AlphaComposite / Path2D / RoundRectangle2D / 抗锯齿
- **飞船动画**：匀速运动 + 边界回绕 + 正弦浮动 + 脉冲光晕 + 相位动画
- **动画系统**：javax.swing.Timer 62fps 状态机 + 粒子系统 + 冲击波 + HP 插值
- **Swing**：JFrame / CardLayout / JTable / JComboBox / JScrollPane / InputMap-ActionMap 键盘绑定
- **布局**：BorderLayout / GridLayout / FlowLayout / BoxLayout
- **事件**：ActionListener / ChangeListener / MouseAdapter / WindowAdapter / KeyStroke
- **多线程**：守护线程 + volatile 中断 + SwingUtilities.invokeLater EDT 安全
- **OO 设计**：接口/实现分离、Comparable 排序、拷贝构造、函数式接口
