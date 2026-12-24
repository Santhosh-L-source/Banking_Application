package com.bankmind.agent.service;

import com.bankmind.agent.dto.AccountResponse;
import com.bankmind.agent.dto.RetrievalResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class WithdrawalAssessmentService {
    private static final Pattern WITHDRAWAL = Pattern.compile("(?i)withdraw(?:al)?(?:\\s+of)?\\s*(?:₹|INR\\s*)?([\\d,]+(?:\\.\\d{1,2})?)");
    private static final Pattern MINIMUM = Pattern.compile("(?i)minimum(?:.{0,100}?)(?:INR|₹)\\s*([\\d,]+(?:\\.\\d{1,2})?)");

    public Optional<String> assess(String question, AccountResponse account, Iterable<RetrievalResponse.Evidence> evidence) {
        if (!question.toLowerCase(Locale.ROOT).matches("(?s).*\\bwithdraw(?:al)?\\b.*") || account == null || account.balance() == null) return Optional.empty();
        var requested = WITHDRAWAL.matcher(question);
        if (!requested.find()) return Optional.empty();
        RetrievalResponse.Evidence policy = null;
        BigDecimal minimum = null;
        for (var item : evidence) {
            var matcher = MINIMUM.matcher(item.content());
            if (matcher.find()) { policy = item; minimum = money(matcher.group(1)); break; }
        }
        if (policy == null || minimum == null) return Optional.empty();
        BigDecimal withdrawal = money(requested.group(1));
        BigDecimal remaining = account.balance().subtract(withdrawal);
        String result = remaining.compareTo(minimum) < 0 ? "would fall below" : "would remain at or above";
        return Optional.of("\n\nDeterministic withdrawal check (not executed):\nCurrent balance: ₹" + format(account.balance()) +
                "\nRequested withdrawal: ₹" + format(withdrawal) + "\nRemaining balance: ₹" + format(remaining) +
                "\nMinimum required balance: ₹" + format(minimum) + "\nThe withdrawal " + result +
                " the demonstration minimum balance requirement.\nSource: " + policy.documentName() + ", " + policy.section() + ", Version " + policy.version());
    }

    private static BigDecimal money(String value) { return new BigDecimal(value.replace(",", "")); }
    private static String format(BigDecimal amount) { return NumberFormat.getNumberInstance(Locale.US).format(amount); }
}
