# Design Notes

このプロジェクトでは、取引明細CSVインポートバッチを題材に、Javaアプリケーションでよく使う設計判断を実装例として残します。

特定の書籍や章立ての写経ではなく、バッチ処理で自然に出てくる判断をこのプロジェクト向けに再編しています。

## 設計判断一覧

| 観点 | 方針 | 主な反映箇所 |
| --- | --- | --- |
| 名前付き生成 | 生成意図がある場合はstatic factory methodで表す | `TransactionRecord.fromCsvColumns`, `ImportResult.success/failure/parseFailure`, `ImportReport.from`, `TransactionImportOptions.defaults` |
| 実行オプション | 任意設定やbooleanが増えやすい入力はBuilderで組み立てる | `TransactionImportOptions.builder`, `TransactionImportOptions.toBuilder` |
| DI優先 | Spring管理Beanは独自Singletonにせず、DIで組み立てる | `TransactionImportRunner`, `TransactionImportService`, `ClasspathTransactionCsvReader` |
| Utility | static utilityは`final class` + `private constructor`でインスタンス化を防ぐ | `CsvUtils` |
| 再利用可能オブジェクト | 毎回作る必要がないものは`static final`で保持する | `TransactionRecord.CSV_DATE_FORMATTER` |
| 参照保持 | キャッシュやListenerを持たない単純な検証では、参照解放用の処理を作らない | `TransactionValidator` |
| リソース解放 | ファイルやStreamは明示的なライフサイクルで閉じる | `ClasspathTransactionCsvReader.readRows` |
| 値の同一性 | CSV行を表すrecordは標準の`equals/hashCode`を利用する | `TransactionRecord` |
| 文字列表現 | record標準表現で十分なものは自前実装しない。入力行を丸ごと持つ結果だけ出力対象を制御する | `ImportResult.toString` |
| コピー | `clone`は使わず、必要な場合は`toBuilder`で任意設定をコピーする | `TransactionImportOptions.toBuilder` |
| 並び順 | レポート出力に必要な自然順序だけを定義する | `TransactionRecord.compareTo`, `ImportReport.from` |

## 補足

- `TransactionRecord`は、CSVから作られる値オブジェクトとしてrecord標準の全フィールド一致を同一性にしています。
- `TransactionRecord`の自然順序は、取引日、取引IDを主軸にしています。同じ取引日・取引IDの行でも順序が安定するよう、残りのフィールドもタイブレークに使っています。
- `TransactionRecord`や`ImportReport`はrecord標準の`toString`を利用します。将来、カード番号などの機微情報を含む場合は、自前のマスク方針を追加します。
- `ImportResult`は明細単位の処理結果で、parse失敗時の`rawLine`が入力値を丸ごと含むため、自前`toString`で出力対象から外しています。コード生成ツールを使う場合も、同様に除外対象を明示します。
- `TransactionImportOptions`には、将来のDB書き込み、検証のみ実行、外部認証取得、失敗通知などの任意設定を置く想定です。
