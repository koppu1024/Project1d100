# project1d10000 作業ログ

## 概要
Forge 1.20.1用MOD。全mob・全ブロック・全MOD(自MOD含む)のconfig数値を1d100(1〜100)で倍率化する。

## 合意した仕様
- ワールド生成(初回ロード)時に、ブロックの種類ごと・config項目ごとに個別の1d100倍率をロールし、ワールドに保存。再起動後も同じ値を維持。
- mobは種族単位ではなく個体(エンティティ)単位で、スポーン時にHP・攻撃力・移動速度・防御力・防具強度・ドロップ量・経験値量をそれぞれ個別に1d100ロール。
- 新アイテム「百面ダイス」
  - 左クリック(対象を攻撃): 攻撃自体はキャンセルし、対象個体の全ステータスを再ロールしてチャットに表示。
  - 右クリック(対象の有無を問わない): ワールド全体(全ブロック種・全config)の倍率を再ロール。
  - `/1d100 entity <対象> <ステータス>` / `/1d100 block <ブロックID> <ステータス>` / `/1d100 config <modid> <path>` / `/1d100 reroll_all` で個別・全体の再ロールが可能。
- 他MODへの対応は「汎用ベストエフォート」(ユーザー合意済み)。

## 実装内容(2026-12-25)
- `RollTable`(SavedData): ブロック種類ごとの硬度/爆発耐性/ドロップ倍率、config項目ごとの倍率をワールドに永続化。
- `Project1d10000RollAccess`: Mixinから`ServerLifecycleHooks.getCurrentServer()`経由でRollTableを参照するヘルパー。
- Mixin2点: `BlockBehaviour.BlockStateBase#getDestroySpeed`(硬度)、`Block#getExplosionResistance()`(爆発耐性)に倍率を乗算。MOD問わず全ブロックに効く。
- `EntityRolls`: mob個体ごとのHP/攻撃力/移動速度/防御力/防具強度をAttributeModifier(MULTIPLY_TOTAL、固定UUID)として付与(permanentModifierなのでNBTへ自動永続化)。ドロップ量・経験値量はPersistentDataに保存。
- `DropMultiplierModifier`(Global Loot Modifier): 全loot table(ブロックドロップ・mobドロップ)の個数に倍率を適用。MOD問わず有効。
- `ConfigMultiplier`: `ConfigTracker`経由で現在ロードされている全MOD(自MOD含む)のForgeConfigSpec数値項目(Integer/Long/Double)を横断的に走査し、起動時に倍率を適用、停止時に元へ戻す。ファイルへの保存はしない(メモリ上のみ変更)。
- `DiceOfFateItem` / `ModEventHandlers` / `Project1d10000Command`: 百面ダイスの左右クリック挙動と`/1d100`コマンドを実装。

## 既知の制約(正直な申告)
- ブロック硬度・爆発耐性の倍率は、稼働中のMinecraftServerが存在する側(サーバー本体、およびシングルプレイのクライアント統合サーバー)でのみ正しく反映される。リモートの専用サーバーに接続した"クライアント側"の採掘クラック見た目の予測だけは倍率がかからず、実際の採掘完了タイミング(サーバー権威)とズレる可能性がある。実害はないが視覚的な違和感が出ることがある。
- config数値の倍率適用は、Forgeのconfigがワールド単位ではなくゲームプロセス単位で保持される制約上、「サーバー起動時に適用→停止時に元へ戻す」という形で実現している。異常終了(クラッシュ)した場合はそのまま元の値に戻らないが、ファイル自体は書き換えていないため次回起動時は必ず元の値から再適用される。
- 他MODのconfigは「ForgeConfigSpecで定義された数値項目」のみ対象。ハードコードされた値や独自config実装のMODには効かない。
- 未ビルド・未プレイテスト(下記参照)。

## テスト状況(2026-12-25 実施)
- `gradlew compileJava`: 成功。(新規追加コードによるコンパイルエラー1件(`DropMultiplierModifier`のinstanceofパターン)を発見・修正済み。残る警告は既存テンプレート由来の非推奨API警告のみで今回の変更とは無関係)
- `gradlew runServer`(EULA同意後、開発用内蔵サーバーを約150秒起動): MOD読み込み・Mixin適用・config読み込み・`ServerStartingEvent`でのconfig倍率適用まで含めて、エラーなく `Done (74.762s)!` に到達することを確認。ログ上は正常起動。
  - Mixin適用時に「Class version 61 required is higher than...JAVA_8 supports class version 52」というDEBUGメッセージが出るが、これはMixin側の既知の自動アップグレード動作で、後続のBlock/BlockState読み込みも含めてサーバーが正常に起動完了しているため致命的ではないと判断。
- 以下は未検証(実際にクライアントで接続してのプレイテストが必要):
  - 百面ダイスの左クリック(対象再ロール)・右クリック(全体再ロール)の実際の挙動とチャット表示
  - mobスポーン時のステータス個体差、ブロック採掘速度・爆発耐性の変化の体感
  - ドロップ量・経験値量倍率の実際の反映
  - `/1d100` コマンド各サブコマンド
  - 他MOD導入環境での動作(現在は project1d10000 単体環境でのみ確認)
