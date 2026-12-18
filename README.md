# Nether Coords

Minecraft 26.3 (Fabric) 用のクライアント専用 mod です。
画面上（位置は設定で変更可能）に、オーバーワールドの座標と、それに対応するネザーの座標（X・Z を 1/8）を表示します。

- オーバーワールドにいるとき: 現在地（緑）と対応するネザー座標（灰）
- ネザーにいるとき: 対応するオーバーワールド座標（灰）と現在地（赤）
- ジ・エンドなど: 現在地のみ
- `N` キーで表示/非表示を切り替え（操作設定で変更可能）
- Mod Menu の mod 一覧から設定画面を開ける（Mod Menu は任意）
- 設定画面を開くショートカットキーも操作設定で割り当て可能（初期状態は未割り当て）

## 設定

Mod Menu の mod 一覧で「Nether Coords」の設定ボタンを押すか、操作設定で割り当てたキーを押すと設定画面が開きます。変更はすぐに HUD に反映され、「完了」で保存、「キャンセル」か Esc で元に戻ります。

設定は `config/nethercoords.json` に保存されます。このファイルを直接書き換えて保存しても、約 1 秒で反映されます。

```json
{
  "anchor": "TOP_LEFT",
  "offsetX": 4,
  "offsetY": 4,
  "backgroundOpacity": 0.56,
  "xColor": "#FF5555",
  "yColor": "#55FF55",
  "zColor": "#55FFFF"
}
```

- `anchor`: 表示の基準位置。`TOP_LEFT` `TOP_CENTER` `TOP_RIGHT` `MIDDLE_LEFT` `MIDDLE_RIGHT` `BOTTOM_LEFT` `BOTTOM_CENTER` `BOTTOM_RIGHT` のいずれか
- `offsetX` / `offsetY`: 基準位置から画面の内側へずらす量（GUI スケール適用後のピクセル）。中央寄せのときは右・下方向へのずれ。負の値も使えます
- `backgroundOpacity`: 背景の不透明度。`0.0`（透明）〜 `1.0`（真っ黒）
- `xColor` / `yColor` / `zColor`: X・Y・Z の数値の文字色（`#RRGGBB`）。読めない値のときは既定の色になります

## 必要なもの

- Minecraft 26.3
- Fabric Loader 0.20.1 以上
- Fabric API
- Mod Menu 21.0.3 以降（任意。設定画面を一覧から開く場合）

## ビルド

Java 25 が必要です。

```
./gradlew build
```

`build/libs/nether-coords-<version>.jar` が mod 本体です。
