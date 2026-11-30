# CLAUDE.md — Terraformoss 開発指示

Claude Code がこのリポジトリで継続開発するための指示。作業前に必ず読むこと。

## 技術スタック（固定バージョン）

Minecraft 1.21.1 / NeoForge 21.1.268 / ModDevGradle 2.0.149 / Gradle 9.2.1（Wrapper）/ Java 21（toolchain）/ Mojang 公式マッピング + Parchment 2024.11.17 / JEI 19.76.1.484 / JUnit 5.14.5 / GameTest。
MOD ID `terraformoss`、ベースパッケージ `terraformoss`、文字コード UTF-8、対応言語 ja_jp・en_us。
バージョンは固定値のみ。動的バージョンを使わない。変更理由と確認結果を `docs/development.md` に残す。

## コマンド（PowerShell / Windows）

```powershell
.\gradlew.bat build                         # コンパイル + JUnit + jar
.\gradlew.bat runData                       # Data Generation（src/generated/resources を再生成）
.\gradlew.bat test                          # JUnit 5
.\gradlew.bat runGameTestServer             # GameTest（全件実行して終了）
.\gradlew.bat runGameTestServer -Pdisable_jei  # JEI なしで起動確認
.\gradlew.bat runClient / runServer         # 手動確認用
```

仮テクスチャは `py -I tools/textures/generate_textures.py` で再生成する（PNG を手で描き足さず、スクリプトを修正する）。

コード変更後は最低限 `build` と `runGameTestServer` を実行する。javac のメッセージは日本語環境だと日本語で出るため、警告の有無は `*.java:<行>:` 形式の行の件数で判定する。データ（レシピ・モデル・翻訳・タグ・ルート）を変えたら `runData` を実行し、生成物もコミット対象に含める。

## パッケージ構成

`docs/architecture.md` を参照。要点:
- `registry/` DeferredRegister・タグ / `api/` 外部向け IF（`MoeReceiver`）/ `core/` MC 非依存ロジック（`MoeUnits` など）/ `recipe/` 独自レシピ / `content/` Block・BlockEntity / `menu/` メニュー / `client/` クライアント専用 / `loot/` Global Loot Modifier（バニラブロックのドロップ変更はルートテーブルを上書きせずこれを使う） / `compat/jei/` JEI 連携（他パッケージから参照禁止）/ `datagen/` Provider / `gametest/` GameTest。
- 加工装置を追加するときは `docs/architecture.md`「次の加工装置を追加する手順」に従い、`ProcessingBlockEntity` / `ProcessingBlock` / `ProcessingMenu` / `ProcessingScreen` / `ProcessingRecipe` を再利用する（装置ごとのコピー実装をしない）。
- エネルギーは MoE（`long` の μMoE、浮動小数点禁止）。表示は `MoeUnits` を使う。
- 動力源は加工装置に直付けし、`MoeReceiver.attachedTo` で受け取り先を取得して `acceptMoe` を呼ぶ（Tier 3 まで蓄積・輸送なし）。
- 温度・湿度は段階（`TemperatureLevel` 7 段階 / `HumidityLevel` 5 段階、比較は内部値 `value()`、JSON は ID。℃ / % は使わない）。`EnvironmentSampler`（装置は `EnvironmentCache` 経由）で取得する。環境の計算を各機械・HUD に重複実装しない。未ロードのチャンクを読まない（強制ロード禁止）。補正値は `EnvironmentCalculator` の定数、環境源はタグ（`ModTags`）で管理する。
- 加工の環境条件はレシピの `environment` で定義し、判定は `ProcessingBlockEntity#acceptMoe` の 1 か所で行う。
- 設置ブロックの環境変質は `terraformoss:environmental_transformation` レシピ + `EnvironmentalTransformBlock`（Random Tick）で行い、処理は `EnvironmentalTransformation` の 1 か所。同じ入力に複数レシピは置かない（すべて無効になる）。
- アイテムを 1 つ置いて加工する設置型の設備は `ItemHolderBlockEntity`（保存・同期）と `HeldItemRenderer`（描画）を再利用する。Random Tick の環境判定は `EnvironmentalTransformation#evaluate` を使う（乾燥棚と環境変質で共通）。
- 道具を消費しないクラフトは `ToolCraftingRecipe`（`#terraformoss:crafting_tools`）を使う。`Item#getCraftingRemainingItem` は修理レシピで複製が起きるため使わない。
- `network/` は独自パケット（現在はレシピ選択のみ）。クライアントからの要求は必ずサーバー側で検証する。`content/item/` はハンマー（Phase 6）で作成済み。将来用の空クラス・未使用インターフェースを作らない。
- 検証用レシピは `recipe/<kind>/test/` に置き、配布 jar から除外する（正式コンテンツと混ぜない）。

## コーディング方針

- MOD ID は `Terraformoss.MOD_ID`、ResourceLocation は `Terraformoss.id(path)` に統一。文字列リテラルを重複させない。
- 表示文字列はハードコードせず、翻訳キー + `ModLanguageProviders`（en_us・ja_jp 両方）で定義する。
- レシピ・モデル・タグ・ルートは Data Generation で生成する。`src/generated/` を手で編集しない。1.21.1 のディレクトリ名（`recipe/` `loot_table/` `tags/block/` `tags/item/` 単数形）を守る。
- クライアント専用クラスを共通コードから参照しない。専用サーバーで動くこと。
- 毎 tick の不要処理、不要な Mixin / Access Transformer、将来要件を理由にした過剰な抽象化をしない。
- MC 依存処理と純粋な計算ロジックは必要に応じて分離し、純粋ロジックは JUnit でテストする。
- アイテム・液体は NeoForge 標準 Capability、共通素材は `c:` タグを使う。JEI 以外の MOD 依存を勝手に追加しない。

## 仕様の扱い（重要）

- **確定仕様と未確定仕様を区別する。** 確定仕様・暫定仕様は `docs/implementation-status.md` で管理されている。未確定の仕様（数値、レシピ、ツール、硬度、エネルギー量など）を独自に確定しない。必要なら暫定値として明示し、ユーザーに確認する。
- **ゲームバランスを独自に確定しない。**
- **指示された Phase の範囲を超えて実装しない。** Phase 完了後は次 Phase を自動で始めず、ユーザーの指示を待つ。
- **新しい加工レシピを実装する場合、JEI 対応（カテゴリ・レシピ登録・Catalyst）を実装要件に含める。** 方式は `docs/architecture.md`「独自加工レシピと JEI の連携方式」に従い、レシピ内容をゲーム処理と JEI 表示で二重管理しない。
- 加工エネルギーは MoE に統一する（Phase 3 で決定。Phase 0 の「単一規格にまとめない」方針を置き換え）。SP は MoE とは別規格。
- **既存の設計記録（docs/、本ファイル、コード中のコメント）を尊重する。** 変更する場合は理由を記録する。ファイルを上書き・削除する前に内容を確認する。
- 実行していないテストを成功扱いしない。GUI が必要な確認は手動確認手順として記録する。
- 作業完了時は `docs/implementation-status.md` を更新する。

## Git・外部公開

- ユーザーから指示されていない `git push`、リリース、外部サービスへの公開・アップロードを行わない。
- コミットはユーザーの指示があった場合のみ行う。
- ライセンス・作者情報は未確定。勝手に決めない。
