# CurseForge 申請用ドラフト

CurseForgeへの実際の申請(プロジェクト作成・jarアップロード)はCurseForgeアカウントでの操作が
必要なため、ここでは申請フォームに貼り付けられる文面だけを用意する。
申請手順の概要:
1. https://authors.curseforge.com/ にログイン
2. 「Create Project」→ Minecraft Java Mod を選択
3. 下記の内容を入力し、`gradlew build` で生成した `build/libs/project1d100-1.0-1d100.jar` をアップロード

## Project Name
1d100

## Summary (短い説明)
全mob・全ブロック・導入中の他MODのconfigやステータスを1d100(1〜100)で個別に倍率化するMOD。

## Description (詳細説明。READMEをベースに記載)

全mob・全ブロックのステータス、そして導入されている他MODのconfig数値まで、
それぞれ個別に1d100(1〜100)の倍率をかけて遊べるようにするMODです。

### 主な機能
- ブロック: 種類ごとに採掘硬度・爆発耐性・ドロップ量を個別に1d100倍
- mob: 個体ごとにHP・攻撃力・移動速度・防御力・防具強度・ドロップ量・経験値量を個別に1d100倍
- config: 導入中の全MOD(本MOD自身を含む)の数値configをベストエフォートで1d100倍
- 新規アイテム「百面ダイス」: 左クリックで対象個体を再ロール、右クリックでワールド全体を再ロール
- `/1d100` コマンドで個別・全体の再ロールが可能

### 動作環境
- Minecraft 1.20.1 / Minecraft Forge 47.4.32 以降

### ライセンス
All Rights Reserved (詳細は配布物内のLICENSE参照)

### ソースコード
https://github.com/koppu1024/Project1d100

## Categories (候補)
- Technology / Utility & QoL (CurseForge上の分類名は変更される場合あり。近いものを選択)

## License (CurseForge申請フォームでの選択)
All Rights Reserved
