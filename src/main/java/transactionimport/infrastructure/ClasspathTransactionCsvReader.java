package transactionimport.infrastructure;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import transactionimport.application.input.CsvReadException;
import transactionimport.application.input.TransactionCsvLine;
import transactionimport.application.input.TransactionCsvReader;

@Component
// Lombokの@RequiredArgsConstructorは、private finalフィールドを引数に取るコンストラクタを生成する
@RequiredArgsConstructor
// Implementation Technique 19:
// 継承で拡張せず、TransactionCsvReader interfaceの別実装として差し替える
public final class ClasspathTransactionCsvReader implements TransactionCsvReader {

	private final ResourceLoader resourceLoader;

	// ResourceLoaderを直接生成せず、Spring DIでインフラ依存を注入する
	// Lombokの@RequiredArgsConstructorが、下記と同等のコンストラクタを生成する
	// public ClasspathTransactionCsvReader(ResourceLoader resourceLoader) {
	// 	this.resourceLoader = resourceLoader;
	// }

	@Override
	public List<TransactionCsvLine> readRows(String fileName) {
		Objects.requireNonNull(fileName, "fileName");

		Resource resource = resourceLoader.getResource("classpath:" + fileName);
		List<TransactionCsvLine> rows = new ArrayList<>();

		// finalizerやCleanerにリソース解放を任せず、明示的なライフサイクル管理を選ぶ
		// AutoCloseableはtry-with-resourcesで確実にcloseする
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
			String header = reader.readLine();
			if (header == null) {
				return List.copyOf(rows);
			}

			String line;
			int lineNumber = 1;
			while ((line = reader.readLine()) != null) {
				lineNumber++;
				rows.add(new TransactionCsvLine(lineNumber, line));
			}
			return List.copyOf(rows);
		} catch (IOException e) {
			// IOExceptionをそのまま漏らさず、CSV読込というアプリケーション文脈の例外へ変換する
			throw new CsvReadException("Failed to read transaction CSV. fileName=" + fileName, e);
		}
	}
}
