package transactionimport.application.service;

import java.util.Objects;

// Implementation Technique 17:
// 実行オプションはrecordで不変にし、setterではなくBuilderで生成する
/**
 * 取引明細CSVインポートの実行オプション。
 *
 * <p>boolean引数を直接並べず、Optionsオブジェクトとして呼び出し意図を表す。</p>
 */
public record TransactionImportOptions(
		String fileName,
		boolean dryRun,
		boolean validateOnly,
		boolean writeToDatabase,
		boolean fetchExternalAuth,
		boolean notifyOnFailure
) {

	public TransactionImportOptions {
		if (fileName == null || fileName.isBlank()) {
			throw new IllegalArgumentException("fileName must not be blank");
		}
	}

	// デフォルト値つきの生成意図をstatic factory methodの名前で表現する
	public static TransactionImportOptions defaults(String fileName) {
		return builder(fileName).build();
	}

	// 任意項目やboolean設定が増えやすい実行オプションはBuilderを利用する
	public static Builder builder(String fileName) {
		return new Builder(fileName);
	}

	// cloneは使わず、必要ならBuilderによるコピーを使う
	public Builder toBuilder() {
		return builder(fileName)
				.dryRun(dryRun)
				.validateOnly(validateOnly)
				.writeToDatabase(writeToDatabase)
				.fetchExternalAuth(fetchExternalAuth)
				.notifyOnFailure(notifyOnFailure);
	}

	// Implementation Technique 24:
	// Builderは外側インスタンスへの参照が不要なのでstaticメンバークラスにする
	public static class Builder {

		private final String fileName;
		private boolean dryRun = true;
		private boolean validateOnly = false;
		private boolean writeToDatabase = false;
		private boolean fetchExternalAuth = false;
		private boolean notifyOnFailure = false;

		private Builder(String fileName) {
			this.fileName = Objects.requireNonNull(fileName, "fileName");
		}

		public Builder dryRun(boolean dryRun) {
			this.dryRun = dryRun;
			return this;
		}

		public Builder validateOnly(boolean validateOnly) {
			this.validateOnly = validateOnly;
			return this;
		}

		public Builder writeToDatabase(boolean writeToDatabase) {
			this.writeToDatabase = writeToDatabase;
			return this;
		}

		public Builder fetchExternalAuth(boolean fetchExternalAuth) {
			this.fetchExternalAuth = fetchExternalAuth;
			return this;
		}

		public Builder notifyOnFailure(boolean notifyOnFailure) {
			this.notifyOnFailure = notifyOnFailure;
			return this;
		}

		public TransactionImportOptions build() {
			return new TransactionImportOptions(
					fileName,
					dryRun,
					validateOnly,
					writeToDatabase,
					fetchExternalAuth,
					notifyOnFailure);
		}
	}
}
