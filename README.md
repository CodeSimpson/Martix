# 方块矩阵 Cube Matrix

一款 Android 3D 立方体方块自由组合工具：在 6×6×6 三维网格内任意堆叠方块、逐块设置颜色、精确指定下一个方块的堆叠位置，并实时生成彩色三视图。

## 功能

- **3D 自由组合**：6×6×6 网格（最多 216 方块）；点选空格移动游标、双击放置、长按删除
- **位置指定**：射线拾取 + X/Y/Z 坐标步进，双模式精准定位；占用检测（游标变红、放置禁用）
- **颜色管理**：12 色调色板 + HSV 拾色器 + 改色模式（点选已有方块改色）+ 最近使用色
- **三视图**：主视/俯视/侧视正交投影，彩色最前方可见色，实时同步，黑白轮廓切换，点击放大，导出 PNG + 系统分享
- **编辑**：撤销/重做（≤20 步）、清空、项目多管理、重命名
- **视角**：单指旋转、双指缩放/平移、透视↔正交、正视/俯视/侧视预设、复位
- **3D 参考笼**：地板 + 后墙网格 + 坐标轴 + 边界框 + 游标地板高亮

## 技术栈

- Kotlin + Jetpack Compose（MVVM，单 Activity）
- OpenGL ES 2.0 自研渲染层（Lit/Flat 着色器、射线-AABB 拾取、轨道相机）
- Room 2.6.1（KSP）持久化
- Navigation-Compose
- minSdk 26 / targetSdk 36

## 构建

```bash
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:assembleRelease      # 签名 release（需 keystore.properties + release.keystore）
```

- debug APK：`app/build/outputs/apk/debug/app-debug.apk`
- release APK：`app/build/outputs/apk/release/app-release.apk`（亦见 `release/` 目录）

## 文档

- [需求文档.md](需求文档.md) — 需求与研发计划（10 阶段）
- [doc/架构设计.md](doc/架构设计.md) — 架构设计
- [doc/3D渲染设计.md](doc/3D渲染设计.md) — 3D 渲染引擎设计

## 测试

```bash
./gradlew :app:testDebugUnitTest    # 17 项单元测试（投影/相机钳制/拾取）
```

## 目录结构

```
app/src/main/java/com/cubematrix/
├── CubeMatrixApp.kt / MainActivity.kt
├── data/        # Room 实体/DAO/数据库/仓库
├── di/          # ServiceLocator
├── render/      # OpenGL ES 渲染（相机/渲染器/SurfaceView/Picking）
│   └── gl/      # 着色器/网格几何
└── ui/          # theme/navigation/projects/editor/threviews
```
