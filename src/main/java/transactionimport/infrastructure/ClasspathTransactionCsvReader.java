package transactionimport.infrastructure;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import transactionimport.application.port.CsvRow;
import transactionimport.application.port.TransactionCsvReader;

@Component
public class ClasspathTransactionCsvReader implements TransactionCsvReader {

	private final ResourceLoader resourceLoader;

	// ResourceLoaderを直接生成せず、Spring DIでインフラ依存を注入する
	public ClasspathTransactionCsvReader(ResourceLoader resourceLoader) {
		this.resourceLoader = resourceLoader;
	}

	@Override
	public List<CsvRow> readRows(String fileName) {
		Resource resource = resourceLoader.getResource("classpath:" + fileName);
		List<CsvRow> rows = new ArrayList<>();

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
				rows.add(new CsvRow(lineNumber, line));
			}
			return List.copyOf(rows);
		} catch (IOException e) {
			throw new IllegalStateException("Failed to read transaction CSV: " + fileName, e);
		}
	}
}
