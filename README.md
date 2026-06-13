# Transaction Import Batch

Spring Bootで「取引明細CSVインポートバッチ」を作りながら、Javaアプリケーションの実装テクニックを学ぶためのサンプルプロジェクトです。

完成形を先に作り込むのではなく、章やテーマごとに少しずつ実装を足してコミットしていける骨組みを優先しています。

## アプリ概要

- REST APIではなく、`CommandLineRunner`で起動するバッチアプリです。
- `transaction-import` profileが有効なときだけ、CSVインポートバッチが実行されます。
- `src/main/resources/sample-transactions.csv`を読み込みます。
- CSV行を`TransactionRecord`へ変換します。
- `TransactionValidator`で簡易バリデーションします。
- 正常行と異常行を`ImportReport`に集計し、最後にログ出力します。
- DB接続、外部CSVライブラリはまだ使いません。
- DI用コンストラクタ生成にはLombokを使います。

## 実行

```bash
./gradlew bootRun --args="--spring.profiles.active=transaction-import"
```

Windows PowerShellでは次のように実行できます。

```powershell
.\gradlew.bat bootRun --args="--spring.profiles.active=transaction-import"
```

profileを指定せずに起動した場合、`TransactionImportRunner`はBean登録されないため、CSVインポートは実行されません。

## パッケージ構成

- `presentation`: Spring Bootの起動口です。CLI/profileからアプリケーション処理を呼び出します。
- `application.service`: CSVインポートのユースケース処理を置きます。
- `application.report`: インポート結果を表すrecord/DTOを置きます。
- `application.port`: application層が外部入出力へ要求する境界を置きます。
- `application.validation`: CSVインポートの入力検証を置きます。
- `domain`: 取引明細などのドメインオブジェクトを置きます。
- `infrastructure`: classpath上のCSVファイルを開くなど、外部入出力の詳細を置きます。
- `util`: 汎用的なstatic utilityを置きます。

## 実装テクニックメモ

実装テクニックの概要と反映箇所は [docs/implementation-techniques.md](docs/implementation-techniques.md) にまとめています。

このプロジェクトでは、参考資料から得た考え方をそのまま章立てで写すのではなく、バッチ処理の題材に合わせて再編しています。

## 今後足していく候補

- DB書き込みや外部認証取得など、実行オプションが増えたタイミングで`TransactionImportOptions.Builder`を育てる
- ステータスや通貨を`enum`化する
- 例外設計を整理し、失敗理由を表す値オブジェクトを追加する
- `ExecutorService`や`CompletableFuture`で並行読み込みを試す
- 重複取引ID検出に`Map`や`ConcurrentHashMap`を使う
- `BigDecimal`の扱い、イミュータブル設計、防御的コピーを深掘りする
- テストをテーマごとに増やし、設計変更の差分をコミットで追えるようにする
