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
| Record as Value Object | 全フィールド一致でよい値オブジェクトはrecordに任せ、`equals/hashCode/toString`の手書きを避ける | `TransactionRecord`, `ImportReport`, `CsvRow` |
| Custom `toString` | record標準出力では出したくない値がある場合だけ、自前で出力内容を制御する | `ImportResult.toString` |
| Avoid `clone` | コピーが必要な場合は`clone`ではなく、copy factoryや`toBuilder`を検討する | `TransactionImportOptions.toBuilder` |
| Natural Ordering | ログやレポートで自然な並び順が必要な値だけ`Comparable`を実装する | `TransactionRecord.compareTo`, `ImportResult.reportOrder` |
| No Retained References | キャッシュ、Listener、コールバックを持たない処理では、不要な参照解放処理を作らない | `TransactionValidator` |
| Persistence方式の選択 | 大量データ処理やバッチでは、JPAよりも明示的なSQLやJDBC系の方が処理内容を把握しやすい場合がある | 今回はJPA Entityを作らず、CSV行はrecordの値オブジェクトとして扱う。DB連携を追加する場合も、まずは`JdbcTemplate`、`NamedParameterJdbcTemplate`、MyBatis、明示的なRepository実装を検討する |
| Generics over raw types | `List`や`Map`の要素型をコンパイル時に保証したいとき | `List<CsvRow>`, `List<ImportResult>`のように型引数を明示する |
| List over arrays | ジェネリックな値の集まりを扱うとき | CSV行、検証メッセージ、インポート結果は配列ではなく`List`で扱う |
| Standard API first | 汎用的なジェネリック処理を自作したくなったとき | `List.copyOf`, `List.of`, `Map.of`など標準APIで足りるなら自作しない |
| Generic result type | 複数ユースケースで同じ結果型を自然に共有できるとき | 今回の`ImportResult`は取引明細専用なので具体型を優先し、必要になったら`ImportResult<T>`を検討する |
| Bounded wildcard | 入力コレクションの柔軟性を上げたいとき | 今回は`List<ImportResult>`で十分とし、API利用者が増えたら`Collection<? extends ...>`を検討する |
| Avoid generic varargs | ヒープ汚染やunchecked warningを避けたいとき | 複数の値はvarargsではなく`Collection`で受け取る |
| Typed metadata container | `Map<String, Object>`を避けて型安全にメタデータを扱いたいとき | 将来`ImportContext`や`TypedKey<T>`として検討する |

## クラスとインタフェース周りの実装テクニック

| 番号 | テクニック | 今回の反映 |
| --- | --- | --- |
| 15 | アクセス可能性を最小限にする | Serviceの依存フィールドを`private final`にし、内部補助メソッドを`private`にする |
| 16 | publicクラスでpublicフィールドを公開しない | `TransactionRecord`や`ImportReport`はrecordのアクセサで値を公開する |
| 17 | 可変性を最小限にする | 値オブジェクトはrecordを使い、`List.copyOf`で防御的コピーを行う |
| 18 | 継承よりコンポジションを選ぶ | `TransactionImportService`がCSV読込と検証をDIされた部品へ委譲する |
| 19 | 継承前提でないクラスは継承させない | Service、Runner、Reader、Validator実装を`final`にする |
| 20 | 抽象クラスよりinterfaceを選ぶ | `TransactionValidator`をinterface化し、`DefaultTransactionValidator`へ実装を分ける |
| 21 | interfaceは後の変更を考えて小さく保つ | `TransactionCsvReader`と`TransactionValidator`は単一責務のメソッドだけを持つ |
| 22 | interfaceを定数置き場にしない | CSV列数や区切り文字はinterfaceではなく、利用箇所近くの`private static final`に置く |
| 23 | タグ付きクラスよりクラス分離を検討する | `ImportResult`はまだ簡単な結果表現に留め、振る舞いが増えたら成功/失敗の分離を検討する |
| 24 | 非staticメンバークラスよりstaticメンバークラスを選ぶ | `TransactionImportOptions.Builder`を`static`メンバークラスにする |
| 25 | 1ソースファイルに1トップレベルクラス | `DefaultTransactionValidator`は`TransactionValidator.java`へ同居させず、別ファイルに分ける |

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

このプロジェクトでは、`TransactionImportService`が`TransactionCsvReader`や`TransactionValidator`を部品として持ち、処理を委譲します。これは具体クラスを直接持つことだけを意味せず、`interface + 実装クラス + DI`で抽象に依存する形もコンポジションとして扱います。

継承を使ってよいのは、`CsvImportException extends RuntimeException`のように本当に「A is a B」と言える場合、またはフレームワークが継承を前提にしている場合に限ります。共通処理を呼びたいだけの`extends BaseService`や`extends CommonValidator`は避けます。

継承で拡張する予定がない具象クラスは`final`にします。差し替えたい場合は、具象クラスを継承するのではなく、interfaceの別実装を追加します。

### Interface and Implementation

interfaceは、呼び出し側が依存してよい契約だけを表します。

実装クラスにinterfaceへ存在しないpublicメソッドを増やすと、呼び出し側が具体クラスに依存しやすくなります。そうなると、`TransactionValidator`を別実装へ差し替える設計が崩れます。

実装クラス固有の処理が必要な場合は、まず`private`な補助メソッドに閉じます。外から呼ぶ必要があるなら、それは本当にinterfaceの契約に含めるべきか、別のinterfaceに分けるべきかを検討します。

`@Override`は設計の主役ではなく、interfaceや親クラスのメソッドとシグネチャが一致していることをコンパイラに検証させるための補助です。

### Record as Value Object

recordは標準で`equals`、`hashCode`、`toString`を持ちます。

`TransactionRecord`はCSVから作られる値オブジェクトとして、record標準の全フィールド一致を同一性にしています。独自の同一性が必要になったら、recordのまま進めるか通常classに切り替えるかを検討します。

このプロジェクトでは、`TransactionRecord`、`ImportReport`、`CsvRow`のように、CSVから作られる値や集計結果を表すものにはrecordを使います。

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

CSV行、検証結果、インポート結果のような集まりは、`List<CsvRow>`や`List<ImportResult>`として表現します。これにより、実行時の`ClassCastException`ではなく、コンパイル時に型の不一致を検出できます。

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
