package transactionimport.application.validation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import transactionimport.domain.TransactionRecord;

@Component
public class TransactionValidator {

	// このValidatorはキャッシュやListenerを保持しないため、参照解放が必要な実装は採用しない
	public List<String> validate(TransactionRecord record) {
		List<String> messages = new ArrayList<>();

		if (!record.hasRequiredText()) {
			messages.add("required text field is blank");
		}
		if (record.amount().compareTo(BigDecimal.ZERO) <= 0) {
			messages.add("amount must be positive");
		}
		if (!"JPY".equals(record.currency())) {
			messages.add("currency must be JPY");
		}

		return List.copyOf(messages);
	}
}
