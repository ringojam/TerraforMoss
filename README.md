# Terraformoss

「苔が万物につながる」をコンセプトにした Minecraft 向け大規模工業 MOD です（全13 Tier 予定）。
現在は **Phase 5（温度・湿度の環境システム）** まで完了しています。苔玉系列、2〜16 重苔石、苔鉱石系列とその自然生成、Tier 1 の加工装置 3 種（苔プレス機・苔成形台: GUI の「作業する」ボタン、苔粉砕機: 上でジャンプ）と中間素材が入っています。加工エネルギーの単位は MoE（μMoE）で、加工装置に直付けするハンドクランク（128 μMoE / 回、空腹度を消費）も使えます。温度・湿度（バイオーム・周囲の水 / 溶岩 / 氷 / 火・雨）を計算する環境システムと、加工レシピの環境条件、画面左上の環境 HUD（キー H で切り替え）、確認用コマンド `/terraformoss environment` があります。発電・蓄積・輸送はまだありません。

| 項目 | 値 |
|---|---|
| MOD ID | `terraformoss` |
| バージョン | 0.1.0-alpha |
| Minecraft | 1.21.1 |
| Mod Loader | NeoForge 21.1.268 |
| Java | 21 |
| 任意連携 | Just Enough Items (JEI) 19.76.1.484 |

ライセンス・作者情報は未確定です。

## 開発環境のセットアップ（Windows）

1. Git をインストールし、このリポジトリを取得します。
2. JDK は Java 17 以上があれば Gradle を起動できます。Java 21 が未インストールの場合、ビルド時に Gradle（foojay toolchain resolver）が自動でダウンロードします（`%USERPROFILE%\.gradle\jdks`）。
3. 初回は依存関係（Minecraft / NeoForge / JEI）のダウンロードに数分かかります。

IDE で開く場合は IntelliJ IDEA でプロジェクトフォルダを開き、Gradle プロジェクトとしてインポートしてください。

以降のコマンドはすべて PowerShell でプロジェクトルートから実行します。

## ビルド

```powershell
.\gradlew.bat build
```

成果物は `build\libs\terraformoss-0.1.0-alpha.jar` に出力されます（JEI は同梱されません）。

## クライアント起動

```powershell
.\gradlew.bat runClient
```

開発環境では JEI が同時に起動します。JEI なしで起動する場合は `-Pdisable_jei` を付けます。

```powershell
.\gradlew.bat runClient -Pdisable_jei
```

## 専用サーバー起動

```powershell
.\gradlew.bat runServer
```

GUI なし（`--nogui`）で起動し、ゲームディレクトリは `run\` です。終了はサーバーコンソールで `stop`、またはウィンドウ/プロセスの終了で行います。

## Data Generation

```powershell
.\gradlew.bat runData
```

`src\generated\resources\` にレシピ・モデル・ブロックステート・翻訳・タグ・ルートテーブルが生成されます。
生成物は Git にコミットし、ビルド時に jar に含まれます。**生成物を手で編集しないでください**（`src\main\java\terraformoss\datagen\` を修正して再生成します）。

## テスト

```powershell
# JUnit 5（MOD をロードした最小 FML 環境で実行）
.\gradlew.bat test

# GameTest（ゲームテストサーバーを起動し、全テスト実行後に終了。失敗時は非 0 で終了）
.\gradlew.bat runGameTestServer

# JEI を外して GameTest を実行（JEI 未導入でも MOD が動作することの確認）
.\gradlew.bat runGameTestServer -Pdisable_jei
```

## JEI の導入と確認

開発環境では `build.gradle` の `localRuntime` で JEI が自動的に導入されます（コンパイルは API のみ、jar には同梱されません）。
実際のゲーム環境で使う場合は JEI（Minecraft 1.21.1 / NeoForge 版）を `mods` フォルダに入れてください。JEI は任意依存です。

確認手順:

1. `.\gradlew.bat runClient` でクライアントを起動し、クリエイティブモードでワールドを作成します。
2. インベントリを開き、右側の JEI 検索欄に `@terraformoss` と入力すると Terraformoss のアイテムが表示されます。
3. 苔玉を選んで `U`（使い道）を押すと、苔ブロックのクラフトレシピが表示されます。
4. 2重苔石を選んで `R`（レシピ）を押すと、苔ブロック ×9 のクラフトレシピが表示されます。
5. 苔玉で `U` を押すと「プレス加工」「粉砕加工」、苔板で `U` を押すと「成形加工」カテゴリ（必要 MoE と対応装置付き）が表示されます。加工装置の GUI の矢印をクリックしても開きます。

詳しい開発情報は [docs/development.md](docs/development.md)、設計は [docs/architecture.md](docs/architecture.md)、進捗は [docs/implementation-status.md](docs/implementation-status.md) を参照してください。
