# アーキテクチャ

## パッケージ構成

ベースパッケージは `terraformoss`（MOD ID と同一）。必要になった時点でパッケージを作成し、空のクラス・パッケージは作らない。

| パッケージ | 役割 |
|---|---|
| `terraformoss` | `@Mod` エントリポイント `Terraformoss`（`MOD_ID`、`id(path)`）、`TranslationKeys`（登録物以外の翻訳キー） |
| `terraformoss.registry` | DeferredRegister とタグキー（`ModBlocks` `ModItems` `ModBlockEntities` `ModMenus` `ModRecipes` `ModCreativeTabs` `ModTags`） |
| `terraformoss.api.energy` | `MoeReceiver`（MoE の受け取り口、`attachedTo` で直付けの受け取り先を取得） |
| `terraformoss.core.energy` | `MoeUnits`（MoE の単位定義と表示。MC 非依存） |
| `terraformoss.core.processing` | MC 非依存の純粋ロジック: `ProcessingProgress`（μMoE の進捗）、`ProcessingState`（GUI 表示状態） |
| `terraformoss.recipe` | 加工レシピ: `ProcessingKind`（加工種別）、`ProcessingRecipe`（全種別共通のレシピとシリアライザ）、`ProcessingRecipes`（候補の取得）、`RecipeCodecs`（厳密な Codec） |
| `terraformoss.content.block` | `ProcessingBlock`（加工装置の共通ブロック）、`GrinderBlock`（Tier 1 粉砕機：ジャンプ駆動）、`HandCrankBlock`（直付け動力源） |
| `terraformoss.content.blockentity` | `ProcessingBlockEntity`（全加工装置共通。装置ごとのサブクラスなし） |
| `terraformoss.menu` | `ProcessingMenu`（加工装置共通のメニュー・同期） |
| `terraformoss.client` | クライアント専用（`Dist.CLIENT`）: `TerraformossClient`（画面登録）、`screen.ProcessingScreen` |
| `terraformoss.compat.jei` | JEI 連携。**JEI からのみロードされる** |
| `terraformoss.datagen` | Data Generation Provider 群（`DataGenerators` が入口） |
| `terraformoss.network` | 独自パケット: `SelectRecipePayload`（レシピ選択要求）、`ModNetwork`（登録とサーバー側検証） |
| `terraformoss.gametest` | GameTest |

未作成: `content.item`（独自 Item クラスが必要になったら）。Phase 0 の `terraformoss.dev` は Phase 2 で削除。Phase 2 の `WorkReceiver` / `WorkRecipe` / `PressingRecipe` / `PressBlock` / `PressBlockEntity` / `PressingRecipeCategory` は Phase 3 で MoE 対応の共通クラスに置き換えて削除した。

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
- **環境（温度・湿度）**: 判定ロジックは共通化し、各機械に重複実装しない。
- **輸送**: 隣接ブロック間の直接転送が基本。大量のアイテムエンティティを生成する方式は採らない。Tier 2〜3 には独自輸送を入れない。
- **互換**: アイテム・液体は NeoForge 標準 Capability を使う。共通素材には `c:` 共通タグを使う。
- **品質**: クライアント専用クラスを共通コードから参照しない。毎 tick の無駄な処理をしない。Mixin / Access Transformer は必要な場合のみ。MC 依存処理と純粋計算は必要に応じて分離（`core/`、JUnit で単体テスト）。
