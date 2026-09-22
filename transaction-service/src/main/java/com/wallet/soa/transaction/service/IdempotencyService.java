package com.wallet.soa.transaction.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wallet.soa.transaction.dto.TransactionResponse;
import com.wallet.soa.transaction.model.IdempotencyRecord;
import com.wallet.soa.transaction.repository.IdempotencyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class IdempotencyService {

    private final IdempotencyRepository idempotencyRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Optional<TransactionResponse> getExistingResponse(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }

        Optional<IdempotencyRecord> recordOpt = idempotencyRepository.findByIdempotencyKey(idempotencyKey);
        if (recordOpt.isPresent()) {
            IdempotencyRecord record = recordOpt.get();
            if ("COMPLETED".equals(record.getStatus()) && record.getResponsePayload() != null) {
                try {
                    log.info("Idempotent cache hit for key {}. Returning existing transaction.", idempotencyKey);
                    return Optional.of(objectMapper.readValue(record.getResponsePayload(), TransactionResponse.class));
                } catch (Exception e) {
                    log.error("Failed to parse cached idempotency payload for key {}: {}", idempotencyKey, e.getMessage());
                }
            } else if ("IN_PROGRESS".equals(record.getStatus())) {
                throw new IllegalStateException("Transaction with Idempotency-Key '" + idempotencyKey + "' is already in progress.");
            }
        }
        return Optional.empty();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordInProgress(String idempotencyKey, String transactionId) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) return;

        IdempotencyRecord record = IdempotencyRecord.builder()
                .idempotencyKey(idempotencyKey)
                .transactionId(transactionId)
                .status("IN_PROGRESS")
                .build();
        idempotencyRepository.save(record);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordCompleted(String idempotencyKey, String transactionId, TransactionResponse response) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) return;

        try {
            String jsonPayload = objectMapper.writeValueAsString(response);
            IdempotencyRecord record = idempotencyRepository.findByIdempotencyKey(idempotencyKey)
                    .orElse(IdempotencyRecord.builder().idempotencyKey(idempotencyKey).build());

            record.setTransactionId(transactionId);
            record.setStatus("COMPLETED");
            record.setResponsePayload(jsonPayload);
            idempotencyRepository.save(record);
        } catch (Exception e) {
            log.error("Failed to serialize idempotency payload for key {}: {}", idempotencyKey, e.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailed(String idempotencyKey, String transactionId) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) return;

        IdempotencyRecord record = idempotencyRepository.findByIdempotencyKey(idempotencyKey)
                .orElse(IdempotencyRecord.builder().idempotencyKey(idempotencyKey).build());

        record.setTransactionId(transactionId);
        record.setStatus("FAILED");
        idempotencyRepository.save(record);
    }
}
