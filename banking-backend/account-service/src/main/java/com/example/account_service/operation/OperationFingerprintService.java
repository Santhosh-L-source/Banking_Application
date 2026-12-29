package com.example.account_service.operation;

import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class OperationFingerprintService {
    public String fingerprint(AccountOperationRequest r) {
        BigDecimal amount = r.amount().setScale(2, java.math.RoundingMode.UNNECESSARY);
        String value = String.join("|", r.operationType().name(), r.actorId(), r.transactionReference(),
                String.valueOf(r.sourceAccountId()), String.valueOf(r.destinationAccountId()), amount.toPlainString(), "INR");
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
