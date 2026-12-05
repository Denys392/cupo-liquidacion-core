# DTOs

Propuesta en `record` de Java, basada en las solicitudes del catálogo de endpoints y en el modelo de datos final. Los nombres y validaciones se pueden ajustar al programar. Cada respuesta va dentro de `ApiResponse<T>`.

## Comunes
```java
record ApiResponse<T>(boolean success, T data, Meta meta) {}
record Meta(String correlationId, OffsetDateTime timestamp) {}
record PageResponse<T>(List<T> content, int page, int size, long totalElements) {}
record ErrorResponse(OffsetDateTime timestamp, int status, String code, String message, String correlationId) {}
record ReasonRequest(@NotBlank @Size(max = 500) String reason) {}
```
`ReasonRequest` sirve para aprobar, rechazar, enviar a revisión, cerrar, anular y revertir.

## identity-service
```java
record LoginRequest(@NotBlank String username, @NotBlank String password) {}
record RefreshRequest(@NotBlank String refreshToken) {}   // también para logout
record UserSummary(UUID id, String username, List<String> roles) {}
record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn, UserSummary user) {}
```

## accounts-service
```java
record CreateAccountRequest(@NotBlank String customerName, @NotBlank String documentNumber,
        @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal creditLimit) {}
record UpdateCreditLimitRequest(@NotNull @PositiveOrZero BigDecimal newCreditLimit, @NotBlank String reason) {}
record AccountResponse(UUID id, String customerName, String documentNumber, BigDecimal creditLimit,
        BigDecimal outstandingDebt, BigDecimal availableCredit, String status) {}
record BalanceResponse(UUID accountId, BigDecimal creditLimit, BigDecimal outstandingDebt, BigDecimal availableCredit) {}
record LedgerEntryResponse(UUID id, String movementType, String direction, BigDecimal amount,
        String sourceService, String sourceEntityType, UUID sourceEntityId, Instant occurredAt) {}
```

## catalog-service
```java
record CreateProductRequest(@NotBlank String code, @NotBlank String name, @NotNull @Positive BigDecimal unitPrice) {}
record UpdateProductRequest(String name, @Positive BigDecimal unitPrice, Boolean active) {}
record ProductResponse(UUID id, String code, String name, BigDecimal unitPrice, boolean active) {}
```

## dispatch-service
```java
record CreateDispatchRequest(@NotNull UUID accountId, @NotNull LocalDate dispatchDate,
        @NotEmpty List<@Valid DispatchItemRequest> items) {}
record DispatchItemRequest(@NotNull UUID productId, @NotNull @Positive BigDecimal quantity) {}
record DispatchItemResponse(UUID id, UUID productId, String productCode, String productName,
        BigDecimal quantity, BigDecimal unitPrice, BigDecimal subtotal) {}
record DispatchResponse(UUID id, String code, UUID accountId, UUID responsibleUserId, LocalDate dispatchDate,
        String status, BigDecimal totalAmount, Instant confirmedAt, List<DispatchItemResponse> items) {}
```
El precio y el total no llegan en la solicitud: los calcula el backend.

## adjustments-service
```java
record CreateAdjustmentRequest(@NotNull UUID dispatchId, @NotNull AdjustmentType adjustmentType,
        @NotBlank String reason, @NotEmpty List<@Valid AdjustmentItemRequest> items) {}
record AdjustmentItemRequest(@NotNull UUID dispatchItemId, @NotNull @Positive BigDecimal quantity) {}
record AdjustmentItemResponse(UUID dispatchItemId, UUID productId, BigDecimal quantity,
        BigDecimal unitAmount, BigDecimal totalAmount) {}
record DecisionResponse(String decision, UUID decidedBy, String reason, Instant decidedAt) {}
record AdjustmentResponse(UUID id, UUID dispatchId, UUID accountId, AdjustmentType adjustmentType, String reason,
        String status, List<AdjustmentItemResponse> items, List<DecisionResponse> decisions) {}
enum AdjustmentType { MERMA, DEVOLUCION }
```

## settlements-service
```java
record GenerateSettlementRequest(@NotNull UUID accountId, @NotNull LocalDate periodStart, @NotNull LocalDate periodEnd) {}
record SettlementItemResponse(UUID ledgerEntryId, String sourceType, UUID sourceId, BigDecimal amount) {}
record SettlementResponse(UUID id, UUID accountId, LocalDate periodStart, LocalDate periodEnd, String generationType,
        String operationalStatus, String paymentStatus, BigDecimal grossAmount, BigDecimal adjustmentsAmount,
        BigDecimal netAmount, BigDecimal paidAmount, BigDecimal outstandingAmount, List<SettlementItemResponse> items) {}
```
El tipo de generación lo asigna el backend: manual desde la API, automática desde la tarea programada.

## payments-service
La clave de idempotencia viaja en la cabecera `Idempotency-Key`.
```java
record RegisterPaymentRequest(@NotNull @Positive BigDecimal amount, @NotNull OffsetDateTime paymentDate,
        @NotBlank String paymentMethod, String reference) {}
record PaymentResponse(UUID id, UUID settlementId, BigDecimal amount, OffsetDateTime paymentDate, String paymentMethod,
        String reference, UUID registeredBy, String status, UUID ledgerEntryId) {}
record ReversalResponse(UUID id, UUID paymentId, String reason, String status, Instant reversedAt) {}
```

## Auditoría
```java
record AuditRecordResponse(UUID auditId, String correlationId, UUID actorId, String actorType, String username,
        String roleSnapshot, String serviceName, String action, String entityType, UUID entityId,
        String beforeState, String afterState, String reason, String result, Instant occurredAt, String source) {}
```
