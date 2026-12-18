# Nether Coords

Minecraft 26.3 (Fabric) 用のクライアント専用 mod です。
画面左上に、オーバーワールドの座標と、それに対応するネザーの座標（X・Z を 1/8）を表示します。

- オーバーワールドにいるとき: 現在地（緑）と対応するネザー座標（灰）
- ネザーにいるとき: 対応するオーバーワールド座標（灰）と現在地（赤）
- ジ・エンドなど: 現在地のみ
- `N` キーで表示/非表示を切り替え（操作設定で変更可能）

## 必要なもの

- Minecraft 26.3
- Fabric Loader 0.20.1 以上
- Fabric API

## ビルド

Java 25 が必要です。

```
./gradlew build
```

`build/libs/nether-coords-<version>.jar` が mod 本体です。
