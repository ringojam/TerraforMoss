# 開発ガイド

## バージョン一覧（固定）

すべて `gradle.properties` / `build.gradle` / `settings.gradle` / `gradle/wrapper/gradle-wrapper.properties` で固定しています。動的バージョン（`+`、範囲指定、`latest`）は使用しません。

| 項目 | バージョン | 定義場所 |
|---|---|---|
| Minecraft | 1.21.1 | `gradle.properties` `minecraft_version` |
| NeoForge | 21.1.268 | `gradle.properties` `neo_version` |
| ModDevGradle | 2.0.149 | `build.gradle` plugins |
| Gradle | 9.2.1 | `gradle/wrapper/gradle-wrapper.properties` |
| Java toolchain | 21 | `build.gradle` `java.toolchain` |
| foojay-resolver-convention | 1.0.0 | `settings.gradle` |
| Parchment | 2024.11.17（MC 1.21.1） | `gradle.properties` |
| JEI | 19.76.1.484 | `gradle.properties` `jei_version` |
| JUnit | 5.14.5（BOM） | `gradle.properties` `junit_version` |

選定根拠: NeoForge 公式 MDK（`NeoForgeMDKs/MDK-1.21.1-ModDevGradle`）の構成と、各 Maven リポジトリ（maven.neoforged.net / maven.blamejared.com / maven.parchmentmc.org）の 2026-11-29 時点の最新安定版。

更新時は、同じ Minecraft 1.21.1 系であることを確認してから固定値を書き換え、`build` / `runData` / `test` / `runGameTestServer` を再実行してください。

## Gradle タスク

| タスク | 内容 |
|---|---|
| `.\gradlew.bat build` | コンパイル・テスト（JUnit）・jar 作成 |
| `.\gradlew.bat runClient` | 開発クライアント（JEI 付き） |
| `.\gradlew.bat runServer` | 専用サーバー（`--nogui`） |
| `.\gradlew.bat runData` | Data Generation → `src/generated/resources` |
| `.\gradlew.bat test` | JUnit 5 |
| `.\gradlew.bat runGameTestServer` | GameTest を全実行して終了 |

共通オプション: `-Pdisable_jei` で JEI を開発ランタイムから外します（JEI 任意依存の確認用）。

実行ディレクトリはすべて `run/`（Git 管理外）です。

## リソースの役割分担

| 場所 | 内容 | 編集方法 |
|---|---|---|
| `src/main/resources/assets/terraformoss/textures/` | テクスチャ（PNG） | 仮テクスチャは `py -I tools/textures/generate_textures.py` で再生成（スクリプトを修正して実行）。正式テクスチャに差し替えたものはスクリプトの対象から外す |
| `src/main/resources/data/terraformoss/structure/` | GameTest 用ストラクチャ（`empty.nbt` = 3×3×3 の空気） | 手書き |
| `src/main/templates/META-INF/neoforge.mods.toml` | MOD メタデータ（`${}` を gradle.properties で展開） | 手書き |
| `src/generated/resources/` | blockstates / models / lang / recipe / tags / loot_table / advancement | **自動生成のみ**。`runData` で再生成 |

`runData` は `--existing src/main/resources` を指定しており、手書きテクスチャの存在をモデル生成時に検証します。

## 開発用コマンド・ツール

- `/terraformoss environment [<x> <y> <z>]`（権限 2）: その座標の温度・湿度の段階と内訳（バイオーム、基本段階、加熱・冷却・加湿・乾燥・天候の段階数）を表示。キャッシュを使わない最新値。
- 環境 HUD: ゲーム画面左上に現在地の温度・湿度（段階名）。キー H（操作設定の「Terraformoss」→「環境HUDの表示切り替え」で変更可）で表示 / 非表示。
- GameTest 用の空ストラクチャ: `py -I tools/structures/generate_empty_structure.py <name> <size>`（`empty`= 3×3×3、`empty7` = 7×7×7）。
- 検証用レシピ（`recipe/<kind>/test/`、配布 jar から除外）: 粘土玉 ×1 / ×4 / ×8（レシピ選択）、昆布（高温以上）、雪玉（低温以下）、濡れたスポンジ（湿度 乾燥以下）、腐った肉（温暖～高温・湿度 普通以下）。開発環境の JEI でも確認できる。

## Windows 上の注意

- コマンドは PowerShell から `.\gradlew.bat <task>` で実行します。
- Java 17 しか入っていなくても Gradle 本体は動作し、Java 21 は自動取得されます。
- ソースはすべて UTF-8 です（`build.gradle` で `options.encoding = 'UTF-8'` を指定）。javac の警告メッセージが文字化けして見える場合がありますが、コンソールのコードページによるもので、ビルドには影響しません。
- `runServer` のコンソール入力は Gradle 経由のため、`stop` が届かない場合はウィンドウ/プロセスを終了してください。

## 新しいコンテンツを追加する手順（概要）

1. `registry/` の DeferredRegister に登録する（MOD ID は `Terraformoss.MOD_ID`、ID は `Terraformoss.id(path)`）。
2. `datagen/` の各 Provider にモデル・翻訳（en_us / ja_jp 両方）・レシピ・タグ・ルートを追加する。
3. テクスチャを `src/main/resources/assets/terraformoss/textures/` に置く。
4. `.\gradlew.bat runData` → 生成物をコミット。`GeneratedResourcesTest`（JUnit）は、全アイテムのモデル・翻訳と、全ブロックの blockstate・ルートテーブルの有無を確認するので、runData を忘れると `build` が失敗する。
   鉱石の生成パラメータは `datagen/ModOreGeneration.java` 先頭の定数で変更する。
5. 新しい加工レシピ種別を追加した場合は JEI カテゴリも追加する（[architecture.md](architecture.md) 参照）。
6. `build` / `runGameTestServer` を実行する。
