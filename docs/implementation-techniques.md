# Implementation Techniques

このメモは、取引明細CSVインポートバッチの仕様説明ではなく、Javaアプリケーションで使う実装テクニックを整理するためのものです。

それぞれのテクニックについて、使いどころ、採用理由、このプロジェクトでの反映箇所を残します。特定の書籍の章立てをそのまま写すのではなく、実装中に思い出しやすい単位に再編しています。

## 実装テクニック一覧

| テクニック | 使いどころ | このプロジェクトでの反映 |
| --- | --- | --- |
| static factory method | コンストラクタだけでは生成意図が読み取りにくいときに使う。`new`より名前で意味を伝えられる | `TransactionRecord.fromCsvColumns`, `ImportResult.success/failure/parseFailure`, `ImportReport.from`, `TransactionImportOptions.defaults` |
| Builder | 任意項目が多い、booleanが増える、後からオプションが増えそうな値を作るときに使う | `TransactionImportOptions.builder`, `TransactionImportOptions.toBuilder` |
| Constructor Injection | 依存オブジェクトをクラス内で`new`せず、外から渡して差し替えやすくする | `TransactionImportRunner`, `TransactionImportService`, `ClasspathTransactionCsvReader` |
| Lombok `@RequiredArgsConstructor` | `final`フィールドを引数に取るコンストラクタを自動生成し、DI用の定型コードを減らす | `TransactionImportRunner`, `TransactionImportService`, `ClasspathTransactionCsvReader` |
| Spring Bean Singleton | Spring管理クラスでは独自Singletonを作らず、Beanスコープに任せる | `@Component`, `@Service`を付けたクラス |
| Utility Class | 状態を持たないstatic helperは、`final class`と`private constructor`でインスタンス化を防ぐ | `CsvUtils` |
| Reusable Constant Object | `DateTimeFormatter`など毎回作る必要がないものは`static final`で保持する | `TransactionRecord.CSV_DATE_FORMATTER` |
| Resource Lifecycle | ファイルやStreamのようなCloseableは、処理範囲を明確にして確実に閉じる | `ClasspathTransactionCsvReader.readRows` |
| Record as Value Object | 全フィールド一致でよい値オブジェクトはrecordに任せ、`equals/hashCode/toString`の手書きを避ける | `TransactionRecord`, `ImportReport`, `TransactionCsvLine` |
| Custom `toString` | record標準出力では出したくない値がある場合だけ、自前で出力内容を制御する | `ImportResult.toString` |
| Avoid `clone` | コピーが必要な場合は`clone`ではなく、copy factoryや`toBuilder`を検討する | `TransactionImportOptions.toBuilder` |
| Natural Ordering | ログやレポートで自然な並び順が必要な値だけ`Comparable`を実装する | `TransactionRecord.compareTo`, `ImportResult.reportOrder` |
| No Retained References | キャッシュ、Listener、コールバックを持たない処理では、不要な参照解放処理を作らない | 現時点では該当する状態保持処理を作らない |
| Persistence方式の選択 | 大量データ処理やバッチでは、JPAよりも明示的なSQLやJDBC系の方が処理内容を把握しやすい場合がある | 今回はJPA Entityを作らず、CSV行はrecordの値オブジェクトとして扱う。DB連携を追加する場合も、まずは`JdbcTemplate`、`NamedParameterJdbcTemplate`、MyBatis、明示的なRepository実装を検討する |
| Generics over raw types | `List`や`Map`の要素型をコンパイル時に保証したいとき | `List<TransactionCsvLine>`, `List<ImportResult>`のように型引数を明示する |
| List over arrays | ジェネリックな値の集まりを扱うとき | CSV行、検証メッセージ、インポート結果は配列ではなく`List`で扱う |
| Standard API first | 汎用的なジェネリック処理を自作したくなったとき | `List.copyOf`, `List.of`, `Map.of`など標準APIで足りるなら自作しない |
| Generic result type | 複数ユースケースで同じ結果型を自然に共有できるとき | 今回の`ImportResult`は取引明細専用なので具体型を優先し、必要になったら`ImportResult<T>`を検討する |
| Bounded wildcard | 入力コレクションの柔軟性を上げたいとき | 今回は`List<ImportResult>`で十分とし、API利用者が増えたら`Collection<? extends ...>`を検討する |
| Avoid generic varargs | ヒープ汚染やunchecked warningを避けたいとき | 複数の値はvarargsではなく`Collection`で受け取る |
| Typed metadata container | `Map<String, Object>`を避けて型安全にメタデータを扱いたいとき | 将来`ImportContext`や`TypedKey<T>`として検討する |
| Enum as type-safe constants | 状態、種類、区分、コードなど固定された値集合を型安全に扱いたいとき | `TransactionStatus`, `CurrencyCode` |
| Enum fields over ordinal | enumの表示順、エラーコード、優先度などに意味を持たせたいとき | 今回はordinalに業務的な意味を持たせず、必要になればenumフィールドを追加する |
| EnumSet for allowed values | enum値の許可リストや有効化オプションを表したいとき | 今回は複数選択要件がないため導入せず、必要になった場合だけ検討する |
| EnumMap | enumごとの集計を型安全に扱いたいとき | `ImportReport`でステータス別件数を`EnumMap<TransactionStatus, Long>`に集計する |
| Avoid behavior-heavy enum | enumに業務処理や外部依存を持たせたくなったとき | ユースケース固有の検証が必要になったら、enumではなくValidator Beanに分離する |
| Annotation over naming pattern | 命名規約ではなく明示的なメタ情報を使いたいとき | Spring/JUnitの標準アノテーションを利用し、独自命名規約に依存しない |
| Consistent `@Override` | interface実装やメソッド上書きをコンパイラに検証させたいとき | Reader実装、Comparable、toString |
| Marker interface | 型として制約を表したいとき | `ImportCommand`などが必要になった場合に検討する |
| Lambda over anonymous class | 関数型インタフェースを簡潔に実装したいとき | `ImportResult.reportOrder`で無名クラスではなくラムダを使う |
| Method reference | 既存メソッドを呼ぶだけのラムダを簡潔にしたいとき | `ImportResult::isFailure`, `ImportResult::record`, `TransactionRecord::status` |
| Standard functional interface | 汎用的な関数を引数に渡したいとき | `Comparator`や`Predicate`相当の処理は標準APIを使い、業務契約は独自interfaceにする |
| Stream with care | データ変換や集計を読みやすく書きたいとき | 失敗結果の抽出・並び替え、ステータス別集計に使う。例外処理が絡む1行処理はfor文にする |
| Side-effect-free stream | Stream内で外部状態を変更したくないとき | `ImportReport`のステータス別件数は外部Map更新ではなくcollectorで作る |
| Collection over Stream return type | 呼び出し側が扱いやすいAPIにしたいとき | `TransactionCsvReader.readRows`は`Stream`ではなく`List<TransactionCsvLine>`を返す |
| Avoid parallelStream | 安易な並列化による不安定さを避けたいとき | 初期実装では`parallelStream()`を使わず、必要ならExecutorService等を検討する |
| Parameter validation | publicメソッドや外部入力の前提条件を早期に検査したいとき | `TransactionRecord.fromCsvColumns`, `TransactionImportService.importFile`, `TransactionCsvLine` |
| Defensive copy | 可変コレクションを内部状態として保持するとき | `ImportResult.messages`, `ImportReport.failureResults`, `ImportReport.statusCounts` |
| Careful method signature | 呼び出し側に誤用されにくいAPIを作りたいとき | boolean引数を並べず、`TransactionImportOptions`にまとめる |
| Avoid confusing overloads | 引数違いのメソッドが増えて呼び出し側が迷うとき | オプション違いはoverloadではなくOptionsやstatic factoryへ寄せる |
| Careful varargs | 複数要素を受け取るAPIを作るとき | generic varargsは避け、`List<ImportResult>`などCollection/Listで受け取る |
| Empty collection over null | 0件結果を安全に返したいとき | `messages`, `failureResults`, `statusCounts`はnullではなく空コレクションを返す |
| Optional return with care | 単一値が存在しない可能性を表したいとき | CSVパースのように失敗理由が必要な処理はOptionalではなくResult型で表現する |
| Public API documentation | 呼び出し側に契約を伝えたいとき | public interface / record / service methodに最低限のJavadocを書く |
| Minimize local variable scope | 変数の誤用や不要な状態保持を減らしたいとき | ローカル変数は必要な直前で宣言し、メソッド先頭にまとめない |
| Enhanced for loop | indexが不要なループを安全に書きたいとき | CSV行の逐次処理は拡張for文を使い、行番号は`TransactionCsvLine`に持たせる |
| Use standard libraries | 自前実装を減らし、安全な標準APIを使いたいとき | `LocalDate`, `DateTimeFormatter`, `BigDecimal`, `List.copyOf`, `Objects.requireNonNull`, `Duration` |
| Exact numeric type | 金額を正確に扱いたいとき | `amount`は`BigDecimal`で扱い、float/doubleを使わない |
| Primitive over boxed type | null不要な数値/真偽値を扱うとき | `dryRun`, `successCount`, `failureCount`, `elapsedMillis`はプリミティブを使う |
| Avoid stringly typed code | 文字列で状態や日付や金額を扱いたくないとき | CSV読込後は`enum`, `LocalDate`, `BigDecimal`に変換する |
| StringBuilder for repeated concatenation | ループ内で大量の文字列を連結するとき | 現時点では大量の文字列連結を作らず、必要になったら`StringBuilder`を使う |
| Interface as reference type | 実装詳細に依存したくないとき | public APIは`List`や`Map`で返し、内部だけ`ArrayList`や`EnumMap`を使う |
| Interface over reflection | 動的生成より型安全な差し替えをしたいとき | Readerなどの差し替えはreflectionではなくinterfaceとSpring DIで行う |
| Avoid native methods | JVM外の実装依存を避けたいとき | このプロジェクトではnative methodを採用しない |
| Optimize after measurement | 性能改善を安全に進めたいとき | `TransactionImportRunner`で処理時間をログ出力し、測定後に改善する |
| Naming conventions | 読みやすく一貫したコードにしたいとき | Java標準の命名規則に従い、役割が伝わる名前を付ける |
| Exception only for exceptional cases | 通常分岐と異常系を分けたいとき | 行単位のパース失敗は例外で止めず、`ImportResult`で返す |
| Result type for row-level failure | 一部の行が失敗してもバッチを継続したいとき | `ImportResult.success/failure/parseFailure` |
| Avoid excessive checked exceptions | 呼び出し側をtry-catchだらけにしたくないとき | CSV行単位の失敗はchecked exceptionにしない |
| Standard exceptions | 意味が合う標準例外を使いたいとき | `IllegalArgumentException`, `Objects.requireNonNull` |
| Exception translation | 低レベル例外をアプリ文脈の例外へ変換したいとき | `IOException`を`CsvReadException`へ変換する |
| Document thrown exceptions | public APIの契約を明示したいとき | reader / parser / enum変換メソッドのJavadocに例外条件を書く |
| Failure-capture message | 障害調査しやすい例外メッセージにしたいとき | fileName, column count, column nameなどを含め、rawLine全体は避ける |
| Failure atomicity | 失敗時に中途半端な状態を残したくないとき | 行単位結果を集め、最後に`ImportReport`を生成する |
| Do not ignore exceptions | 例外の握りつぶしを避けたいとき | catchした例外は再スローまたは`ImportResult`化する |

## クラスとインタフェース周りの実装テクニック

| 番号 | テクニック | 今回の反映 |
| --- | --- | --- |
| 15 | アクセス可能性を最小限にする | Serviceの依存フィールドを`private final`にし、内部補助メソッドを`private`にする |
| 16 | publicクラスでpublicフィールドを公開しない | `TransactionRecord`や`ImportReport`はrecordのアクセサで値を公開する |
| 17 | 可変性を最小限にする | 値オブジェクトはrecordを使い、`List.copyOf`で防御的コピーを行う |
| 18 | 継承よりコンポジションを選ぶ | `TransactionImportService`がCSV読込と検証をDIされた部品へ委譲する |
| 19 | 継承前提でないクラスは継承させない | Service、Runner、Reader、Validator実装を`final`にする |
| 20 | 抽象クラスよりinterfaceを選ぶ | `TransactionCsvReader`をinterfaceにし、CSV読込の実装詳細を差し替え可能にする |
| 21 | interfaceは後の変更を考えて小さく保つ | `TransactionCsvReader`はCSV行を読む単一責務のメソッドだけを持つ |
| 22 | interfaceを定数置き場にしない | CSV列数や区切り文字はinterfaceではなく、利用箇所近くの`private static final`に置く |
| 23 | タグ付きクラスよりクラス分離を検討する | `ImportResult`はまだ簡単な結果表現に留め、振る舞いが増えたら成功/失敗の分離を検討する |
| 24 | 非staticメンバークラスよりstaticメンバークラスを選ぶ | `TransactionImportOptions.Builder`を`static`メンバークラスにする |
| 25 | 1ソースファイルに1トップレベルクラス | `TransactionStatus`や`CurrencyCode`は、それぞれ専用ファイルに分ける |

## メモ

### static factory method

生成処理に意味がある場合は、コンストラクタよりも名前付きメソッドのほうが読みやすくなります。

例として、`ImportResult.success(...)`と`ImportResult.failure(...)`は、同じ`ImportResult`を作っていても意図が違うことを呼び出し側に伝えます。

### Builder

CSV行そのものは列順に値を詰めるだけなので、`TransactionRecord`ではBuilderを使っていません。

一方、`TransactionImportOptions`は将来のDB書き込み、検証のみ実行、外部認証取得、失敗通知などの任意設定が増えやすいため、Builderの題材にしています。

### Constructor Injection and Lombok

DI対象の依存は`private final`フィールドにして、コンストラクタで受け取ります。

このプロジェクトでは実務寄りに、Lombokの`@RequiredArgsConstructor`でそのコンストラクタを生成します。Springは生成されたコンストラクタを使ってBeanを注入します。

### Composition Over Inheritance

業務ロジックの再利用目的で継承を使う場面は、Spring Bootのアプリケーションコードではかなり少ないです。

継承は親クラスの実装詳細に子クラスが引きずられやすく、変更の影響範囲も読みにくくなります。`BaseService`や`AbstractValidator`を作って共通処理を使い回したくなったら、まず部品クラスへ切り出してDIできないかを考えます。

このプロジェクトでは、`TransactionImportService`が`TransactionCsvReader`を部品として持ち、CSV読込を委譲します。これは具体クラスを直接持つことだけを意味せず、`interface + 実装クラス + DI`で抽象に依存する形もコンポジションとして扱います。

継承を使ってよいのは、`CsvImportException extends RuntimeException`のように本当に「A is a B」と言える場合、またはフレームワークが継承を前提にしている場合に限ります。共通処理を呼びたいだけの`extends BaseService`や`extends CommonValidator`は避けます。

継承で拡張する予定がない具象クラスは`final`にします。差し替えたい場合は、具象クラスを継承するのではなく、interfaceの別実装を追加します。

### Interface and Implementation

interfaceは、呼び出し側が依存してよい契約だけを表します。

実装クラスにinterfaceへ存在しないpublicメソッドを増やすと、呼び出し側が具体クラスに依存しやすくなります。そうなると、`TransactionCsvReader`を別実装へ差し替える設計が崩れます。

実装クラス固有の処理が必要な場合は、まず`private`な補助メソッドに閉じます。外から呼ぶ必要があるなら、それは本当にinterfaceの契約に含めるべきか、別のinterfaceに分けるべきかを検討します。

`@Override`は設計の主役ではなく、interfaceや親クラスのメソッドとシグネチャが一致していることをコンパイラに検証させるための補助です。

### Record as Value Object

recordは標準で`equals`、`hashCode`、`toString`を持ちます。

`TransactionRecord`はCSVから作られる値オブジェクトとして、record標準の全フィールド一致を同一性にしています。独自の同一性が必要になったら、recordのまま進めるか通常classに切り替えるかを検討します。

このプロジェクトでは、`TransactionRecord`、`ImportReport`、`TransactionCsvLine`のように、CSVから作られる値や集計結果を表すものにはrecordを使います。

### Recordを使わない方がよい場合

recordは、不変データを運ぶ値オブジェクトやDTOに向いています。特に、全フィールド一致を同一性として扱ってよい場合は、`equals`、`hashCode`、`toString`を標準実装に任せられるため有効です。

一方で、次のような場合はrecordではなく通常classも検討します。

- 業務上の同一性が全フィールド一致ではない
- 一部フィールドを`toString`から常に除外したい
- 状態遷移を持つ
- mutableなライフサイクルを持つ
- JPA Entityとして扱う
- フレームワーク都合で引数なしコンストラクタやproxy生成が必要になる
- 将来的に振る舞いや制約を多く持つドメインオブジェクトになる

特にJPA Entityは、recordとは相性がよくありません。JPA Entityは通常、永続化コンテキスト、変更検知、proxy、引数なしコンストラクタ、可変フィールドなどを前提にしやすいため、recordの「生成後に状態が変わらない値」という性質とズレます。

このプロジェクトでは、CSVから読んだ値はrecordで扱います。DB永続化用のモデルが必要になった場合も、CSV用recordと永続化用モデルは分けて考えます。

### Custom `toString`

`TransactionRecord`や`ImportReport`はrecord標準の`toString`で十分です。

`ImportResult`はparse失敗時の`rawLine`が入力値を丸ごと含むため、自前`toString`で出力対象から外しています。コード生成ツールを使う場合も、除外対象を明示する設計にします。

### Natural Ordering

自然順序は「その型を並べるなら通常この順」と言える場合だけ定義します。

`TransactionRecord`では、取引日、取引IDを主軸にしています。同じ取引日・取引IDの行でも順序が安定するよう、残りのフィールドもタイブレークに使っています。

### Generics over raw types

raw typeは使わず、`List`や`Map`には必ず型引数を付けます。

CSV行、検証結果、インポート結果のような集まりは、`List<TransactionCsvLine>`や`List<ImportResult>`として表現します。これにより、実行時の`ClassCastException`ではなく、コンパイル時に型の不一致を検出できます。

`new ArrayList<>()`の`<>`はdiamond演算子です。左辺が`List<ImportResult>`なら、右辺の`ArrayList`も`ImportResult`を要素に持つものとして推論されます。そのため、通常は`new ArrayList<ImportResult>()`まで書く必要はありません。

unchecked warningも放置しません。`@SuppressWarnings("unchecked")`は安易に使わず、必要になった場合も最小スコープに限定し、なぜ安全と言えるかをコメントで残します。

### List over arrays

ジェネリックな値の集まりは配列ではなく`List`で扱います。

CSV行、検証メッセージ、インポート結果は配列ではなく`List`を使います。`List`は`List.copyOf`と組み合わせることで、不変に近い値オブジェクトにも使いやすくなります。

配列は実行時に要素型を持ち、ジェネリックは主にコンパイル時に型を検査します。この2つを混ぜると警告や`ClassCastException`の原因になりやすいため、このプロジェクトでは基本的に`List`を優先します。

### Generic result type

成功時に値を持ち、失敗時にエラーを持つような結果型は、必要に応じてジェネリック化します。

`ImportResult<T>`のようにすれば、成功時に何の値が入っているかをコンパイル時に表現できます。

ただし、このプロジェクトの`ImportResult`は取引明細CSVインポート専用です。現時点で成功時の値は`TransactionRecord`だけなので、`ImportResult<T>`にはしません。型パラメータは、複数のユースケースで同じ結果型を自然に共有できるようになったときだけ検討します。

### Standard API first

現代Javaでは、ジェネリックメソッドを自作しなくても、標準APIで足りる場面が多いです。

例えば、コピーや不変化が目的なら`List.copyOf`を使います。空や固定値のリストなら`List.of`を使います。Mapも単純な固定値なら`Map.of`を使えます。

このプロジェクトでは、汎用的な`copyOf` helperや`first` helperを無理に作りません。自作する場合は、`Object`やraw typeに逃げるのではなく、`<T>`を使って呼び出し側のキャストを不要にします。

この領域の学びは「高度なジェネリックを増やす」ことではありません。型が分かっているなら型引数を明示し、標準APIで足りるなら自作しない、という判断を優先します。

### Bounded wildcard

入力として受け取るコレクションは、必要に応じて`Collection<? extends T>`を使います。

これにより、呼び出し側が`List<T>`以外の`Collection`実装や、`T`のサブタイプのコレクションを渡しやすくなります。

ただし、戻り値やフィールドにワイルドカードを広げすぎると読みにくくなります。今回の`ImportReport.from`はアプリケーション内部から`List<ImportResult>`で呼ぶだけなので、まずは具体的な引数型を優先します。ワイルドカードは主に、呼び出し側の種類が増えてから入力引数で使います。

### Avoid generic varargs

ジェネリック型の可変長引数は、ヒープ汚染やunchecked warningの原因になりやすいです。

このプロジェクトでは、ジェネリックな値の複数受け取りはvarargsではなく`Collection`で表現します。どうしてもvarargsが必要な場合だけ`@SafeVarargs`を検討し、メソッド内で配列を書き換えないことを保証します。

### Typed metadata container

実行ID、ファイル名、開始時刻、dryRunなどのメタデータを雑に`Map<String, Object>`で扱うと、取り出し時にキャストが必要になり型安全性が落ちます。

必要になったら、`TypedKey<T>`を使った型安全なメタデータコンテナを検討します。ただし初期実装では過剰設計になりやすいため、今すぐ導入しません。

### Enum as Type-safe Constants

取引ステータス、通貨、検証エラーコードなど、取り得る値が固定されているものは`String`や`int`定数ではなくenumで表現します。

CSVから読み取る値は文字列ですが、アプリ内部では`TransactionStatus`や`CurrencyCode`として扱います。これにより、扱える値を型で制限できます。

enumはJava言語側で固定インスタンスとして管理されるため、Spring BeanのようにDIする対象ではありません。そのため、enumには業務処理や外部依存を持たせず、型安全な定数群として扱います。

このプロジェクトでは、`TransactionRecord`の`status`と`currency`を文字列ではなくenumにしています。

### Enum fields over ordinal

enumの`ordinal()`に業務的な意味を持たせません。

宣言順を変えると`ordinal()`も変わるため、エラーコード、表示順、優先度、CSV列番号には使いません。必要な値は、enumのインスタンスフィールドとして明示します。

現時点では、`TransactionStatus`や`CurrencyCode`に表示順や外部コードを持たせていません。将来、エラーコードやレポート表示順が必要になったら、`ValidationErrorCode.code`や`ValidationErrorCode.reportOrder`のようなフィールドを追加します。

### EnumSet for Allowed Values

複数のenum値を組み合わせる場合は、`int`ビットフラグではなく`EnumSet`を使います。

主な用途は、ドメインオブジェクトそのものではなく、処理条件やオプションです。

- 処理対象にする明細区分
- 出力対象にするステータス
- 有効化する検証カテゴリ

現時点で複数選択の要件がない場合は無理に導入しません。`int`ビットフラグや`List<String>`で許可リストを持ちたくなったら、`EnumSet`や`Set` of enumを検討します。

### EnumMap

enumごとの集計は、配列と`ordinal()`ではなく`EnumMap`を使います。

エラーコード別件数、取引ステータス別件数、通貨別件数などに向いています。キーがenumに限定されるため、`HashMap`よりも意図が明確になります。

このプロジェクトでは、`ImportReport`で取引ステータス別件数を`EnumMap<TransactionStatus, Long>`に集計します。

### Avoid Behavior-heavy enum

enumに業務ロジックを詰め込みすぎません。

enumはinterfaceを実装できますが、Spring Beanとして生成されるわけではありません。そのため、Repository、外部APIクライアント、設定値、Clockなどを自然にDIできません。

検証処理、パース処理、DB書き込み、通知処理などは、enumではなくinterface + 実装クラス + DIで表現します。

enumに持たせてよいのは、値に紐づく小さな属性や、値に閉じた単純な変換処理までです。このプロジェクトでは、明細として成立する最低限の不変ルールは`TransactionRecord`生成時に確認し、ユースケース固有の検証が必要になったらValidator Beanとして分離します。

### Annotation over naming pattern

名前で意味を判定する設計は避けます。

SpringやJUnitのように、処理対象やメタ情報はアノテーションで明示します。このプロジェクトでは独自アノテーションを無理に作らず、まずは標準的な`@Component`、`@Service`、`@Test`などを使います。

### Consistent `@Override`

interface実装や親クラスのメソッドを上書きする場合は、`@Override`を付けます。

これは読みやすさのためだけではなく、シグネチャミスをコンパイラに検出させるための補助です。設計の主役ではありませんが、Javaコードの基本的な安全装置として一貫して使います。

### Marker interface

メソッドを持たなくても、型として制約したい場合はマーカーinterfaceを検討します。

アノテーションはメタ情報には向いていますが、コンパイル時に「この型だけ受け取る」と表現したい場合はinterfaceの方が適しています。

ただし初期実装では過剰設計になりやすいため、必要になるまで導入しません。

### Lambda over Anonymous Class

関数型インタフェースをその場で実装するだけなら、無名クラスではなくラムダを使います。

このプロジェクトでは、`ImportResult.reportOrder`のような短いComparatorをラムダで表現します。ただし、ラムダが長くなったり、処理の意味が読み取りにくくなる場合は、無理にインライン化せず名前付きメソッドへ切り出します。

### Method Reference

ラムダが既存メソッドを呼ぶだけなら、メソッド参照を使います。

`ImportResult::isFailure`、`ImportResult::record`、`TransactionRecord::status`のように書くことで、Streamの流れを簡潔に表現できます。ただし、引数の意味が見えにくくなる場合や、少し条件を補足した方が読みやすい場合はラムダを優先します。

### Standard Functional Interface

汎用的な関数を表すだけなら、標準の関数型インタフェースを使います。

Comparator、Predicate、Function、Consumer、Supplierなどで表現できる処理のために、独自の関数型interfaceを増やしすぎません。

一方で、業務上の契約を表す場合は独自interfaceを定義します。例えばCSV読込は単なる関数ではなく、アプリケーションが入力として要求する契約なので`TransactionCsvReader`として名前を付けています。

### Stream with Care

Streamは、データ変換や集計の流れを読みやすく表現できる場合に使います。

失敗結果だけを抽出する、並び替える、ステータス別件数を集計する、といった処理には向いています。

一方で、例外処理、ログ出力、状態更新、複雑な分岐が多い処理では、for文の方が読みやすいことがあります。このプロジェクトでは、CSV 1行ごとのパース失敗を`ImportResult`へ変換する処理はfor文で明示しています。

Streamを使うこと自体を目的にせず、読みやすさを基準に選びます。

### Side-effect-free Stream

Streamの途中で外部のListやMapを更新する副作用は避けます。

`forEach`で外部コレクションに追加するのではなく、`toList`や`collect`で結果を作ります。集計も、外部Mapを直接更新するのではなく、collectorを使います。

このプロジェクトでは、`ImportReport`のステータス別件数を`Collectors.groupingBy`で作り、Map更新の副作用をStream外に漏らさないようにしています。

### Collection over Stream Return Type

メソッドの戻り値は、基本的に`Stream<T>`より`List<T>`や`Collection<T>`を選びます。

呼び出し側が複数回走査したり、サイズを確認したり、デバッグしやすくなるためです。

`TransactionCsvReader.readRows`は`List<TransactionCsvLine>`を返します。巨大ファイルを遅延処理したい場合はStreamを返す選択肢もありますが、その場合はファイルやReaderのcloseタイミングが曖昧にならないよう注意します。

### Avoid parallelStream

`parallelStream()`は安易に使いません。

CSV行が多い場合でも、並列化すれば必ず速くなるわけではありません。ログ順序、例外処理、DB接続、外部API、スレッドプール制御などが難しくなります。

並列化が必要になった場合は、`parallelStream()`ではなく、チャンク分割とExecutorService、CompletableFuture、Spring TaskExecutorを使い、スレッド数や例外処理を明示的に管理する方針にします。

### Parameter Validation

publicメソッドや外部入力を受け取るメソッドでは、入口でパラメータを検査します。

CSVは外部入力なので、列数、必須項目、数値、enum変換、日付形式などを早い段階で確認します。nullを許容しない引数には`Objects.requireNonNull`を使い、空文字や0以下の金額のような業務上不正な値は明示的に例外またはResult型として扱います。

例外メッセージには原因調査に必要な情報を入れます。ただし、機微情報やCSVの生行全体を不用意に例外やログへ出さないようにします。

### Defensive Copy

可変コレクションを内部状態として保持する場合は、防御的コピーを行います。

recordであっても、componentにListやMapのような可変コレクションを持つ場合、そのまま保持すると外部から変更される可能性があります。

このプロジェクトでは、`ImportResult.messages`、`ImportReport.failureResults`、`ImportReport.statusCounts`をcompact constructorでコピーします。これにより、static factory以外から生成された場合でも不変に近い状態を保てます。

防御的コピーは、外から渡されたコレクションそのものを保持しないためのコピーです。`List.copyOf`や`Map.copyOf`は外側の入れ物を変更不可の形でコピーします。

ただし、通常の防御的コピーでは中身の要素オブジェクトまでは複製しません。コピー元Listとコピー先Listは別の入れ物になりますが、中の`ImportResult`などは同じメモリ上のオブジェクトを指します。

deep copyは、入れ物だけでなく中に入っている要素オブジェクト自体も別インスタンスとして複製する考え方です。

このプロジェクトでは、要素の`ImportResult`や`TransactionRecord`もrecord中心の不変値として扱うため、まずは入れ物の防御的コピーで十分です。要素自体がmutableになった場合は、deep copyや専用DTOへの詰め替えを検討します。

### Careful Method Signature

メソッドの引数や戻り値は、呼び出し側の誤用を減らすように設計します。

boolean引数が増えると、呼び出し側で`true, false, true`の意味が分かりにくくなります。その場合は、`TransactionImportOptions`のようなOptionsオブジェクトにまとめます。

### Avoid Confusing Overloads

オーバーロードは便利ですが、引数の型や数が似ていると呼び出し側を迷わせます。

特に、ファイルパス、Resource、dryRunフラグのような違いで似たメソッドが増える場合は、Optionsオブジェクトや名前付きstatic factory methodを優先します。

### Careful Varargs

varargsは少数の値を簡単に渡せる一方で、ジェネリック型と組み合わせると警告やヒープ汚染の原因になります。

このプロジェクトでは、複数件の結果やエラーはvarargsではなく、Collection/Listで受け取ることを基本にします。例えば`ImportReport.from`は`List<ImportResult>`を受け取ります。

### Empty Collection over null

結果が0件の場合でも、nullではなく空コレクションを返します。

呼び出し側が毎回nullチェックする必要をなくし、for文やStreamでそのまま扱えるようにするためです。`ImportResult.success`は`messages`に`List.of()`を入れ、失敗がない場合もnullにしません。

### Optional Return with Care

Optionalは「存在しないかもしれない単一の戻り値」に使います。

フィールドや引数には基本的に使いません。コレクションの場合は`Optional<List<T>>`ではなく、空Listを返します。

CSVパースのように失敗理由を返したい処理では、Optionalだけでは情報が足りません。このプロジェクトでは、成功/失敗、行番号、失敗メッセージを持てる`ImportResult`で表現します。

### Public API Documentation

publicなinterface、record、主要メソッドにはJavadocを書きます。

特に、引数の前提、戻り値の意味、例外条件、null許容方針、処理の副作用を明示します。すべてを長文にするのではなく、呼び出し側が迷うところを短く書く方針にします。

### Minimize Local Variable Scope

ローカル変数は必要な直前で宣言し、できるだけ狭い範囲で使います。

変数の生存範囲が広いほど、途中で誤って使われたり、意味が変わったりしやすくなります。このプロジェクトでは、メソッド先頭に変数をまとめて宣言せず、読み込み、変換、集計の流れの近くで宣言します。

### Enhanced For Loop

indexが不要なループでは、通常のfor文より拡張for文を使います。

CSV行番号が必要な場合は、ループindexに頼るのではなく、`TransactionCsvLine`に`lineNumber`を持たせます。これにより、`i + 2`のような行番号計算をアプリケーション層に広げずに済みます。

### Use Standard Libraries

日付、金額、コレクション、不変化、nullチェック、時間計測などは、Java標準ライブラリやSpringの標準機能を優先します。

このプロジェクトでは、`LocalDate`、`DateTimeFormatter`、`BigDecimal`、`List.copyOf`、`Map.copyOf`、`Objects.requireNonNull`、`Comparator`、`Collectors`、Springの`ResourceLoader`を利用します。自前実装を増やすほど、バグや保守コストが増えます。

### Exact Numeric Type

金額にfloat/doubleは使いません。

取引金額は`BigDecimal`または最小通貨単位の整数で扱います。このプロジェクトでは、CSVの`amount`を文字列から`BigDecimal`へ変換します。

JPYのように小数が不要な通貨だけを扱うなら、将来`long minorUnits`のような最小通貨単位の値オブジェクトへ切り出す選択肢もあります。

### Primitive over Boxed Type

nullが意味を持たない値は、`Integer`や`Boolean`ではなく`int`や`boolean`を使います。

ボクシング型はnullやオートボクシングによるバグを招きやすいため、必要な場合だけ使います。ジェネリクスの値型、外部入力の未指定状態、Mapの集計値などではボクシング型が必要になることがあります。

### Avoid Stringly Typed Code

CSV上の値は文字列ですが、アプリ内部では適切な型へ変換します。

状態は`TransactionStatus`、通貨は`CurrencyCode`、日付は`LocalDate`、金額は`BigDecimal`で表現します。Stringのまま流すと、誤った値がコンパイル時に検出できません。

### StringBuilder for Repeated Concatenation

ループ内で大量の文字列を連結する場合は`StringBuilder`を使います。

単発の文字列連結やログ出力は過剰に気にしません。レポート本文を1つの巨大な文字列として生成するような処理が必要になった場合だけ、`StringBuilder`やWriterを検討します。

### Interface as Reference Type

公開APIでは、`ArrayList`や`HashMap`のような実装型ではなく、`List`や`Map`のようなinterface型で返します。

内部実装を後から変えやすくするためです。このプロジェクトでは、CSV行は`List<TransactionCsvLine>`、ステータス別件数は`Map<TransactionStatus, Long>`として公開します。内部では必要に応じて`ArrayList`や`EnumMap`を使います。

### Interface over Reflection

reflectionは型安全性が低く、実行時エラーになりやすいため、基本的に使いません。

Readerや将来のWriter/Notifierの差し替えは、クラス名文字列から動的生成するのではなく、interfaceとSpring DIで表現します。

### Avoid Native Methods

native methodは、このプロジェクトでは採用しません。

Java/Spring Bootの範囲で実装できるCSVインポートバッチでは、JVM外のコードに依存する必要がないためです。可搬性、デバッグ容易性、セキュリティを優先します。

### Optimize after Measurement

最初から複雑な最適化を入れず、まず正しく読みやすい実装にします。

性能問題が出た場合は、件数、処理時間、I/O、DB、メモリ使用量などを測定してから改善します。このプロジェクトでは、まず`TransactionImportRunner`で処理時間をログに出し、必要になった段階でチャンク処理やExecutorServiceを検討します。

### Naming Conventions

Javaの標準的な命名規則を守ります。

クラス名は`UpperCamelCase`、メソッド名と変数名は`lowerCamelCase`、定数とenum定数は`UPPER_SNAKE_CASE`にします。

また、`Util`や`Manager`のような曖昧な名前を避け、`TransactionCsvReader`、`ImportReport`、`TransactionCsvLine`のように役割が分かる名前を付けます。

### Exception only for Exceptional Cases

例外は通常の制御フローには使いません。

CSVの1行が不正であることは、バッチ処理では起こり得る通常の失敗です。そのため、行単位の失敗は例外でバッチ全体を止めるのではなく、`ImportResult`として表現します。

一方で、CSVファイル自体を読み込めない、リソースが存在しない、I/Oで失敗した、という状態はバッチを継続できないため例外として扱います。

### Result Type for Row-level Failure

CSVインポートでは、一部の行が失敗しても他の行は処理したい場合があります。

このプロジェクトでは、CSV 1行ごとの成功/失敗を`ImportResult`で表現し、最後に`ImportReport`へ集計します。`parseFailure`は行番号、元行、失敗メッセージを持てるため、`Optional.empty()`より障害調査に向いています。

### Avoid Excessive Checked Exceptions

checked exceptionを増やしすぎると、呼び出し側がtry-catchだらけになります。

このプロジェクトでは、行単位の失敗はResult型、バッチ継続不能な異常はRuntimeExceptionとして整理します。内部で発生した例外も、application層の境界では`ImportResult`や文脈あるRuntimeExceptionに変換します。

### Standard Exceptions

意味が合う場合は、独自例外ではなく標準例外を使います。

null不可引数には`Objects.requireNonNull`、不正な引数には`IllegalArgumentException`を使います。独自例外は、`CsvReadException`のようにアプリケーション文脈を表す意味がある場合だけ作ります。

### Exception Translation

低レベルの例外をそのまま上位へ漏らさず、アプリケーション文脈に合った例外へ変換します。

`ClasspathTransactionCsvReader`では、`IOException`を`CsvReadException`に変換します。呼び出し側は「I/Oの詳細」ではなく「CSV読込に失敗した」という意味で扱えます。

### Document Thrown Exceptions

public APIが投げる例外はJavadocに書きます。

呼び出し側が、どの異常を想定すべきか分かるようにするためです。`TransactionCsvReader.readRows`では、CSVリソースが存在しない、または読み込めない場合に`CsvReadException`を投げることを明示します。

### Failure-capture Message

例外メッセージには、調査に必要な情報を含めます。

CSV処理では、ファイル名、行番号、列名、期待する形式、エラーコードなどが有効です。ただし、rawLine全体や機微情報を不用意に出しません。

このプロジェクトでは、ファイル読込失敗には`fileName`を含め、`ImportResult.toString`では`rawLine`を出力しないようにしています。

### Failure Atomicity

失敗したときに中途半端な状態が残らないようにします。

このプロジェクトでは、行単位の処理結果を`List<ImportResult>`に集め、最後に不変に近い`ImportReport`を作ります。1行の失敗で集計オブジェクトが中途半端に壊れる形にはしません。

DB書き込みを追加する場合は、正常行だけを書き込むのか、全件rollbackするのか、partial updateを許すのかを明示します。

### Do not Ignore Exceptions

例外をcatchして何もしないコードを書きません。

バッチ継続不能な例外は文脈ある例外へ変換して再スローします。行単位の不正は握りつぶさず、`ImportResult.parseFailure`として記録します。

### Persistence方式の選択：JPAを使わない判断

このプロジェクトでは、現時点ではJPAを使いません。

理由は、この題材がCRUD中心のWebアプリではなく、取引明細CSVインポートバッチだからです。

JPAは、Entityのライフサイクル管理、関連の表現、変更検知、定型CRUDの削減には便利です。しかし、CSVインポートバッチでは、主な関心は次のような処理です。

- CSVを読む
- 行ごとにパースする
- バリデーションする
- 正常行と異常行を分ける
- 件数やエラーを集計する
- 必要であれば一括登録する
- 処理結果をレポートする

このような処理では、JPAの永続化コンテキストや変更検知よりも、データの流れとSQLを明示した方が読みやすくなります。

JPAを使うと、次のような暗黙挙動を意識する必要があります。

- いつSQLが発行されるのか
- いつflushされるのか
- Entityがmanagedなのかdetachedなのか
- 遅延ロードがどこで発生するのか
- N+1が起きていないか
- 大量Entityが永続化コンテキストに溜まらないか
- bulk insert/updateと相性が悪くないか

これらは、今回のようなバッチ処理では学習対象を増やしすぎます。また、recordを使った不変値オブジェクト中心の設計ともズレます。

そのため、このプロジェクトではJPAを採用せず、CSV行や処理結果はrecordで表現します。将来DB書き込みを追加する場合も、まずは以下を検討します。

- `JdbcTemplate`
- `NamedParameterJdbcTemplate`
- MyBatis
- 明示的なRepository実装
- バルクインサート用の専用Writer

JPAを全面的に否定するわけではありません。CRUD中心の管理画面や、Entityの状態変更を中心にした業務アプリではJPAが便利な場合もあります。

ただし、この取引明細CSVインポートバッチでは、JPAの抽象よりも、明示的なデータ処理、SQLの見通し、バッチ処理としての制御しやすさを優先します。

## 今回は薄く扱うテクニック

参考資料で扱われるテクニックの中には、Spring Bootや現在のJavaで書く場合、昔ほど強く意識しなくてよいものがあります。

ここでは「重要ではない」という意味ではなく、このプロジェクトの現在の題材では主役にしないものとして整理します。

### Springが吸収してくれるもの

| テクニック | 今回の扱い | 理由 |
| --- | --- | --- |
| 独自Singleton | 採用しない | `@Component`や`@Service`のBeanは、デフォルトでSpringがsingleton scopeとして管理するため |
| 依存オブジェクトの手動生成 | 採用しない | ServiceやReaderやValidatorはSpring DIで組み立てるため、クラス内で`new`しない |
| DI用コンストラクタの手書き | Lombokで省略 | `@RequiredArgsConstructor`で`private final`フィールド用のコンストラクタを生成し、Springがそれを使うため |
| 環境ごとの起動制御 | Spring profileで扱う | バッチを勝手に起動しない制御は、独自フラグより`@Profile("transaction-import")`に寄せるため |
| 外部リソース取得の詳細 | infrastructure層に寄せる | `ResourceLoader`などSpringの抽象を使い、application層からファイル取得の詳細を分離するため |

### 現在のJavaでは優先度が下がるもの

| テクニック | 今回の扱い | 理由 |
| --- | --- | --- |
| 値オブジェクトの`equals/hashCode/toString`手書き | recordに任せる | 全フィールド一致でよい値なら、record標準実装で十分なため |
| 単純DTOの通常class化 | recordを優先 | 不変データを運ぶだけなら、recordのほうが意図が明確で定型コードも少ないため |
| `clone`の実装 | 採用しない | コピーが必要なら`toBuilder`やcopy factoryのほうが読みやすく、finalフィールドとも相性がよいため |
| finalizerやCleanerへの依存 | 採用しない | リソース解放はtry-with-resourcesなど、処理範囲が明確な方法で扱うため |
| Utility classの多用 | 最小限にする | record、Service、Spring Beanに置ける処理はそちらへ寄せ、static helperは本当に汎用的なものだけにするため |
| 明細CSV生成でのBuilder | 採用しない | CSVは列順にパースしてそのまま値を作るため、今回の`TransactionRecord`ではコンストラクタ呼び出しで十分なため |

### 題材が育ったら検討するもの

| テクニック | 検討タイミング | 例 |
| --- | --- | --- |
| キャッシュの参照管理 | 外部マスタや認証トークンをキャッシュするとき | 不要になった参照の削除、TTL、最大件数 |
| 並行処理 | CSV行数が増え、逐次処理では遅くなったとき | `ExecutorService`, `CompletableFuture`, `ConcurrentHashMap` |
| 防御的コピー | 可変コレクションや可変オブジェクトを外へ渡すとき | `List.copyOf`, 可変Date系を避ける |
| 独自の同一性 | 全フィールド一致ではなく業務キーで比較したくなったとき | `transactionId`を同一性にするか、別のID型を作る |
| マスク付き文字列表現 | カード番号や個人情報を扱うようになったとき | `toString`から除外、ログ用DTO、マスク関数 |
| 型安全なメタデータコンテナ | 実行ID、開始時刻、実行ユーザーなど異なる型のメタデータが増えたとき | `Map<String, Object>`ではなく`ImportContext`や`TypedKey<T>`を検討する |
