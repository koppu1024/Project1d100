# Project1d100 作業ログ(表示名: 1d100)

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
- `Project1d100RollAccess`: Mixinから`ServerLifecycleHooks.getCurrentServer()`経由でRollTableを参照するヘルパー。
- Mixin2点: `BlockBehaviour.BlockStateBase#getDestroySpeed`(硬度)、`Block#getExplosionResistance()`(爆発耐性)に倍率を乗算。MOD問わず全ブロックに効く。
- `EntityRolls`: mob個体ごとのHP/攻撃力/移動速度/防御力/防具強度をAttributeModifier(MULTIPLY_TOTAL、固定UUID)として付与(permanentModifierなのでNBTへ自動永続化)。ドロップ量・経験値量はPersistentDataに保存。
- `DropMultiplierModifier`(Global Loot Modifier): 全loot table(ブロックドロップ・mobドロップ)の個数に倍率を適用。MOD問わず有効。
- `ConfigMultiplier`: `ConfigTracker`経由で現在ロードされている全MOD(自MOD含む)のForgeConfigSpec数値項目(Integer/Long/Double)を横断的に走査し、起動時に倍率を適用、停止時に元へ戻す。ファイルへの保存はしない(メモリ上のみ変更)。
- `DiceOfFateItem` / `ModEventHandlers` / `Project1d100Command`: 百面ダイスの左右クリック挙動と`/1d100`コマンドを実装。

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
  - 他MOD導入環境での動作(現在は project1d100 単体環境でのみ確認)

## 名称変更(2026-12-25)
- mod_id: `project1d10000` → `project1d100`
- mod_name(表示名): `project1d10000` → `1d100`
- プロジェクト名/メインクラス: `Project1d10000` → `Project1d100`(パッケージも`project1d100`に変更)
- ローカルフォルダ名・GitHubリポジトリ名: `project1d10000` → `Project1d100`
- 上記に伴い、Javaパッケージ配下の全ファイル・リソースのnamespace(assets/data配下)・mixins.json・設定値を一括置換。AttributeModifier識別用の固定UUIDは変更していないため、既存のテストワールドのmob個体ロールはそのまま引き継がれる(表示名のみ変わる)。PersistentDataのルートキー名は`Project1d10000`→`Project1d100`に変わるため、既存テストワールドのドロップ/経験値ロールのみ初期値にリセットされる。

## 重大バグ修正: ConfigMultiplierがconfigファイルを実際に書き換えていた(2026-12-26)
### 経緯
実際のMOD導入環境(`____vsmod`インスタンス、project1d10000の旧ビルド)でサーバー起動時にクラッシュ。
クラッシュレポート(`crash-2026-12-25_21.20.10-server.txt`)を解析した結果、`ConfigMultiplier.applyAll()`が
Re-Avaritiaの`avaritia-common.toml`へ書き込もうとした際にWindowsのファイルロック競合で
`FileSystemException`が発生し、`ServerStartingEvent`ハンドラ内で未捕捉のままサーバー起動自体が
クラッシュしていた。

### 根本原因
`ForgeConfigSpec.ConfigValue#set()`は、Forgeがconfigを`AutosaveCommentedFileConfig`でラップしている
ため、呼び出すたびに実際に設定ファイルへ書き込みを行う(メモリ上だけの変更ではなかった)。
これにより、起動のたびに全MODのconfig数値が実ファイル上で1d100倍されて上書き保存され、
次回起動時はその倍率がかかった後の値を「元の値」として誤認してさらに倍率が掛かる、
複利的に増加するバグになっていた。今回はその書き込み処理中のファイルロック競合でクラッシュしたが、
クラッシュに至るまでに処理が完了した他MODのconfigファイルは実際に書き換えられてしまっていた
可能性がある。

### 修正内容
`ConfigMultiplier`で`ConfigValue#set()`を使うのをやめ、`ForgeConfigSpec.ConfigValue`の
privateフィールド`cachedValue`をリフレクションで直接差し替える方式に変更(`setCachedValueOnly`)。
`get()`は`cachedValue`が非nullならそれをそのまま返す実装になっているため、ファイルへは一切
書き込まずにメモリ上の参照値だけを変更できる。`applyOne`・`revertAll`の両方をこの方式に統一。

### 対応状況
- `compileJava`: 成功(警告は既存テンプレート由来のみ)。
- 実際にMODが混在する環境での再現確認(今回のクラッシュと同条件での再テスト)は未実施。
- 既に被害を受けた可能性のあるMOD(Avaritia等)のconfigファイルの実害有無はユーザー側で未確認。
- GitHub Release `v1.0-1d100` にこの時点のjarをアセットとして公開(その後、下記バグ修正を反映して差し替え)。

## 重大バグ修正その2: config倍率適用時のInteger/Longオーバーフロー(2026-12-26)
### 経緯
`____vsmod`インスタンスでクリエイティブインベントリを開いた際にクライアント側がクラッシュ
(`crash-2026-12-26_20.39.11-client.txt`)。`mekanism.api.chemical.ChemicalTankBuilder.createWithValidator`
が`IllegalArgumentException: Capacity must be at least zero`を投げていた。

### 根本原因
Mekanismの`ChemicalTankTier.CREATIVE.getStorage()`は、「クリエイティブ(無制限)」を表す目的で
非常に大きい値がデフォルトになっているForgeConfigSpec由来のLong値(`CachedLongValue`経由)。
`ConfigMultiplier.setMultiplied()`が数値の意味を考慮せず`original * roll`をそのまま計算していたため、
roll(1〜100)を掛けた結果がLong型の範囲を超えてオーバーフローし、負の値になっていた。
Mekanism側は capacity < 0 を検査して例外を投げる実装になっており、そこでクラッシュしていた。
(Mekanismのclassファイルを逆アセンブルして該当コードを確認済み。project1d100以外にこの挙動を
説明できる要因は見当たらない)

### 修正内容
`ConfigMultiplier.setMultiplied()`で、Integer/Longの乗算を`Math.multiplyExact`に変更。
オーバーフローする項目は`ArithmeticException`を捕捉して倍率を適用せず元の値のまま据え置く。
Doubleも乗算結果が`Infinity`/`NaN`になる場合は同様に据え置く。
「無限」を表す意図の巨大なconfig値は、この修正により1d100倍率の対象外になる
(全config値を漏れなく倍率化する、という元の仕様からは一部後退するが、クラッシュ回避を優先)。

### 対応状況
- `compileJava`/`build`: 成功。
- 実際に`____vsmod`環境でクリエイティブインベントリを開いての再現確認は未実施。
- GitHub Releaseのjarをこの修正を含むビルドに差し替え予定。

## Mekanism/Industrial Foregoing個別対応(2026-12-26)
ユーザー要望: Mekanismの機械エネルギー消費量だけは1d100分の1、資源運搬効率(物流トランスポーター)・
汲み上げ効率(メカニカルパイプ)は通常通りの倍率対象、Industrial Foregoingのinfinity nuke起爆範囲を
1d100倍。実際のconfigファイル・バイトコードを調査して対応。

- `ConfigMultiplier`に`Direction`(MULTIPLY/DIVIDE)を追加。Mekanismの`usage.*`(machine-usage.toml、
  機械エネルギー消費量)とIndustrial Foregoingの`*.powerPerTick`/`*.powerPerOperation`だけDIVIDE
  (roll分の1)、それ以外(貯蔵量・発電量・資源消費量・`tiers.toml`の物流トランスポーター/メカニカル
  パイプのpullAmount等)は既存通りMULTIPLY。パターンマッチなのでMOD固有のハードコードリストは不要。
- Industrial Foregoingの`ItemInfinityNuke.getRadius()`は起爆範囲がconfigではなくJavaコード内の
  計算値(装填燃料量とティアから算出)だったため、ConfigMultiplierでは対応不可。新規に
  `project1d100-compat.mixins.json`(required: false)という2本目のMixin設定を追加し、
  `InfinityNukeRadiusMixin`で起爆範囲の戻り値を倍率化。Industrial Foregoing未導入環境では
  `@Mixin(targets="...")`のクラスが見つからずWARNログのみで安全にスキップされることを実機確認済み。
- Mixinアノテーションプロセッサがtargets文字列のクラスを解決できるよう、
  `./libs/industrial-foregoing-1.20.1-3.5.22.jar`を手動配置してcompileOnly依存に追加(gitには
  含めない。他環境でビルドする場合は同じjarを`libs/`に置く必要がある)。

## 既存システムの拡張(2026-12-27)
ユーザー要望: ダメージを与える/受けるたびに1d100再ロール、対象にプレイヤーも含める、Vanilla/Forge/他
MODが追加した分も含め「Attributeで指定できる全ての値」を対象に、サイズ(scale)系だけは1d100÷10に
抑える、百面ダイスの表示にも反映、Infinity Nukeの起爆範囲は起爆するたびに再ロール。

- `EntityRolls`を全面改修。固定5項目(HP/攻撃力/移動速度/防御力/防具強度)のハードコードをやめ、
  `ForgeRegistries.ATTRIBUTES`に登録されている全Attribute(Vanilla・Forge・他MOD問わず)のうち、
  対象が実際に持っているものだけをAttributeModifier(MULTIPLY_TOTAL)でロールする設計に変更。
  AttributeごとのUUIDは`UUID.nameUUIDFromBytes("project1d100:" + 登録名)`で決定的に算出(固定値の
  配列を増やし続けなくて済む)。登録名に"scale"を含むAttributeだけは特別扱いで、通常の`roll-1`では
  なく`roll/10 - 1`を使う(最大100倍だとサイズが破綻するため0.1倍〜10倍に抑える)。旧実装の固定UUID
  (HP/攻撃力/速度/防御力/防具強度用)は、既存ワールドに残っている場合に備えて念のため掃除している。
  Vanilla 1.20.1自体にはscale属性は存在しないため、AttributeFix等が追加する環境でのみ発動する
  (汎用パターンマッチなのでproject1d100側にそのMODへの直接依存は無い)。
- `EntityJoinLevelEvent`のプレイヤー除外を撤廃し、プレイヤーも初回参加時にロールされるようにした
  (`ensureRolled`が既存ロール済みかを判定するので、ログイン/次元移動のたびに再ロールされることはない)。
- `LivingHurtEvent`を新規購読し、ダメージを受けた側・与えた側(ダメージソースにエンティティがいれば)
  両方の全Attributeを自動的に振り直す(`EntityRolls.rerollOnDamage`)。百面ダイス左クリックや
  `/1d100 entity ... all`とは別に、こちらはHPを全快させない(毎ヒットで全快すると実質無敵になって
  しまうため、ユーザーに確認せず安全側の判断で変更。要相談)。
- 百面ダイス左クリック時のチャット表示・`/1d100 entity <対象> all`の表示を、固定5項目の文字列連結
  から、ロールされた全Attributeを動的に列挙する`ModEventHandlers.describeResult`に統一。
- `/1d100 entity <対象> <ステータス>`の`<ステータス>`引数は、"drop"/"xp"に加えて任意のAttribute
  登録名(例: "minecraft:generic.max_health")を直接指定できるよう汎用化(短縮エイリアスは無し)。
- Industrial Foregoingの互換Mixinに`InfinityNukeDetonateRerollMixin`を追加。`InfinityNukeEntity`の
  tick(SRG名`m_8119_`)内で実際に爆発処理(`ProcessExplosion`のコンストラクタ呼び出し)が始まる直前に
  割り込み、起爆範囲の倍率をその場で再ロールする(`@At(value="INVOKE", target=...)`でコンストラクタ
  呼び出しそのものを対象にしており、バイトコードのローカル変数位置に依存しない安全な実装)。

### 対応状況
- `compileJava`/`build`: 成功(Mixinアノテーションプロセッサの警告のみ、エラーなし)。
- `gradlew runServer`(project1d100単体、Industrial Foregoing等の他MOD無し環境)で`Done (122.627s)!`
  まで到達することを確認。互換Mixin2点は対象クラスが見つからずWARNログのみで安全にスキップされる
  ことも確認。
- 以下は未検証:
  - ダメージ時リロールの実際のゲームプレイでの体感(大量の同時被弾・対多数mob戦での負荷含む)
  - プレイヤー自身への初回ロール・持ち越しの実際の動作
  - サイズ(scale)属性を実際に持つMOD(AttributeFix等)環境での÷10挙動
  - Industrial Foregoing導入環境でのInfinity Nuke起爆範囲倍率・起爆毎リロールの実際の動作
- Iron's Spell'n Spellbook・L2 Hostility・ProjectE・Create連携、新規アクセサリー3種は未着手
  (ユーザーの指示により今回は既存システムの拡張のみ実施)。

## 他MOD連携(2026-12-27、ユーザー指定の順: Iron's Spells → L2 Hostility → ProjectE → Create)
実際のjarファイル(`____vsmod/mods`にユーザーが追加)を逆アセンブルして調査・実装。

### Iron's Spells 'n Spellbooks
- `MAX_MANA`・`SPELL_POWER`・各属性別`XXX_SPELL_POWER`(fire/ice/lightning/holy/ender/blood/
  evocation/nature/eldritch)は全て`ForgeRegistries.ATTRIBUTES`に登録された通常のAttribute
  (base値1.0または100.0のMagicPercentAttribute/MagicRangedAttribute)だったため、既存の
  `EntityRolls`の汎用Attributeロール機構だけで自動的に「マナ量1d100倍」「全属性の魔法威力倍率
  1d100倍」が実現される(追加コード不要)。
- `COOLDOWN_REDUCTION`属性だけは例外。逆アセンブルの結果、`Utils.applyCooldownReduction(int,
  LivingEntity)`が`finalCooldown = base * (2.0 - softCapFormula(attributeValue))`という
  soft-cap計算式を使っており、通常のMULTIPLY_TOTALロールを適用すると「1d100分の1」とは
  全く異なる非線形の効果になってしまうことが分かった。そのため`EntityRolls`でこの属性を
  汎用ロール対象から除外し(`EXCLUDED_IRONS_SPELLBOOKS_COOLDOWN`)、代わりに個体ごとの専用ロール
  (`EntityRolls.getCooldownRoll`)を持たせ、`applyCooldownReduction`の戻り値(最終クールダウン
  tick数)をその専用ロールでそのまま割る互換Mixin(`IronsSpellsCooldownMixin`)を追加して、文字通り
  「1d100分の1」を実現した。
- Mixinアノテーションプロセッサがtargets文字列のクラスを解決できるよう、
  `./libs/irons_spellbooks-1.20.1-3.16.5.jar`をcompileOnly依存に追加(gitには含めない)。

### L2 Hostility
- mobレベルはForgeのCapability(`dev.xkmc.l2hostility.content.capability.mob.MobTraitCap`、
  `getLevel()`/`setLevel(entity, level)`/`clampLevel(entity, level)`という公開メソッドを持つ)
  で管理されていた。Mixinは使わず、通常のJavaコードでこのCapability APIを直接呼び出すだけの
  `L2HostilityIntegration`クラスを新設(`ModList.get().isLoaded("l2hostility")`で未導入時は
  何もしない)。
- 単純に「現在のレベル×roll」を毎回計算すると、ダメージ時リロール等で呼ばれるたびに複利的に
  増加してしまう(ConfigMultiplierで以前修正したのと同種のバグになる)ため、初回だけ「元のレベル」
  をエンティティのPersistentDataに記録し、以後は常にその元レベル基準で計算し直す設計にした。
- `./libs/l2hostility-2.5.19.jar`と、その依存である`./libs/l2library-2.5.8.jar`をcompileOnly
  依存に追加(gitには含めない)。
- L2 Hostility自身の初期化(`MobTraitCap.isInitialized()`)が完了する前にこちらの処理が走ると
  何もしない(Capability未初期化のため)。EntityJoinLevelEvent時点では間に合わない可能性があり、
  その場合は次のダメージ時リロール(頻繁に発生する)で改めて試みられる設計だが、一度も戦闘に
  巻き込まれないmobでは初期化タイミング次第で反映されない可能性がある(未検証・既知の制約)。

### ProjectE
- `mods`フォルダに入っていた`teamprojecte-1.20.1-1.1.4.jar`はProjectE本体ではなく、本体
  (modid "projecte"、mandatory dependency)に依存する小さなチーム間EMC/知識共有アドオンだった。
  EMC値を操作するには本体のjarが必要なため、ユーザーの判断で一旦後回しにしてCreateを先に実施。

### Create
- `com.simibubi.create.infrastructure.config.CStress`が、ブロックごとの応力消費量(impacts)・
  応力供給量(capacities)を通常の`ForgeConfigSpec.ConfigValue<Double>`として登録していることを
  確認(内部的にはCreate独自の`ConfigBase`ラッパー経由だが、根底は素のForgeConfigSpecなので
  `ConfigMultiplier`の走査ロジックからは見える)。つまり「各機械の消費SU」「原動機の生産SU」は
  **追加コード無しで既存の`ConfigMultiplier`がそのまま倍率化する**(Createは消費側もユーザー指定
  通りDIVIDEではなくMULTIPLYのままでよいため、`classifyDirection`の変更も不要)。
- 「加工速度」については、Create内のconfigクラス(`CKinetics`等)を一通り確認したが、「レシピの
  処理速度」を直接表す単純な倍率設定は見当たらなかった(`mediumSpeed`/`fastSpeed`等はRPM閾値で
  あり、ここを倍率化すると逆に「速い」判定に必要なRPMが上がってしまい意図と逆効果になりかねない)。
  実際の処理速度は各レシピJSONの`processingTime`や接続されたRPMから計算されており、Mekanism/
  Industrial Foregoingで一旦保留にした「成果物生成量」「資源消費割合」と同種の、レシピ処理コードへ
  の直接のMixinが必要な難易度の高い対応になる。今回は未実装(ユーザー確認待ち)。

## 重大バグ修正その3: CLIENT configまで倍率化していた(2026-12-27)
- クラッシュレポート`crash-2026-12-27_21.06.36-client.txt`を解析。
  `com.simibubi.create...OpenConfigButtonHandler.onGuiInit`で
  `IndexOutOfBoundsException: Index 20 out of bounds for length 5`。
- Createのjarを`javap`で逆アセンブルし原因を特定: `CClient.ingameMenuConfigButtonRow`
  (一時停止メニューのConfigボタンを何行目に出すかを指すUIレイアウト用int、config上のデフォルトは
  `3`、範囲0〜5)を、固定長5件のテキストキー一覧へ`row - 1`でインデックスアクセスしていた。
  実行時の値が21になっており、`3 × 7 = 21`(7はそのconfig項目への1d100ロール値)と一致。
  → 自MODの`ConfigMultiplier`が、`ModConfig.Type.CLIENT`(ゲームプレイ数値ではなく、ボタン位置
  ・ピクセルオフセット等のUIレイアウト専用config)まで無差別に倍率化対象へ含めていたことが原因と断定。
- 他MOD(Create)自体やその連携コードにバグは無い。原因は完全に自MOD側の倍率化対象範囲の不備。
- 修正: `ConfigMultiplier.forEachNumericLeaf`で`ModConfig.Type.CLIENT`のconfigSetを
  スキップするようにし、`COMMON`/`SERVER`のみ倍率化対象とした(同様のUIレイアウト系クラッシュが
  他MODでも起こり得るため、個別対応ではなく型単位で一括除外)。
- `./gradlew compileJava`で`BUILD SUCCESSFUL`を確認。実機(`____vsmod`)での再現テストは未実施。

## Mekanism/Industrial Foregoing/Createの保留分(加工速度・成果物生成量・資源消費割合)に着手(2026-12-28)

### Mekanism: 成果物生成量・資源消費割合
- Mekanismの加工機は`mekanism.api.recipes.cache.OneInputCachedRecipe`/`TwoInputCachedRecipe`という
  共通クラス(粉砕・濃縮・精錬・コンバイナ・化学注入室等、大半の機種がこの2クラスのどちらかを使う)を
  `javap`で解析し、共通の挿入点を発見:
  - `outputGetter`(`Function`/`BiFunction`、コンストラクタ引数): 入力から成果物スタックを計算する
    関数。この戻り値がそのまま「空き容量チェック」と「実際に生成する処理」の両方に使われるため、
    ここをラップしてスタック量を倍率化すれば、容量チェックと実際の生成が常に整合する(片方だけ倍率化
    して容量不足で消失する、といった不整合が起きない)。
  - `inputHandler`/`secondaryInputHandler`(`IInputHandler`、コンストラクタ引数):
    `getRecipeInput()`の戻り値(1回の操作あたりの消費量)をラップしてスタック量を割合で減らす。
    `use()`で実際に消費される量も、既に減らされた値がそのまま流れるため整合する。
  - 両方とも、コンストラクタ実行直後(`@Inject(method="<init>", at=@At("RETURN"))`)に
    `private final`フィールドをリフレクションで直接差し替える方式(`ConfigMultiplier`が
    `ConfigValue.cachedValue`を直接差し替えるのと同じ手法)を採用。Mixinの`@ModifyVariable`による
    コンストラクタ引数差し替えより、既存の実績ある手法を踏襲する方が安全と判断。
  - 倍率は個別レシピ単位ではなく、Mekanism全体で共通の1つのロール(`mekanism|processing_output`
    (MULTIPLY)、`mekanism|processing_input_reduction`(roll=1〜100を「%」として解釈し、元の消費量に
    この割合を掛けて減らす))を使う。既存の`config`ロール枠を間借りしており、
    `/1d100 config mekanism processing_output`等で個別に再ロールも可能。
  - 対応する出力/入力の型はItemStack・FluidStack・ChemicalStackのみ(`MekanismRecipeScaling.java`)。
    `ElectrolysisRecipe`の複合出力(`ElectrolysisRecipeOutput`)や`SawmillRecipe.ChanceOutput`等の
    複合型は倍率化の対象外(安全側に倒し、クラッシュやアイテム消失よりも「効果が及ばない」方を優先)。
  - `RotaryCachedRecipe`・`PressurizedReactionCachedRecipe`・`ChemicalChemicalToChemicalCachedRecipe`
    ・`ChemicalCrystallizerCachedRecipe`・`ChemicalDissolutionCachedRecipe`・
    `ItemStackConstantChemicalToItemStackCachedRecipe`等、OneInput/TwoInput以外の少数派の
    CachedRecipeサブクラスは今回は未対応(汎用ベストエフォート)。

### Create: 加工速度
- `com.simibubi.create.content.processing.recipe.ProcessingRecipe`(Crushing/Milling/Mixing/
  Pressing/Cutting/Deploying/Filling/Draining等、Create加工系レシピ全般の共通基底)の
  `getProcessingDuration()`(所要tick数を返すだけの単純なgetter)をMixinで直接書き換え、
  Create全体で共通の1ロール(`create|processing_speed`)で割ることで「加工速度」を実現。
  rollが大きいほど速く終わる(DIVIDE方向。エネルギー消費量と同じ「数値が小さいほど有利」な指標として
  扱った。もしMULTIPLY(roll倍 = 遅くなる)を意図していた場合は要修正)。
  単純なgetterの戻り値を書き換えるだけなので、アイテム消失・複利増加等のリスクは無い。

### Industrial Foregoing: 保留(新たな問題を発見)
- IFの各機械(`LatexProcessingUnitConfig`等)のconfig値は、実際には`ForgeConfigSpec`の
  `ConfigValue`ではなく、Titaniumライブラリ(`com.hrznstudio.titanium.config.AnnotationConfigManager`)
  が`@ConfigVal`アノテーションを見てリフレクションで**別の`public static int`フィールドへコピーした
  もの**を機械側のコードが直接参照している構造だと判明した。`ConfigMultiplier`は`ConfigValue`の
  内部キャッシュ(`cachedValue`)だけを書き換える設計のため、このコピー後の静的フィールドには
  反映されない可能性が高い。
  → **これが事実なら、既に実装済みのIF機械のエネルギー消費量(1d100分の1)も実際には効いていない
  可能性がある**(今回の「加工速度・成果物生成量」とは別の、既存実装の潜在バグ)。実機での動作確認
  (config値を変えて実際に挙動が変わるか)がまだ出来ていないため、確定ではなく「要検証」として報告する。
  本件の対応(Titaniumの同期タイミングへの追従、または機械ごとの個別Mixin)は本ラウンドでは未着手。
- 上記の理由により、IFの「成果物生成量」も今回は見送り。Mekanismと異なり、IFは機種ごとに個別の
  Tileクラスが`onFinish()`で直接ハードコードしており、Mekanismのような少数の共通クラス経由の
  横断的対応ができない(機種の数だけ個別Mixinが必要になり、労力・リスクともに高い)。

### 検証状況
- `./gradlew compileJava`で`BUILD SUCCESSFUL`を確認(Mekanism/Createのjarを`libs/`に追加し
  `compileOnly`として解決)。
- 実機(`____vsmod`)での動作確認は環境都合(dev環境にはMekanism/Create等の実modが入っていないため
  Mixinが素通りするだけで検証にならず、`runServer`での簡易確認もプロセス管理の都合で完遂できなかった)
  により**未実施**。特にMekanismのリフレクションによるフィールド差し替え・Proxy経由の
  `IInputHandler`ラップは机上では安全と判断したが、実際のアイテム増減が意図通りかは実機確認が必要。

## CLIENT config修正の再発(実機への反映漏れ)(2026-12-30)

`crash-2026-12-30_10.34.22-client.txt`(実際のファイル名はcrash-2026-12-29_10.34.22)で、
12/27に修正したはずのCreate main/pause menuクラッシュ(`OpenConfigButtonHandler.onGuiInit`の
`IndexOutOfBoundsException`)が再発。

- 原因はバグの再発ではなく、**実機(`____vsmod/mods/`)の`project1d100-1.0-1d100.jar`が
  12/26 20:46ビルドのままで、12/27の修正コミット(`12c134a`)より前のものを使い続けていた**こと。
  今回は`ingameMenuConfigButtonRow`(デフォルト3)がroll=72で3×72=216となり、
  `list.get(215)`(長さ5)で範囲外になったことを計算で確認し、原因の一致を確認した。
- `./gradlew build`でcommit `f235806`まで含めて再ビルドし(`BUILD SUCCESSFUL`)、
  `____vsmod/mods/project1d100-1.0-1d100.jar`を新しいものに差し替えた。
- これにより、12/28に実装したMekanism(成果物生成量・資源消費割合)・Create(加工速度)の新機能が
  **初めて対象MOD(Mekanism 10.4.16・Create 6.0.8)が実際に入っている環境に配置された**。
  ただし実際にプレイしての動作確認はこちらでは行っておらず、ユーザー側でのプレイ確認が必要。
- 教訓: ソース修正後は実機のjarを差し替えないと反映されない当たり前の話だが、今後も
  「修正しました」と報告する際は実機への反映有無を明示する。

## 重大バグ修正その4: refmap欠落によりゲームが起動すらしなくなっていた(2026-12-30)

上記のjar差し替え直後、`logs/latest.log`を確認したところ、ゲームが**メインメニューにすら到達せず
起動時にFATALクラッシュ**していることが発覚(crash-reportは生成されず、ログのみに記録される形)。

### 原因
```
Mixin apply failed project1d100.mixins.json:BlockExplosionResistanceMixin -> net.minecraft.world.level.block.Block:
InvalidInjectionException: ... could not find any targets matching 'getExplosionResistance()F' ... No refMap loaded.
```
- `project1d100.mixins.json`(本体の全ブロック耐爆性/硬度倍率化Mixin)が参照する
  `project1d100.refmap.json`が、ビルドしたjarに**全く含まれていなかった**。
- `build.gradle`の`mixin{}`ブロックで、同一sourceSetに対し`add sourceSets.main, "project1d100.refmap.json"`と
  `add sourceSets.main, "project1d100-compat.refmap.json"`の2つを登録していたのが原因。MixinGradleが
  生成する実体refmap(`compileJava-refmap.json`)は1つしか無く、2つの出力名を登録すると片方
  (`-compat`側)にしかコピーされず、`project1d100.refmap.json`はjarから欠落する。
- 発生時期は12/28、Mekanism/Create対応で`project1d100-compat.mixins.json`を追加した際に混入。
  当時は`compileJava`の成功のみ確認して実機確認をしていなかったため見逃していた。

### 修正
- `project1d100-compat.mixins.json`の`"refmap"`を`project1d100-compat.refmap.json`→
  `project1d100.refmap.json`に変更(compat側のMixinは全て`remap = false`の他MOD向けなので
  refmapの中身自体は本体用と同じでも実害なし)。
- `build.gradle`から`add sourceSets.main, "${mod_id}-compat.refmap.json"`の行を削除し、
  refmapをsourceSetにつき1つに統一。
- `./gradlew clean build`で再検証し、jarに`project1d100.refmap.json`が正しく1つだけ含まれる
  ことを確認(`unzip -l`で存在確認、中身もBlockExplosionResistanceMixin/BlockStateBaseMixinの
  正しいSRGマッピングを確認)。
- 実機`____vsmod/mods/`に再度差し替え済み。

### 検証状況
- jarの中身(refmapファイルの有無・内容)は確認したが、**実際にゲームを起動して最後まで
  立ち上がるかの確認はしていない**(GUIクライアントの起動確認はこちらでは行えないため)。
  次回ユーザーが起動した際、今度こそメインメニューまで到達するか確認が必要。
- 本バグはMekanism/Create対応(12/28)から今日まで3日間気づかれなかった潜在バグであり、
  「コンパイル成功」と「実機で動く」は別物であることを改めて示す事例。今後、新しいcompat
  mixin設定ファイルを追加する際はrefmap周りの構成変更に注意する。
