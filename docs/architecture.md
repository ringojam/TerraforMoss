# アーキテクチャ

## パッケージ構成

ベースパッケージは `terraformoss`（MOD ID と同一）。必要になった時点でパッケージを作成し、空のクラス・パッケージは作らない。

| パッケージ | 役割 | 現状 |
|---|---|---|
| `terraformoss` | `@Mod` エントリポイント `Terraformoss`、`MOD_ID` 定数、`id(path)` | あり |
| `terraformoss.registry` | DeferredRegister とタグキー（`ModBlocks` `ModItems` `ModCreativeTabs` `ModTags`） | あり |
| `terraformoss.datagen` | Data Generation Provider 群（`DataGenerators` が入口） | あり |
| `terraformoss.compat.jei` | JEI 連携。**JEI からのみロードされる** | あり |
| `terraformoss.dev` | 開発専用の検証コンテンツ（ゲームには出ない） | あり |
| `terraformoss.gametest` | GameTest | あり |
| `terraformoss.content.item` / `.block` / `.blockentity` | 独自の Item / Block / BlockEntity クラス | 未作成（Phase 0 は素の `Item` / `Block` で足りるため） |
| `terraformoss.recipe` | 正式な独自レシピ型 | 未作成 |
| `terraformoss.core` | MC 非依存の純粋ロジック（計算など） | 未作成 |
| `terraformoss.api` | 他 MOD 向け API | 未作成 |
| `terraformoss.network` | パケット | 未作成 |
| `terraformoss.client` | クライアント専用処理（`Dist.CLIENT`） | 未作成 |

## ID・Registry

- MOD ID 文字列は `Terraformoss.MOD_ID` のみ。`ResourceLocation` は `Terraformoss.id(path)` で作る。
- 登録はすべて NeoForge の `DeferredRegister` で行い、`Terraformoss` コンストラクタで MOD イベントバスに登録する。
- Phase 0 で使っている登録先: Block / Item / CreativeModeTab（+ 開発環境のみ RecipeType / RecipeSerializer）。
- 今後 BlockEntityType / RecipeType / RecipeSerializer / MenuType / Fluid / DataComponentType / SoundEvent が必要になったら、同じ形式で `registry/` にクラスを追加する。

## 苔石の扱い

- 1重苔石 = バニラの `minecraft:moss_block`（新規ブロックとして登録しない）。
- n 重苔石（n = 2〜16）= `terraformoss:moss_stone_<n>`。`ModBlocks` がループで一括登録し、`ModBlocks.mossStone(n)` / `ModItems.mossStone(n)` で取得する。上限は `ModBlocks.MAX_MOSS_STONE_FOLD`（16 は暫定の実装上限）。重数ごとのクラス・BlockEntity は作らない。
- レシピ・モデル・翻訳・ドロップ・タグもすべて重数のループで datagen する。
- 通常苔換算量 = 9^(n−1)。16 重で約 2.06×10^14 となり int を超えるため、計算が必要になったら long を使う（Phase 1 時点では計算箇所なし）。
- MoE（Tier 5、未実装）: 6重 = 1 MoE、重数 +1 ごとに 10 倍。MoE の内部表現は固定小数点 long が候補。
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

## 独自加工レシピと JEI の連携方式

### 方針

1. 加工レシピは `Recipe<I>` を実装したデータ駆動型（JSON / Codec）とし、Minecraft の `RecipeManager` で読み込む。
2. 1.21.1 ではレシピは全件クライアントに同期されるため、JEI プラグインは **クライアントの `RecipeManager` から同じ `RecipeHolder` を取得して** カテゴリに登録する。表示用データを別途持たない（二重管理しない）。
3. 表示に必要な値（数量・時間など）はレシピレコードのフィールドとして持ち、JEI カテゴリはそれを読むだけにする。
4. 数量付き入力は NeoForge の `SizedIngredient`、液体は今後 `SizedFluidIngredient` / `FluidStack` を使う（NeoForge 標準）。
5. Minecraft の `net.minecraft.world.item.crafting.RecipeType`（`DevContent.DEV_PROCESSING_TYPE`）と JEI の `mezz.jei.api.recipe.RecipeType`（`DevProcessingCategory.TYPE`）は別物として扱う。

### 構成要素（Phase 0 の検証実装）

| 要素 | クラス |
|---|---|
| `@JeiPlugin` / `IModPlugin` | `compat.jei.TerraformossJeiPlugin` |
| `IRecipeCategory`（`AbstractRecipeCategory` 継承） | `compat.jei.DevProcessingCategory` |
| カテゴリ登録 | `registerCategories` |
| レシピ登録 | `registerRecipes`（`RecipeManager#getAllRecipesFor`） |
| Recipe Catalyst 登録 | `registerRecipeCatalysts`（検証用は作業台を仮置き） |
| レシピ本体 | `dev.DevProcessingRecipe`（入力 `SizedIngredient`、出力 `ItemStack`、`processing_time`） |

JEI 19.76 の推奨 API（`AbstractRecipeCategory`、`addInputSlot` / `addOutputSlot`、`createRecipeExtras` でのアニメーション矢印・テキストウィジェット）を使用している。削除予定 API（`addAnimatedRecipeArrow(int)` など）は使わない。

### 正式な加工レシピを追加するとき

- レシピ型・シリアライザは `registry/`、レシピクラスは `recipe/` に置く。
- `compat/jei/` に対応するカテゴリを作り、`TerraformossJeiPlugin` でカテゴリ・レシピ・Catalyst（加工装置ブロック）を登録する。**JEI 対応は新規加工レシピの必須要件。**
- 将来の表示項目（入力/出力液体、作業量、MoE、SP、温度、湿度、対応装置、確率副産物）は、該当するレシピがフィールドとして持った時点でカテゴリに表示を追加する。共通部品化は2種類目以降の実装時に、実際の重複を見て判断する。

### JEI の隔離

- `compat.jei` 以外のコードは JEI のクラスを参照しない。JEI は `@JeiPlugin` をスキャンしてこのパッケージをロードするため、JEI が無い環境ではクラスが一切ロードされない。
- 依存は `compileOnly`（API）+ `localRuntime`（開発時のみ本体）。`neoforge.mods.toml` では `type="optional"`、`side="CLIENT"`。

## 開発専用コンテンツの隔離（`terraformoss.dev`）

- `DevContent.ENABLED = !FMLEnvironment.production`。本番（jar から起動）では RecipeType / Serializer を登録せず、JEI カテゴリも登録しない。
- 検証用レシピ JSON は `data/terraformoss/recipe/dev/` に生成し、`build.gradle` の `jar` タスクで除外する。
- 検証用レシピは石 ×2 → 丸石 ×1（100 tick）。バニラアイテムのみを使い、Terraformoss の正式アイテム・バランスに影響しない。
- 正式な加工レシピの実装後、不要になれば `dev` パッケージごと削除してよい。

## 将来システムの設計制約（要件の記録）

詳細仕様は未確定。実装時に以下を守る。

- **加工動力**: Tier 1 人力・ハンドクランク / Tier 2〜3 水力 / Tier 4〜 MoE / Tier 10〜 SP。これらを単一のエネルギー規格にまとめない。
- **MoE**（Moss Energy）: 独自規格。Forge Energy との直接互換は想定しない。6重苔石 = 1 MoE、重数が1増えるごとに変換量10倍。内部数値は固定小数点 `long` が候補（未実装）。
- **SP**（Singular Point）: MoE とは別規格、Tier 10 以降。仕様未確定。
- **環境（温度・湿度）**: 判定ロジックは共通化し、各機械に重複実装しない。
- **輸送**: 隣接ブロック間の直接転送が基本。大量のアイテムエンティティを生成する方式は採らない。Tier 2〜3 には独自輸送を入れない。
- **互換**: アイテム・液体は NeoForge 標準 Capability を使う。共通素材には `c:` 共通タグを使う。
- **品質**: クライアント専用クラスを共通コードから参照しない。毎 tick の無駄な処理をしない。Mixin / Access Transformer は必要な場合のみ。MC 依存処理と純粋計算は必要に応じて分離（`core/`、JUnit で単体テスト）。
