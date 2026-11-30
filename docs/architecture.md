# アーキテクチャ

## パッケージ構成

ベースパッケージは `terraformoss`（MOD ID と同一）。必要になった時点でパッケージを作成し、空のクラス・パッケージは作らない。

| パッケージ | 役割 |
|---|---|
| `terraformoss` | `@Mod` エントリポイント `Terraformoss`（`MOD_ID`、`id(path)`）、`TranslationKeys`（登録物以外の翻訳キー） |
| `terraformoss.registry` | DeferredRegister とタグキー（`ModBlocks` `ModItems` `ModBlockEntities` `ModMenus` `ModRecipes` `ModCreativeTabs` `ModTags` `ModLootModifiers`）、建材の一括登録 `BuildingBlocks`（Phase B1） |
| `terraformoss.api.energy` | `MoeReceiver`（MoE の受け取り口、`attachedTo` で直付けの受け取り先を取得） |
| `terraformoss.core.energy` | `MoeUnits`（MoE の単位定義と表示。MC 非依存） |
| `terraformoss.core.processing` | MC 非依存の純粋ロジック: `ProcessingProgress`（μMoE の進捗）、`ProcessingState`（GUI 表示状態） |
| `terraformoss.recipe` | 加工レシピ: `ProcessingKind`（加工種別）、`ProcessingRecipe`（全種別共通のレシピとシリアライザ）、`ProcessingRecipes`（候補の取得）、`RecipeCodecs`（厳密な Codec）。環境変質: `EnvironmentalRecipe`、`EnvironmentalRecipes`（入力ブロック別の索引）。クラフト用工具: `ToolCraftingRecipe`。原始加工設備: `DryingRecipe`、`CuttingRecipe`、`StationRecipes` |
| `terraformoss.content.block` | `ProcessingBlock`（加工装置の共通ブロック）、`GrinderBlock`（Tier 1 粉砕機：ジャンプ駆動）、`HandCrankBlock`（直付け動力源）、`EnvironmentalTransformBlock`（環境変質の対象ブロック）、`DryingRackBlock` / `CuttingBoardBlock` / `ItemHolderInteraction`（原始加工設備、Phase 7） |
| `terraformoss.content.building` | 建材の定義（Phase B1）: `BuildingMaterialSet`（基本ブロック + 派生形状・名前・マップ色）、`ConcreteTilePattern`（タイル 8 模様） |
| `terraformoss.content.item` | `HammerItem`（苔ハンマー：石のツルハシ相当 + 黒曜石の高速破壊、クラフト用工具） |
| `terraformoss.loot` | `ReplaceDropsModifier`（Global Loot Modifier：条件一致時にドロップを置き換える。苔ブロック × 苔ハンマー） |
| `terraformoss.content.blockentity` | `ProcessingBlockEntity`（全加工装置共通。装置ごとのサブクラスなし）、`ItemHolderBlockEntity`（乾燥棚・切断台の 1 スタック保持、Phase 7） |
| `terraformoss.menu` | `ProcessingMenu`（加工装置共通のメニュー・同期） |
| `terraformoss.client` | クライアント専用（`Dist.CLIENT`）: `TerraformossClient`（画面・GUI レイヤー・キーバインド・BlockEntityRenderer 登録）、`screen.ProcessingScreen`、`hud.EnvironmentHud` / `hud.ClientEnvironmentState`、`renderer.HeldItemRenderer` |
| `terraformoss.compat.jei` | JEI 連携。**JEI からのみロードされる** |
| `terraformoss.datagen` | Data Generation Provider 群（`DataGenerators` が入口） |
| `terraformoss.network` | 独自パケット: `SelectRecipePayload`（レシピ選択要求、C2S）、`EnvironmentSyncPayload`（HUD 用環境値、S2C）、`ModNetwork`（登録とサーバー側検証） |
| `terraformoss.core.environment` | 環境の純粋ロジック: `TemperatureLevel`、`HumidityLevel`、`EnvironmentSnapshot`、`EnvironmentCondition`、`EnvironmentCalculator`、`RandomTickChance`（環境変質の確率・平均時間） |
| `terraformoss.environment` | 環境のワールド依存処理: `EnvironmentSampler`、`EnvironmentSources`、`EnvironmentCache`、`EnvironmentTexts`、`PlayerEnvironmentTracker`、`EnvironmentalTransformation`（環境変質の処理本体） |
| `terraformoss.command` | `EnvironmentCommand`（`/terraformoss environment`） |
| `terraformoss.gametest` | GameTest |

`content.item` は Phase 6（ハンマー）で作成。Phase 0 の `terraformoss.dev` は Phase 2 で削除。Phase 2 の `WorkReceiver` / `WorkRecipe` / `PressingRecipe` / `PressBlock` / `PressBlockEntity` / `PressingRecipeCategory` は Phase 3 で MoE 対応の共通クラスに置き換えて削除した。

## ID・Registry

- MOD ID 文字列は `Terraformoss.MOD_ID` のみ。`ResourceLocation` は `Terraformoss.id(path)` で作る。
- 登録はすべて NeoForge の `DeferredRegister` で行い、`Terraformoss` コンストラクタで MOD イベントバスに登録する。
- 現在の登録先: Block / Item / BlockEntityType / MenuType / RecipeType / RecipeSerializer / CreativeModeTab。
- 今後 Fluid / DataComponentType / SoundEvent が必要になったら、同じ形式で `registry/` にクラスを追加する。

## 苔石の扱い

- 1重苔石 = バニラの `minecraft:moss_block`（新規ブロックとして登録しない）。
- n 重苔石（n = 2〜16）= `terraformoss:moss_stone_<n>`。`ModBlocks` がループで一括登録し、`ModBlocks.mossStone(n)` / `ModItems.mossStone(n)` で取得する。上限は `ModBlocks.MAX_MOSS_STONE_FOLD`（16 は暫定の実装上限）。重数ごとのクラス・BlockEntity は作らない。
- レシピ・モデル・翻訳・ドロップ・タグもすべて重数のループで datagen する。
- 通常苔換算量 = 9^(n−1)。16 重で約 2.06×10^14 となり int を超えるため、計算が必要になったら long を使う（Phase 1 時点では計算箇所なし）。
- MoE（Tier 5、未実装）: 6重 = 1 MoE、重数 +1 ごとに 10 倍。MoE の内部表現は long の μMoE（下記「MoE」）。
- タグ `terraformoss:moss_stones`（block / item）に全重数の苔石を入れる。

## 鉱石とワールド生成

- 鉱石ブロックは独自クラスを作らず、バニラ鉱石の性質をコピーした `Block`（経験値が必要な苔鉱石のみ `DropExperienceBlock`）。
- ドロップは Loot Table、採掘ツールの段階はブロックタグ（`mineable/pickaxe`、`needs_stone_tool`、`needs_iron_tool`）で定義する。データ駆動のため、将来のツルハシ別ドロップは Loot Table への `match_tool` 分岐の追加で実現できる。
- ピグリンの敵対はバニラのタグ `minecraft:guarded_by_piglins` のみで実現する（独自 AI・tick 処理なし）。
- ワールド生成は `datagen/ModOreGeneration` が ConfiguredFeature / PlacedFeature / NeoForge Biome Modifier を JSON として生成する。調整用パラメータはクラス先頭の定数にまとめてある。Biome Modifier は鉱石の種類ごとに分けてあり、データパックから個別に無効化・上書きできる。
  - オーバーワールド: `#minecraft:is_overworld`、置換対象 `stone_ore_replaceables` / `deepslate_ore_replaceables`
  - ネザー: `#minecraft:is_nether`、置換対象 `minecraft:netherrack`
  - 工業用苔鉱石はバニラのダイヤモンドの 4 Feature（small / medium / large / buried）と同じ構成の独立 Feature
- 生成は通常の仕組みにより新規チャンクのみ。既存チャンクの再生成やワールド走査は行わない。

## テクスチャ

- 仮テクスチャは `tools/textures/generate_textures.py`（Python 標準ライブラリのみ、決定的出力）で生成し、PNG もコミットする。
- 鉱石は「バニラの石 / 深層岩 / ネザーラック」+「Terraformoss のオーバーレイ（透過 PNG）」の 2 要素モデル（バニラの草ブロックと同じ方式、`cutout`）。バニラの画像をリポジトリに複製しない。

## Data Generation

`DataGenerators` が `GatherDataEvent` で以下を登録する。

| Provider | 出力 |
|---|---|
| `ModBlockStateProvider` | blockstates、ブロックモデル、ブロックアイテムモデル |
| `ModItemModelProvider` | 通常アイテムのモデル |
| `ModLanguageProviders.EnUs` / `JaJp` | `lang/en_us.json` / `lang/ja_jp.json` |
| `ModRecipeProvider` | `recipe/`（+ 解放用 advancement） |
| `ModBlockTagsProvider` / `ModItemTagsProvider` | `tags/block/` / `tags/item/` |
| `LootTableProvider` + `ModBlockLootProvider` | `loot_table/blocks/` |

`ModBlockLootProvider.getKnownBlocks()` は登録済み全ブロックを返すため、ルートテーブルの無いブロックを追加すると `runData` が失敗する（意図的）。

## MoE（Moss Energy）

- Terraformoss の加工エネルギーは MoE に統一する（Phase 3〜）。内部値は **`long` の μMoE（整数）**。浮動小数点では管理しない。
- `1 MoE = 1,000,000 μMoE`、`1 mMoE = 1,000 μMoE`、`1 μMoE = 1 内部単位`（`core.energy.MoeUnits`）。
- 表示は `MoeUnits.format`：1,000 未満は μMoE、1,000,000 未満は mMoE、それ以上は MoE。10 進の桁移動で**正確に**表示（丸めない、末尾の 0 は省略）。例: 16,384 → `16.384 mMoE`、10,000,000 → `10 MoE`。進捗は `MoeUnits.formatProgress`（必要量の単位にそろえる。例: `12 / 32 μMoE`）。単位記号は言語によらないため翻訳しない（文は翻訳キーで管理）。
- Phase 2 の WU からの移行: **1 WU = 1 μMoE**。値は変えない（32 WU → 32 μMoE）。旧データの読み込み:
  - レシピ JSON の `required_work` は `required_moe` として読む（両方あるとエラー）。書き出しは `required_moe` のみ。
  - BlockEntity の NBT の `work` は `moe` として読む。保存は `moe` のみ。
- Tier 1 では、供給された MoE は加工進捗としてだけ保持する（独立したエネルギーバッファは持たない）。

## 加工装置の共通基盤

### MoE の受け取りと動力の分離

- 動力源（GUI の作業ボタン、粉砕機へのジャンプ、ハンドクランク、将来の水車・熱電生成機）は `api.energy.MoeReceiver#acceptMoe(long μMoE)` を呼ぶだけで、装置は動力源を区別しない。
- 戻り値は実際に受け入れた量。負数・0 は拒否（0）。加工できない場合は 0。必要量を超えた分は受け入れず（呼び出し側に残る＝消失しない）。1 回の供給で複数回の加工はしない。
- Capability としての外部公開はしていない。

### 加工種別とレシピ

- 加工種別 `recipe.ProcessingKind`: `PRESSING` / `GRINDING` / `FORMING` = レシピタイプ `terraformoss:pressing` / `grinding` / `forming`。装置は自分の種別のレシピしか検索しないので、同じ素材でも装置ごとに別の加工になる（苔玉: プレス→苔板、粉砕→苔粉末）。
- レシピクラスは全種別共通の `ProcessingRecipe`（record）。シリアライザは種別ごとに 1 インスタンス（`ProcessingRecipe.Serializer(kind)`）で、Codec・StreamCodec の定義は共通。RecipeType / RecipeSerializer は `ModRecipes` が種別のループで登録する。
- 入力は `Ingredient`（タグ指定可）＋ `input_count`、出力は 1 スタック、必要 MoE は `required_moe`。複数入力・液体・副産物・確率・温度などは未実装（必要になった時点で、実際の要件を見て拡張する）。

```json
{
  "type": "terraformoss:grinding",
  "ingredient": { "item": "minecraft:moss_block" },
  "input_count": 1,
  "required_moe": 32,
  "result": { "count": 4, "id": "terraformoss:moss_dust" }
}
```

- 置き場所: `data/<namespace>/recipe/<pressing|grinding|forming>/<name>.json`（Terraformoss 分は datagen が生成。データパックで上書き・追加可能）。
- 検証: 空の材料、`input_count` ≤ 0、`required_moe` ≤ 0、空気・不明 ID・個数 0 以下・最大スタック超過の生成物はエラー。バニラの `ItemStack.CODEC` は不正な個数を黙って 1 にする（`.orElse(1)`）ため、生成物には `RecipeCodecs.RESULT` を使う。
- 読み込みはバニラの RecipeManager（独自の JSON 読み込みはしない）。クライアントへは StreamCodec で同期される。

### 加工レシピの選択（Phase 3 追加仕様）

同じ素材を受け付けるレシピが複数ある場合、プレイヤーが GUI で選ぶ（必要個数が多いレシピを優先するような自動選択はしない）。共通基盤（`ProcessingBlockEntity` / `ProcessingMenu` / `ProcessingScreen`）に組み込んであり、全装置で使える。

- **候補**: `ProcessingRecipes.candidates(recipeManager, kind, input)` = 装置の種別のレシピのうち、`ingredient` が入力に一致するもの（**個数は見ない**）。レシピ ID 順。サーバーとクライアントが同じ処理・同じ同期済みレシピで計算するので、同じ並びになる。
- **自動選択**: 候補が 1 つならそれを選択。2 つ以上で未選択なら加工しない（状態「加工レシピを選択してください」）。
- **選択状態**: `ProcessingBlockEntity` の `selectedRecipeId`（NBT `selected`）。加工進捗は常に選択中のレシピに属する。
  - 維持: 加工完了、入力個数の変化、入力が一時的に空、出力満杯、チャンクのアンロード / ワールド再読み込み
  - 解除（+ 候補の再取得・1 つなら自動選択）: 選択中のレシピが受け付けない別の素材が入った、レシピが存在しなくなった（データパック再読み込み）
- **加工**: 選択中のレシピだけで加工する。個数によって別のレシピに切り替えない。素材不足なら停止して待つ（状態「素材が不足しています」、進捗は保持）。完了後も同じレシピで続けて加工できる。
- **選択の変更**: 別のレシピを選ぶと進捗を 0 に戻す（原料は消費しない）。同じレシピを選び直しても何も変わらない。
- **入力の変化と進捗**（Phase 2 から変わらず）: 入力が空になる・別アイテムになると進捗は 0（途中で原料を抜いても生成物は得られない）。選択は上記のとおり維持される。

**同期・検証**

- 選択要求はクライアント → サーバーの独自パケット `network.SelectRecipePayload(containerId, recipeId)`（バニラのボタンパケットは整数しか送れず、レシピ ID を検証できないため）。番号ではなくレシピ ID を送るので、表示とずれた別のレシピが選ばれることはない。
- サーバー（`ModNetwork.handleSelectRecipe`、メインスレッド）での検証: 観戦者でない、その containerId のメニューを開いている、`ProcessingMenu` である、`stillValid`（距離）。続けて `ProcessingBlockEntity#selectRecipe`: レシピが存在する、装置の種別のレシピである、現在の入力を受け付ける。
- サーバー → クライアント: 選択中のレシピを「候補リスト内の番号」としてデータスロットで送る（`ProcessingMenu` スロット 9）。

**GUI（`ProcessingScreen`）**

- 候補が 2 つ以上のとき、メインウィンドウの右に選択パネルを表示（最大 5 行、マウスホイールでスクロール、▲▼ 表示）。各行: 出力アイテム（個数表示付き）、「×入力数 → ×出力数」、必要 MoE。選択中の行は緑、素材不足は赤字。ツールチップに出力・入力・必要 MoE・不足・選択中。
- パネル上のクリックで持っているアイテムが落ちないようにしている（`hasClickedOutside`）。JEI にはパネルの範囲を `getGuiExtraAreas` で伝え、JEI のアイテム一覧と重ならないようにしている。
- JEI からの直接レシピ転送は未実装（必須要件外）。

**検証用レシピ（正式コンテンツではない）**

- `data/terraformoss/recipe/pressing/test/clay_ball_x1|x4|x8.json`（粘土玉 1 / 4 / 8 個 → レンガ ×1 / 粘土ブロック ×1 / テラコッタ ×2、8 / 32 / 64 μMoE）。`ModRecipeProvider#buildTestRecipes` で生成。
- 開発実行（runClient・GameTest・JEI）では読み込まれ、`build.gradle` の `jar` タスクで `recipe/*/test/**` を除外するため配布 jar には入らない。素材はバニラの粘土玉を使い、正式レシピ（苔玉など）の挙動に影響しない。

### 処理の流れ（`ProcessingBlockEntity#acceptMoe`、サーバーのみ）

1. 量が正か → 選択の検証と自動選択（上記）→ 選択中のレシピと入力があるか（なければ 0）
2. 入力の個数が `input_count` 以上か（不足なら 0。待つ。別レシピに切り替えない）
3. 出力スロットに結果が入るか。入らなければ 0（進捗は保持、素材は消費しない）
4. μMoE を加算（`ProcessingProgress#accept`、不足分まで）
5. 必要量に達したら、入力の消費と出力の追加を 1 ステップで行い、進捗を 0 に戻し（選択は維持）、装置ごとの完成音を鳴らす

必要 MoE は保存せず、常にレシピから読む（同じ値を 2 か所で持たない）。

### 入力の変更

- 入力スロットのアイテムの**種類**（またはコンポーネント）が変わった・空になった → 進捗リセット。途中で原料を抜いても生成物は得られない。
- 同じアイテムの増減では保持（個数が `input_count` 未満なら素材不足で待つ）。出力を取り出しても進捗は変わらない。

### 装置の構成（1 つの共通実装 + 引数）

| 装置 | ブロッククラス | 種別 | 動力（Tier 1） | 完成音 | 外観 / 適正ツール |
|---|---|---|---|---|---|
| 苔プレス機 `moss_press` | `ProcessingBlock` | PRESSING | GUI 作業ボタン 1 μMoE/回 | ピストン | 木製フレームと圧縮板 / 斧 |
| 苔粉砕機 `moss_grinder` | `GrinderBlock` | GRINDING | 上面へのジャンプ着地 4 μMoE/回（ボタンなし） | 砥石 | 石臼 / ツルハシ |
| 苔成形台 `moss_forming_table` | `ProcessingBlock` | FORMING | GUI 作業ボタン 1 μMoE/回 | 石切台 | 木の作業台と道具 / 斧 |

- `ProcessingBlock(Properties, kind, BlockEntityType, MenuType, 完成音)`。`ProcessingBlockEntity` は自分のブロックから種別とメニューを取得するので、装置ごとの BlockEntity サブクラスはない。BlockEntityType と MenuType は装置ごとに 1 つ（`moss_press` / `moss_grinder` / `moss_forming_table`）。
- 右クリック = GUI を開く（全装置共通）。素手で直接作業する場合は GUI の「作業する」ボタン（`ProcessingBlockEntity.MANUAL_MOE_PER_ACTION` = 1 μMoE）。ボタンはバニラのコンテナボタンパケットで送られ、サーバーで `ProcessingMenu#clickMenuButton` が処理する（コンテナ ID・観戦者でないこと・`stillValid` はバニラが検証）。`ProcessingBlock#hasWorkButton()` が false の装置（粉砕機）はサーバー側でも拒否する。

### Tier 1 粉砕機のジャンプ駆動（`GrinderBlock`、Tier 1 粉砕機限定）

- バニラの `Block#fallOn` で着地を検出する。バニラは着地 1 回につき 1 回だけ呼び（直後に落下距離をリセット）、プレイヤーについてはサーバーが移動パケットから判定する。立っているだけでは呼ばれない。
- 条件: サーバー側、`Player`（観戦者を除く）、落下距離 ≥ `MIN_FALL_DISTANCE`（暫定 1.0）。供給量は `MOE_PER_JUMP`（暫定 4 μMoE）固定で、落下の高さに比例しない。Mob・アイテムなどのエンティティは対象外。通常の落下ダメージは維持（`super.fallOn`）。
- 閾値の根拠（バニラの物理で計算）: その場ジャンプの落下距離 ≈ 1.25、地面から粉砕機に飛び乗る ≈ 0.25、ハーフブロック・階段の段差 0.5。→ 粉砕機の**上に立ってジャンプ**すると進む。1 ブロックの段差から歩いて降りた場合（≈ 1.0）は数える。**実機での調整が必要**。
- 受け入れられた時だけ砥石の音とブロック粒子を出す。Tick・プレイヤー走査なし。
- ジャンプ駆動は共通基盤・上位 Tier の粉砕機には入れない。ハンドクランクで Tier 1 粉砕機を回せるかは Phase 4 で決める。

### インベントリ・GUI・同期

（Phase 5 で GUI に温度・湿度と必要環境を追加。下記「環境システム」参照）

- インベントリは NeoForge `ItemStackHandler`（スロット 0 = 入力、1 = 出力）。メニューはサーバー側で BlockEntity の同じハンドラを直接参照（複数人で同じ状態を共有）。出力スロットは `isItemValid` で挿入不可。自動搬入・搬出と Item Capability の公開は未実装・未決定。
- 同期はバニラのデータスロット（16 ビット）。`long` の進捗・必要 MoE は 16 ビット × 4 に分割（`ProcessingMenu#encode` / `decodeLong`）。表示状態はサーバーが計算し序数で送る。表示値の再計算は GUI が開いている間だけ。
- 画面は全装置で `ProcessingScreen`。作業ボタン付きか、操作説明（粉砕機:「粉砕機の上でジャンプすると加工が進みます。」）付きかを `TerraformossClient` の登録で切り替える。GUI のレイアウト定数（スロット・矢印・インベントリ位置）は `ProcessingMenu` に集約。

### Tick 処理

- BlockEntityTicker は持たない。処理は MoE の供給時（ボタン・着地）だけ。停止中の装置はコストゼロ。

### セーブ・ロード

- 保存: `inventory`、選択中なら `selected`（レシピ ID）、進捗があれば `moe`（long）。旧形式の `recipe`（Phase 2〜3 の加工中レシピ → 選択として読む）と `work`（WU）は読み込み時のみ対応。
- 読み込み後のレシピの有効性は、次の供給 / GUI 表示時に検証する（消えていれば進捗破棄）。
- 破壊時は `ProcessingBlock#onRemove` で中身を 1 回だけドロップ（ブロック自体は Loot Table）。ブロックアイテムは BlockEntity のデータを持たないので、再設置で進捗は複製されない。

### 次の加工装置を追加する手順

単一入力・単一出力の MoE 駆動装置なら、共通部分はそのまま使える。

1. 新しい加工種別なら `ProcessingKind` に定数を追加（RecipeType / Serializer は自動で登録される）。既存種別を使う上位装置なら不要
2. `ModBlocks` に `new ProcessingBlock(props, kind, ModBlockEntities.X, ModMenus.X, 完成音)` を登録（特殊な動力はサブクラスで。例: `GrinderBlock`）。`MACHINES` に追加
3. `ModBlockEntities` に `ProcessingBlockEntity` を作る BlockEntityType、`ModMenus` に `ProcessingMenu` の MenuType を登録。`ModItems` にブロックアイテム（`MACHINE_ITEMS`）
4. `TerraformossClient` で `ProcessingScreen` を割り当てる
5. `TerraformossJeiPlugin.MACHINES` に 1 行追加（カテゴリ・Catalyst・GUI の矢印クリックが有効になる。新しい種別ならカテゴリ名を翻訳）（**必須**）
6. datagen: 加工レシピ（`ModRecipeProvider#process`）、装置のクラフトレシピ、翻訳、適正ツールのタグ。モデル・Loot Table は `MACHINES` から自動。テクスチャ `<name>_side/_top/_bottom` をスクリプトで生成
7. GameTest（加工の流れ・種別の分離）とレシピのテストを必要に応じて追加

## 動力源（直付け）とハンドクランク（Phase 4）

### 動力供給の責務分離

- **加工側**: `MoeReceiver#acceptMoe(μMoE)`（`ProcessingBlockEntity` が実装）。受け入れた量を返す。加工不能なら 0。余剰は受け入れない（呼び出し側に残る）。レシピの選択は動力源によって変わらない。
- **供給側**: 動力源は `MoeReceiver.attachedTo(level, 自分の位置, 接続面)` で**直付けされた 1 台**の受け入れ先を取得し、`acceptMoe` を呼ぶだけ。隣接 1 ブロックしか見ない（チャンクの強制ロード・走査なし）。Tier 2 の水車・Tier 3 の熱電生成機も同じ形で実装する想定（未実装）。
- Tier 3 までは MoE の蓄積・輸送・装置間の転送はしない。動力源も MoE を蓄積しない。外部 MOD 向けの MoE Capability は未実装。

### ハンドクランク（`content.block.HandCrankBlock`、`terraformoss:hand_crank`）

- BlockEntity・インベントリ・MoE バッファ・GUI・Tick 処理なしの向き付きブロック（`DirectionalBlock`、`FACING` = 加工装置の方向）。
- **設置**: `canSurvive` = `FACING` 側に `MoeReceiver` がある場合のみ。設置時はクリックした面の装置を優先し、なければ視線方向の順に隣接する装置を探す（見つからなければ設置不可）。装置が壊れると `updateShape` でアイテムとして外れる。クランクは `MoeReceiver` ではないため、**クランク同士の接続・動力伝達は構造上できない**。
- **操作**（`useWithoutItem` → `HandCrankBlock.turn`、サーバーのみ。バニラはメインハンドに対してのみ呼ぶので二重実行なし）:
  1. 接続先の装置を取得（なければ何もしない）
  2. 満腹度 < `MIN_FOOD_LEVEL` なら翻訳可能なメッセージ（アクションバー）を出して中止（クリエイティブ / 無敵は除外）
  3. 同じプレイヤーの前回の操作から `COOLDOWN_TICKS` 未満なら無視（ゲーム時刻で管理。メモリ上のみ）
  4. `acceptMoe(MOE_PER_TURN)`
  5. 受け入れられた（> 0）場合のみ `player.causeFoodExhaustion(EXHAUSTION_PER_TURN)`（バニラの FoodData / Exhaustion。クリエイティブは消費なし）と、音（木のトラップドア）・煙の粒子
- 加工できない場合（未接続・原料なし・素材不足・レシピ未選択・出力満杯）は装置が 0 を返すので、空腹度を消費しない。
- 調整値はクラス先頭の定数（`MOE_PER_TURN` 128 μMoE、`EXHAUSTION_PER_TURN` 0.4、`MIN_FOOD_LEVEL` 6、`COOLDOWN_TICKS` 5）。すべて暫定。
- 対応装置: `MoeReceiver` である全加工装置（プレス機・粉砕機・成形台）。粉砕機もクランクで駆動できる（ジャンプは引き続き有効。粉砕機本体の右クリックは GUI を開くだけで MoE は供給しない）。
- モデル: 「装置が上にある向き」で作った 4 要素（固定板・軸・腕・取っ手）を、`FACING` に応じて回転（`directionalBlock` と同じ規則）。テクスチャは `hand_crank_wood` / `hand_crank_part`（スクリプト生成）。
- 回転の表現（2026-11-30 ユーザー指示・案 A）: BlockState `angle`（0〜3 = 0°/90°/180°/270°）。MoE が受け入れられた操作のときだけ 1 段階進める（`Block.UPDATE_CLIENTS`、隣接更新なし）。腕と取っ手を軸のまわりに 90° ずつ回したモデル 4 種（`hand_crank`、`hand_crank_90/180/270`）× 向き 6 = 24 バリアント。BlockEntity・Tick・Renderer なし。角度はバニラが保存・同期する。
- JEI: 製造レシピ（通常のクラフト）と Information ページ（供給量・直付け・空腹度）。

## 環境システム（温度・湿度、Phase 5）

> 2026-11-30 仕様変更（ユーザー指示）: ℃ / % の数値管理を廃止し、離散的な**段階**で管理する。以下は段階制の内容。

### 段階

| 温度 内部値 | ID | 名前 |
|---:|---|---|
| -3 | `freezing` | 極寒 / Freezing |
| -2 | `cold` | 低温 / Cold |
| -1 | `cool` | 冷涼 / Cool |
| 0 | `normal` | 常温 / Normal |
| 1 | `warm` | 温暖 / Warm |
| 2 | `hot` | 高温 / Hot |
| 3 | `scorching` | 極高温 / Scorching |

| 湿度 内部値 | ID | 名前 |
|---:|---|---|
| -2 | `arid` | 極乾燥 / Arid |
| -1 | `dry` | 乾燥 / Dry |
| 0 | `normal` | 普通 / Normal |
| 1 | `humid` | 多湿 / Humid |
| 2 | `saturated` | 高湿 / Saturated |

`core.environment.TemperatureLevel` / `HumidityLevel`（Enum）。比較・計算・同期には明示的な内部値 `value()` を使い、Enum の ordinal には依存しない。JSON と翻訳キーには `id()` を使う。

### 構成

| 層 | クラス | 役割 |
|---|---|---|
| 純粋ロジック（MC 非依存） | `core.environment.TemperatureLevel` / `HumidityLevel` | 段階（内部値・ID・範囲内への制限） |
| 〃 | `core.environment.EnvironmentSnapshot` | 温度段階・湿度段階の組 |
| 〃 | `core.environment.EnvironmentCondition` | 加工条件（最低・最高の温度段階、最低・最高の湿度段階。各省略可＝制限なし、境界を含む） |
| 〃 | `core.environment.EnvironmentCalculator` | バイオーム → 段階の変換、補正量の定数、距離減衰、方向ごとの最大値の選択、範囲内への制限、`EnvironmentBreakdown`（内訳と完全性） |
| ワールド依存 | `environment.EnvironmentSampler` | バイオーム / ディメンション、周辺ブロック・液体、雨を読んで計算に渡す（全利用者で共通） |
| 〃 | `environment.EnvironmentSources` | 1 座標の環境源を判定（タグ + 液体タグ + 焚き火の点火状態） |
| 〃 | `environment.EnvironmentCache` | 装置ごとの短期キャッシュ（BlockEntity のフィールド） |
| 〃 | `environment.EnvironmentTexts` | 表示文字列（段階名・範囲）。GUI・JEI・コマンド・HUD で共通 |
| 〃 | `environment.PlayerEnvironmentTracker` | HUD 用にプレイヤー位置の環境をクライアントへ送る |
| コマンド | `command.EnvironmentCommand` | `/terraformoss environment [x y z]`（権限 2） |

### 計算（すべて整数の段階）

```
基本段階（バイオーム / ディメンション）
  + 温度上昇の最大値 + 温度低下の最大値
  + 湿度上昇の最大値 + 湿度低下の最大値 + 雨
  → 温度 -3〜3、湿度 -2〜2 に制限
```

- **基本段階（暫定）**: `Biome#getModifiedClimateSettings()`（Biome Modifier 適用後）の値を段階に変換。
  - 温度: < -0.5 極寒、< 0.15 低温、< 0.5 冷涼、< 0.95 常温、< 1.5 温暖、< 2.5 高温、それ以上 極高温（例: 凍った山頂 -0.7 → 極寒、雪原 0.0 → 低温、タイガ 0.25 → 冷涼、平原 0.8 → 常温、ジャングル 0.95 → 温暖、砂漠・サバンナ 2.0 → 高温）
  - 降水量: < 0.1 極乾燥、< 0.35 乾燥、< 0.65 普通、< 0.85 多湿、それ以上 高湿（例: 砂漠 0 → 極乾燥、平原 0.4 → 普通、森 0.8 → 多湿、ジャングル・湿地 0.9 → 高湿）
  - ネザー: 高温・極乾燥、エンド: 冷涼・乾燥（`EnvironmentSampler` の定数）。その他のディメンションはバイオーム由来。
- **環境源（暫定、距離 1 での段階と上限、`EnvironmentCalculator` の定数）**:

  | 環境源 | 温度 | 温度の上限 / 下限 | 湿度 | 湿度の上限 / 下限 |
  |---|---:|---|---:|---|
  | 溶岩 | +3 | 極高温まで | -2 | 極乾燥まで |
  | 火 | +2 | 高温まで | -1 | 乾燥まで |
  | 点火中の焚き火 | +2 | 高温まで | -1 | 乾燥まで |
  | 水 | -1 | 常温まで | +2 | 高湿まで |
  | 氷 / 氷塊 / 青氷 | -1 / -2 / -3 | 冷涼 / 低温 / 極寒まで | 0 | – |
- **補正の上限（2026-11-30 ユーザー指示）**: 各環境源の補正は、基本段階からその源の上限（上げる補正）/ 下限（下げる補正）までに制限する（例: 焚き火は高温まで、水は常温まで）。基本段階がすでに上限を超えていれば、その源の補正は 0（逆方向には働かない。例: 砂漠〔高温〕で焚き火 → 高温のまま、雪原〔低温〕で水 → 低温のまま）。順序は 距離減衰 → 上限 → 方向ごとの最大値。上限は基本段階に対して適用する（`EnvironmentCalculator#limit`）。
- **距離による減衰**: 1 ブロック遠くなるごとに絶対値を 1 減らす（0 未満にはならない）。溶岩なら距離 1: +3、2: +2、3: +1。判定範囲はマンハッタン距離 3（中心除外、上下含む）。
- **1 座標 = 1 効果**: 溶岩（液体）→ 火 → 点火中の焚き火 → 水（液体）→ 青氷 → 氷塊 → 氷 の順で最初に一致したもの。液体は `#minecraft:lava` / `#minecraft:water` の FluidState（水源・流水・水没ブロックを同じ扱い）。消火された焚き火は熱源ではない。
- **重複の防止**: 温度上昇・温度低下・湿度上昇・湿度低下の 4 方向ごとに、減衰後の最大値 1 つだけを使う（隣接する溶岩 3 個でも +3）。
- **天候**: 対象座標（またはその 1 つ上）が実際に雨にさらされている場合のみ湿度 +1。
- **未ロード**: 読まずに飛ばし、結果を「不完全」とする。中心が未ロードなら基本値も取らない。高さ範囲外は空気扱い。強制ロードしない。

### タグ（`ModTags.Blocks`、datagen）

`terraformoss:heat_sources/low`（= `#minecraft:campfires`、点火中のみ）、`heat_sources/medium`（= `#minecraft:fire`）、`cold_sources/low`（氷）、`cold_sources/medium`（氷塊）、`cold_sources/high`（青氷）。液体はバニラの液体タグ。他 MOD のブロックはこれらのタグに追加すれば環境源になる。

### 取得タイミングとキャッシュ

- 必要なときだけ計算する（GUI 表示中の更新、MoE 供給時、コマンド、HUD）。加工装置に Ticker は追加していない。
- 加工装置は `EnvironmentCache`（BlockEntity のフィールド、保存しない）で結果を **100 tick** 再利用する。周囲の変化は最大 100 tick 遅れて反映。グローバルな座標→値の Map は持たない。
- コマンドと HUD はキャッシュを使わず毎回計算する（HUD は 10 tick に 1 回まで）。

### 加工レシピの環境条件

- `ProcessingRecipe` の任意項目 `environment`（`EnvironmentCondition`、既定値 `NONE`）。値は**段階 ID**。JSON に無ければ条件なし、`NONE` は書き出さない（既存レシピの JSON・ID・コストは変化なし）。

```json
"environment": { "min_temperature": "warm", "max_temperature": "hot", "max_humidity": "normal" }
```

- MapCodec（`RecipeCodecs.ENVIRONMENT`）: 不明な ID・数値（旧形式）・min > max を拒否。StreamCodec（`RecipeCodecs.ENVIRONMENT_STREAM_CODEC`）: 段階の内部値で送る。
- **判定位置**: `ProcessingBlockEntity#acceptMoe` の「出力スロットの確認」の後、MoE を受け入れる前。条件を満たさない、または環境が不完全なら 0。→ 作業ボタン・ジャンプ・ハンドクランク・将来の水車・熱電生成機のすべてに共通（クランクは受け入れが 0 なので空腹度も使わない）。
- 加工途中で条件を外れたら一時停止（進捗・原料を維持）、戻れば再開。素材変更・レシピ変更による進捗リセットは従来どおり。条件を満たさないレシピも候補に表示し、環境の変化でレシピを切り替えない。
- 状態 `ProcessingState.ENVIRONMENT_UNSATISFIED`（末尾に追加）。優先順位は 原料なし → レシピなし → 未選択 → 素材不足 → 出力満杯 → 環境 → 加工可能 / 加工中。

### GUI・同期

- GUI（縦 236 px）: 上部に現在の温度・湿度の段階名（全レシピで表示）、進捗バーの下に選択中レシピの必要温度・必要湿度（例「必要温度：温暖～高温」「必要湿度：普通以下」。満たしていれば緑、満たしていなければ赤）。状態行に「環境条件を満たしていません」。環境が不完全なら「取得不能」。
- 同期（`ProcessingMenu` のデータスロット 10〜12）: 温度段階の内部値、湿度段階の内部値、フラグ（完全性、条件の成否）。すべてサーバーが計算。クライアントは加工可否を判断しない。

### JEI

`ProcessingRecipeCategory` に「必要温度：温暖～高温」「必要湿度：普通以下」の行（指定された項目のみ。下限と上限が同じなら段階名だけ）。値はレシピデータから読む。粉砕の操作説明はその下。

### 環境確認コマンド

`/terraformoss environment`（実行者の位置）、`/terraformoss environment <x> <y> <z>`。権限レベル 2。バイオーム、基本温度・湿度（段階名。ネザー / エンドはディメンション由来と表示）、加熱・冷却・加湿・乾燥・天候の段階数（例「加熱：+3段階」）、最終的な段階名、不完全の警告。未ロード座標は「ロードされていません」だけ返す。キャッシュを使わない。

### プレイヤー環境 HUD（Phase 5 追加仕様）

- サーバー: `PlayerEnvironmentTracker` が `PlayerTickEvent.Post` で 10 tick ごとに `EnvironmentSampler.sample(level, player.blockPosition())` を計算し、前回送信値と違うときだけ `EnvironmentSyncPayload`（温度段階・湿度段階の内部値・有効性、S2C）を送る。ログイン・リスポーン・ディメンション移動時は必ず送る。送信済みの値はメモリのみで、ログアウト時に破棄。コマンドと同じ計算・同じ座標なので値は一致する。
- クライアント: `client.hud.ClientEnvironmentState`（最新値をメモリに保持。クライアント専用クラスに依存しない）、`client.hud.EnvironmentHud`（GUI レイヤー `terraformoss:environment_hud`）。左上 (8, 8) から 12 px 間隔で「Terraformoss / 温度：常温 / 湿度：普通」をシャドウ付きで描画。不完全なら「温度・湿度：取得不能」。描画中に環境計算はしない。
- 非表示条件: プレイヤー・ワールドがない、F1、F3、GUI を開いている、HUD 無効。切り替えはキー H（操作設定で変更可、初期は表示、保存しない）。ワールド参加時・切断時に古い値を破棄。

### 将来の環境利用（設計の記録）

- 最初の通常プレートは環境利用で製造できるようにする（完成済みのマシン筐体を要求しない）。→ **Phase 6 で原始的な製造ルートとして実装**（下記「環境変質」）。まだ必須ルートではない。必要量は**苔板 64 枚**（ユーザー指示、2026-11-30。原始的なクラフトでは苔板 8 枚 → 大苔板 1 枚のため大苔板 8 枚分。当初の記録は 32 枚）。
- **Tier 2 のバランス方針（ユーザー、2026-11-30、未実装）**: Tier 2 では 3重苔板が 32 枚必要になる予定。3重苔板は 3重苔石 1 個から作るため、苔ブロック換算で 32 × 81 = 2,592 個。バニラの苔（骨粉で増やす）だけで賄うには相当大規模な設備が必要だが不可能ではない、という水準を目標とする。Tier 1 の苔玉・苔ブロックのバランス（苔ブロック単品 → 苔玉 1、苔ハンマーで壊すと 2〜3）はこれで良いとの判断。
- 通常プレート 4 枚をプレス加工 → 大プレート 1 枚（**Phase 6 で実装**: 苔板 ×4 → 大苔板、128 μMoE）。大プレート 7〜8 枚でマシン筐体（未実装）。
- 苔の増殖・交配・食品加工も同じ環境システムを使う。
- Tier 3 の熱電生成機は、溶岩・活性化溶岩と水・クーラントの組み合わせを直接判定する（周辺環境から出力を計算しない）。クーラントの消耗は後続。

## 環境変質（Phase 6）

設置されたブロックが、周辺の温度・湿度によって別のブロックへ変わる仕組み。Phase 5 の環境システム（`EnvironmentSampler` / `EnvironmentCalculator` / `EnvironmentCondition` / `RecipeCodecs.ENVIRONMENT` / `EnvironmentTexts`）をそのまま使い、作り直していない。

### 構成

| クラス | 役割 |
|---|---|
| `content.block.EnvironmentalTransformBlock` | 変質対象ブロックの共通クラス（`Properties#randomTicks()` で登録）。`randomTick` で `EnvironmentalTransformation` を呼ぶだけ。ブロックごとの処理の複製なし |
| `environment.EnvironmentalTransformation` | 変質処理の唯一の実装（サーバーのみ）。結果を `Result`（`NO_RECIPE` / `CHANCE_FAILED` / `ENVIRONMENT_INCOMPLETE` / `CONDITION_UNMET` / `TRANSFORMED`）で返す |
| `recipe.EnvironmentalRecipe` | レシピ（入力ブロック・出力ブロック・環境条件・確率）、MapCodec / StreamCodec、`Serializer` |
| `recipe.EnvironmentalRecipes` | 入力ブロック別の索引。重複入力の扱い（下記）。サーバー・JEI 共通 |
| `core.environment.RandomTickChance` | 確率判定・平均時間の理論値・確率の表示（MC 非依存、JUnit） |
| `compat.jei.EnvironmentalRecipeCategory` | JEI「環境変質」カテゴリ（Catalyst なし） |

### 処理の流れ（Random Tick、サーバーのみ）

```
randomTick → EnvironmentalRecipes.forBlock（入力ブロックの索引）→ なければ終了
  → random.nextFloat() < chance ？（失敗なら環境を取得しない）
  → EnvironmentSampler.sample（未ロードは読まない）→ 不完全なら終了
  → EnvironmentCondition.test → 不成立なら終了
  → level.setBlock(出力ブロックの既定状態, UPDATE_ALL)（destroyBlock ではないため元のブロックはドロップしない）
```

- MoE・BlockEntity・Scheduled Tick・進捗の保存・座標管理 Map・ワールド走査・強制ロードはいずれも使わない。対象ブロックは Random Tick の範囲内でそれぞれ独立に処理される。
- 機械用の `EnvironmentCache` は使わない（Random Tick はまれで、ブロックには保持する場所がない）。確率判定に通ったときだけ環境を計算する。
- 出力ブロックは Random Tick を持たない通常のブロック（変質レシピの入力にしない限り不要）。
- バニラのブロックは対象にしない（Mixin なし）。レシピの入力は `EnvironmentalTransformBlock` に限り、それ以外は読み込み時にエラー。

### レシピ（`terraformoss:environmental_transformation`）

```json
{
  "type": "terraformoss:environmental_transformation",
  "input": "terraformoss:mossy_clay",
  "result": "terraformoss:altered_mossy_clay",
  "environment": { "min_temperature": "hot", "min_humidity": "humid" },
  "chance": 1.0
}
```

- MoE 加工とは別のレシピタイプ。`required_moe` はない。`data/<ns>/recipe/environmental_transformation/*.json`。
- 検証（読み込み時にエラー → そのレシピは読み込まれない）: 未知のブロック ID、空気（入力・出力）、`EnvironmentalTransformBlock` でない入力、入力 = 出力、`chance` が 0 以下・1 超・NaN・欠落、`environment` の欠落・境界なし（`{}`）・不明な段階 ID・min > max（`RecipeCodecs.ENVIRONMENT` の検証を再利用）。
- **同じ入力ブロックに複数のレシピ**がある場合は、どれも選ばず**すべて無効**にし、レシピ ID 付きのエラーをログに出す（サーバー）。JEI にも表示しない。曖昧な自動選択はしない。
- 索引はサーバーの `RecipeManager` インスタンスごとに 1 回作る。サーバーはデータパックの再読み込み（`/reload`、ワールド開始）ごとに新しい `RecipeManager` を作るため、再読み込み後は自動的に作り直される（弱参照で保持）。クライアント（JEI）は `effective(RecipeManager)` で毎回作る（キャッシュしない）。

### 平均変質時間（JEI 表示）

1 つのブロックが 1 tick に Random Tick を受ける確率は `randomTickSpeed / 4096`。確率 `c` のレシピの平均待ち時間は `4096 / (randomTickSpeed × c)` tick（既定値 3、c = 1 で約 1,365 tick ≒ **約 68 秒**）。プレイヤーの近く（Random Tick 対象のチャンク）にある場合の理論値で、保証値ではない（幾何分布なので長くかかることもある）。JEI ではこの行にツールチップで注記する。

## ハンマーとクラフト用工具（Phase 6）

- `content.item.HammerItem`（`TieredItem`、`Tiers.STONE`）。採掘はバニラの Tool データコンポーネントで、石のツルハシと同じ規則（`#incorrect_for_stone_tool` は回収不可、`#mineable/pickaxe` を速度 4.0 で採掘）の**前に** 1 つだけ規則を追加: `#terraformoss:hammer_fast_breaking`（黒曜石のみ）の速度 50.0。この規則は速度だけを変え、回収可否は石の規則に従う（黒曜石は回収できない）。黒曜石を回収可能にする場合は、同じタグに `correct_for_drops` の規則を石の規則より前に追加すればよい（他のブロック・他の道具に影響しない）。独自の採掘システム・範囲採掘・硬度変更はない。
- `DiggerItem` は石のツールコンポーネントを強制するため継承せず、`TieredItem` を継承して `DiggerItem` の攻撃時の 2 メソッドを同じ内容で持つ。NeoForge の ItemAbility はツルハシと同じ。
- 実効速度: 黒曜石（硬度 50）は「回収不可」の道具では 1/100 補正がかかるため、地上で約 5 秒（ダイヤのツルハシ約 9.4 秒、石のツルハシ約 62.5 秒）。
- **クラフト用工具**: `recipe.ToolCraftingRecipe`（シリアライザ `terraformoss:crafting_shapeless_tool`、レシピタイプはバニラのクラフト、JSON はバニラの不定形レシピと同じ形）。`getRemainingItems` で `#terraformoss:crafting_tools` のアイテムをコピーし耐久値 +1 して返す（尽きたら空 = 破損）。スタック全体のコピーなのでエンチャント・名前・その他のデータコンポーネントを保持する。バニラの `ResultSlot#onTake` から実際にクラフトしたときだけ呼ばれる（シフトクリックでも 1 回ごと）。
- `Item#getCraftingRemainingItem` を使わない理由: 道具を含むすべてのレシピ（バニラの道具修理レシピを含む）に適用され、修理で道具が複製されるため（苔ハンマーは修理不可だが、今後のクラフト用工具にも同じ理由が当てはまる）。
- **苔ブロックの破壊**（ユーザー指示）: バニラの苔ブロックを苔ハンマーで壊すと苔玉 2〜3（`HammerItem.MOSS_BLOCK_MIN/MAX_DROPS`）。バニラのルートテーブルは上書きせず、Global Loot Modifier `terraformoss:replace_drops`（`loot.ReplaceDropsModifier`、条件: ブロック = 苔ブロック、道具 = 苔ハンマー、シルクタッチなし）でドロップを置き換える（`data/terraformoss/loot_modifiers/moss_block_with_hammer.json`、datagen `ModLootModifierProvider`）。苔鉱石の苔玉増加（4〜8）は自前のルートテーブルの `match_tool` 分岐。
- **修理不可**（ユーザー指示）: 苔ハンマー（表示名。ID は `hammer`）は修理素材なし（`isValidRepairItem` = false）、`Properties#setNoRepair`（クラフトの修理レシピ・砥石での合成を無効化）、`HammerItem.AnvilRepairBlocker`（`AnvilUpdateEvent` で修理不可の道具どうしの金床合成を取り消す）、修繕は付与不可（`supportsEnchantment`）。名前の変更・修繕以外のエンチャントは可能。

## 原始加工設備（Phase 7-A・B：乾燥棚・切断台）

工業化以前の人力設備。GUI・MoE・マシン筐体・Ticker なし。将来のマシン筐体・食品・植物・建材の加工で共用する前提で、レシピはデータ駆動。

### 構成

| クラス | 役割 |
|---|---|
| `content.blockentity.ItemHolderBlockEntity` | アイテム 1 スタックを保持する共通 BlockEntity（乾燥棚・切断台で BlockEntityType を分けて共用）。保存・同期のみ。Ticker・Capability・進捗なし |
| `content.block.DryingRackBlock` | 乾燥棚。BlockState `drying`（乾燥待ち）が true のときだけ Random Tick を受ける（`isRandomlyTicking`） |
| `content.block.CuttingBoardBlock` | 切断台（`HorizontalDirectionalBlock` + `EntityBlock`、FACING あり）。工具での右クリックで切断 |
| `content.block.ItemHolderInteraction` | 置く（1 個）・取る（スタック全体）の共通処理 |
| `recipe.DryingRecipe` / `recipe.CuttingRecipe` | レシピタイプ `terraformoss:drying` / `terraformoss:cutting`（MapCodec / StreamCodec） |
| `recipe.StationRecipes` | レシピ検索。**一致がちょうど 1 件のときだけ**加工する（複数一致は曖昧として何もしない） |
| `client.renderer.HeldItemRenderer` | 保持アイテムを台の上に寝かせて描画する BlockEntityRenderer（クライアント専用、`TerraformossClient` で登録） |
| `compat.jei.DryingRecipeCategory` / `CuttingRecipeCategory` / `RandomTickRecipeLines` | JEI カテゴリと、環境変質・乾燥で共通の表示行 |

### 乾燥棚（`terraformoss:drying_rack`）

- 空の棚にアイテムを持って右クリック → 1 個置く。素手で右クリック → 取る（加工前でも可）。アイテムがある棚にアイテムを持って右クリック → 拒否（`SKIP_DEFAULT_BLOCK_INTERACTION`。手のアイテムは通常どおり使われる、たとえばブロックの設置）。破壊 → 棚（ルートテーブル）+ 保持アイテム（`onRemove`、1 回だけ）。
- `drying` = 置いたアイテムに乾燥レシピがちょうど 1 件ある。置く・取るたびに更新。false の棚は Random Tick を受けない（空・乾燥済み・レシピなしの棚は何も計算しない）。
- Random Tick（`DryingRackBlock#dry`）: `drying` とアイテムを確認 → レシピ取得（なくなっていれば `drying` を false にして終了）→ `EnvironmentalTransformation.evaluate`（確率 → `EnvironmentSampler` → 完全性 → `EnvironmentCondition`。Phase 6 と同じ 1 か所の判定）→ 成立時のみアイテムを結果に置き換え、`drying` を false。必要温度の下限が常温以上のレシピなら、アイテムが燃え尽きる音（`entity.generic.burn`、バニラと同じ音量 0.4）を鳴らす（ユーザー指示）。乾燥後は取って置き直すまで再加工しない。強制ロードなし、経過時間・進捗の保存なし。
- 平均乾燥時間の目安は環境変質と同じ式（`RandomTickChance`）。

### 切断台（`terraformoss:cutting_board`）

- 空の台にアイテムを持って右クリック → 1 個置く（工具も「アイテム」として置ける）。素手 → 取る（結果のスタック全体）。
- 1 個の素材が置かれていて、手に持ったアイテムと素材の両方に一致する切断レシピがちょうど 1 件あれば切断: 台の上を結果のスタックに置き換え、工具に `tool_damage`（バニラの `hurtAndBreak`：耐久力エンチャント・破損・クリエイティブの扱いはバニラどおり）、音（羊毛を刈る音）とアイテムのパーティクル。一致しなければ何もしない（耐久値も消費しない）。結果のスタック（2 個以上）は取るまで再切断しない。
- 工具は `Ingredient`（アイテムまたはアイテムタグ）。ハサミ・ハンマーなど他の工具のレシピもデータだけで追加できる。

### レシピ JSON

```json
{ "type": "terraformoss:drying", "ingredient": { "item": "terraformoss:moss_fiber" },
  "result": { "id": "terraformoss:dried_moss_fiber", "count": 1 },
  "environment": { "min_temperature": "hot", "max_humidity": "dry" }, "chance": 1.0 }

{ "type": "terraformoss:cutting", "ingredient": { "item": "terraformoss:moss_ball" },
  "tool": { "tag": "terraformoss:knives" }, "result": { "id": "terraformoss:moss_fiber", "count": 2 },
  "tool_damage": 1 }
```

検証: 乾燥 = 空の素材・不正な結果・環境条件の欠落 / 境界なし / 不明 ID / min > max・確率 0 以下 / 1 超 / 欠落を拒否（`RecipeCodecs.RESTRICTED_ENVIRONMENT` / `CHANCE` を環境変質と共用）。切断 = 空の素材・空 / 欠落の工具・不正な結果・`tool_damage` < 0 を拒否（`tool_damage` は省略時 1）。

### 同期・描画

- 保持アイテムはアイテムが変わったときだけ `sendBlockUpdated` → `ClientboundBlockEntityDataPacket`、チャンクの初期同期は `getUpdateTag`。毎 tick の通信なし。アイテムがない更新タグはクライアント側でも空にする。
- `HeldItemRenderer`: 乾燥棚は棚板（高さ 9/16）、切断台は板の上（2/16）に半分の大きさで寝かせて描画。切断台は FACING に合わせて回転。空なら何も描かない。
- モデル: 乾燥棚 = 支柱 2 本・棚板（糸を張った面）・上の横木、切断台 = 14 × 2 × 12 の板（`horizontalBlock`）。フルブロックではない（`noOcclusion`、形状は `VoxelShape`）。

### 自動化（今回は未実装、将来を妨げない形）

ホッパー搬入出・Capability の公開・ディスペンサー・クランク・MoE による加工・並列加工はなし。保持は `ItemHolderBlockEntity` の 1 スタックに閉じているため、将来は同じ BlockEntity に `IItemHandler` を追加すれば自動化できる。

## 建材シリーズ（Phase B1）

メインの技術進行とは独立した装飾用ブロック群。グラフィック優先で、レシピ・地下生成・特殊機能はない（クリエイティブ専用）。

### 構成

| 要素 | 内容 |
|---|---|
| `content.building.BuildingMaterialSet` | 1 素材の定義（record）: カテゴリ（`MARBLE` / `BRICKS` / `CORK` / `CONCRETE_TILES` = タブ順）、基本 ID、派生用の語幹（`marble_bricks` → `marble_brick_stairs`）、日英の名前と語幹、マップ色、柱か、形状の集合（`Shape`: `BASE` / `STAIRS` / `SLAB` / `WALL` / `SHEET`）。名前は言語 datagen 専用 |
| `content.building.ConcreteTilePattern` | タイル 8 模様（ID の一部と日英の名前） |
| `registry.BuildingBlocks` | 定義リスト（タブ順）と一括登録。**既存の `ModBlocks.BLOCKS` / `ModItems.ITEMS` に登録**（DeferredRegister は増やさない）。`Terraformoss` のコンストラクタで `BuildingBlocks.init()` を呼んでクラスを初期化する |
| `registry.ModCreativeTabs.BUILDING` | `terraformoss:building`（メインタブの直後）。アイコン = 大理石レンガ。メインタブ・バニラのタブには入れない |
| datagen | `ModBlockStateProvider#buildingMaterial`、ルート、タグ、言語がすべて `BuildingBlocks.entries()` をループ（一覧を二重に持たない） |

- ブロッククラスはバニラのみ: 基本 = `Block`（柱 = `RotatedPillarBlock`）、`StairBlock` / `SlabBlock` / `WallBlock`（`forceSolidOn`、バニラの塀と同じ）/ `CarpetBlock`（コルクの薄板）。派生形状は基本ブロックの性質をコピー。BlockEntity・Tick・Random Tick・独自通信・独自描画・Connected Textures なし。
- モデルはバニラの親モデル（`cube_all` / `cube_column` / `stairs` / `slab` / `wall` / `carpet`）。全形状が基本テクスチャ `block/<基本 ID>` を共有（柱は `<id>` + `<id>_top`）。ダブルハーフブロックのモデル = 基本ブロックのモデル。
- ルート: 全形状が自身をドロップ、ハーフブロックはバニラの `createSlabItemTable`（ダブルで 2 個）。
- タグ: コルク = `mineable/axe`、他 = `mineable/pickaxe`。`minecraft:stairs` / `slabs` / `walls`（ブロック・アイテム）。`walls` により他の塀と接続する。

### テクスチャ（`tools/textures/building/`）

| モジュール | 内容 |
|---|---|
| `common.py` | 色操作（HLS の明度・彩度）、端で折り返すノイズ / Voronoi、彫刻の陰影（`relief`） |
| `palette.py` | 16 色（`DyeColor` と同じ順・名前）の基本色（バニラのコンクリートに近い色）、レンガの色ごとの明度・彩度・目地色・明暗差、タイルの目地色、市松の 2 色目 |
| `marble.py` / `bricks.py` / `cork.py` / `concrete_tiles.py` | 各系列。`TEXTURES = {名前: 関数}` |
| `preview.py` | 確認用画像（`build/previews/building/`）。書き出した PNG を読み戻して合成する（ゲームと同じ画像）。拡大はニアレストネイバー |
| `viewer.py` | ブラウザ用 3D プレビュー `build/previews/building/viewer.html`。**建材に限らず全ブロック**が対象。datagen の blockstate・ブロックモデルを解釈して描画する汎用レンダラー（ブロックごとのコードなし。ブロックを追加すれば `runData` 後に自動で表示）。バニラの親モデル・下地テクスチャは開発用の Minecraft リソース jar から読む。PNG は data URI で埋め込み、three.js（CDN）で描画 |

- 16×16、すべて端で連続（模様の周期が 16 の約数、目地は境界の片側だけに 1 px。例外: 枠付きタイルは四辺に枠を描く）。乱数は固定シード。PNG の入出力は `tools/textures/pngio.py`（既存スクリプトと共用）。
- ID は Java 側が正。Python 側の名前とずれると、モデル生成時の存在確認で `runData` が失敗し、`BuildingBlocksTest#modelTexturesExist` も失敗する。

## 独自加工レシピと JEI の連携方式

### 方針

1. 加工レシピはデータ駆動型（JSON / Codec）とし、Minecraft の `RecipeManager` で読み込む。
2. 1.21.1 ではレシピは全件クライアントに同期されるため、JEI プラグインは **クライアントの `RecipeManager` から同じ `RecipeHolder` を取得して** カテゴリに登録する。表示用データを別途持たない（二重管理しない）。
3. 表示に必要な値（数量・必要 MoE）はレシピのフィールドとして持ち、JEI カテゴリはそれを読むだけにする。
4. Minecraft の RecipeType（`kind.recipeType()`）と JEI の RecipeType（`ProcessingRecipeCategory.type(kind)`）は別物として扱う。

### 構成要素

| 要素 | クラス |
|---|---|
| `@JeiPlugin` / `IModPlugin` | `compat.jei.TerraformossJeiPlugin`（`MACHINES` に装置ごとの種別・アイテム・メニュー・操作説明を列挙） |
| `IRecipeCategory` | `compat.jei.ProcessingRecipeCategory`（全種別共通。入力×個数 → 出力×個数、「必要MoE：n μMoE」、操作説明（粉砕のみ）） |
| カテゴリ / レシピ / Catalyst | プレス加工・粉砕加工・成形加工。Catalyst = 各装置 |
| 乾燥・切断（Phase 7） | `compat.jei.DryingRecipeCategory` / `CuttingRecipeCategory`。クライアントの `RecipeManager` から全レシピ。Catalyst = 乾燥棚 / 切断台。切断の工具は CATALYST 役のスロット（消費しない） |
| 環境変質（Phase 6） | `compat.jei.EnvironmentalRecipeCategory`。レシピは `EnvironmentalRecipes.effective`（ゲーム内と同じ索引、重複入力は除外）。専用の装置がないため Catalyst なし。腐葉土・ハンマーに Information |
| クラフト用工具 | `ToolCraftingRecipe` はバニラのクラフトレシピ（`CraftingRecipe`）なので、JEI の通常のクラフト画面にそのまま表示される |
| GUI の矢印クリック | 共通の `ProcessingScreen` に GUI ハンドラを 1 つ登録し、画面のメニュー種別から `MACHINES` でカテゴリを選ぶ |

JEI 19.76 の推奨 API（`AbstractRecipeCategory`、`addInputSlot` / `addOutputSlot`、`createRecipeExtras` のウィジェット）を使う。削除予定 API（`addRecipeArrow()`、`addAnimatedRecipeArrow(int)` など）は使わない。**JEI 対応は新規加工レシピの必須要件。**

### JEI の隔離

- `compat.jei` 以外のコードは JEI のクラスを参照しない。JEI が無い環境ではこのパッケージは一切ロードされない。
- 依存は `compileOnly`（API）+ `localRuntime`（開発時のみ本体）。`neoforge.mods.toml` では `type="optional"`、`side="CLIENT"`。
- 翻訳キーは `TranslationKeys`（共通クラス）に置き、言語 datagen から JEI のクラスを参照しない。

## 将来システムの設計制約（要件の記録）

詳細仕様は未確定。実装時に以下を守る。

- **加工エネルギー**: MoE に統一（Phase 3 で決定。Phase 0 の「人力・水力・MoE を単一規格にまとめない」方針を置き換え）。SP は MoE とは別規格（Tier 10 以降、仕様未確定）。
- **Tier ごとの動力源**（Tier 2〜3 は動力源を加工装置に直付け）:

  | Tier | 動力源 |
  |---:|---|
  | 1 | 素手（1 μMoE / クリック）・ハンドクランク（128 μMoE / 操作、Phase 4）。Tier 1 粉砕機はジャンプ（4 μMoE / 着地）。いずれも実装済み |
  | 2 | 水車 |
  | 3 | 熱電生成機 |
  | 4 | 苔由来の MoE 生成・蓄積・輸送 |
  | 5 | 燃料式生成・多重苔ブロック変換（6重 = 1 MoE、重数 +1 ごとに 10 倍） |
  | 6 | ソーラー |

- **熱電生成機（Tier 3、未実装）**の出力（周期は未確定）: 溶岩×水 4,096 μMoE / 活性化溶岩×水 8,192 μMoE / 溶岩×クーラント 8,192 μMoE / 活性化溶岩×クーラント 16,384 μMoE。活性化溶岩は消耗しない。クーラントは生成機側で使用時間を管理し、一定時間で隣接クーラントを水に変える方式を検討中。
- **MoE**: Forge Energy との直接互換は想定しない。
- **環境（温度・湿度）**: Phase 5 で実装済み（上記「環境システム」）。機械は `EnvironmentCache` / `EnvironmentSampler` を使い、判定ロジックを各機械に重複実装しない。
- **輸送**: 隣接ブロック間の直接転送が基本。大量のアイテムエンティティを生成する方式は採らない。Tier 2〜3 には独自輸送を入れない。
- **互換**: アイテム・液体は NeoForge 標準 Capability を使う。共通素材には `c:` 共通タグを使う。
- **品質**: クライアント専用クラスを共通コードから参照しない。毎 tick の無駄な処理をしない。Mixin / Access Transformer は必要な場合のみ。MC 依存処理と純粋計算は必要に応じて分離（`core/`、JUnit で単体テスト）。
