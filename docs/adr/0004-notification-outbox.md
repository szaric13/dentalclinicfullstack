# 4. Transactional outbox without a message broker

**Status:** accepted

**Context.** Notifications were commented out. Sending inside the request would make booking depend on the mail server,
and would announce appointments whose transaction is later rolled back.

**Decision.** A message is inserted into `notifications` in the same transaction as the change it announces. A
background job claims due rows with `FOR UPDATE SKIP LOCKED`, leases them, and sends them outside the transaction.
Failures are retried after 1 min, 5 min, 30 min and 2 h, then marked `FAILED`. Codes and links have an expiry, after
which they are not sent, and their text is erased after delivery.

**Alternatives.** `@Async` loses messages on restart. Kafka or RabbitMQ would still need an outbox to be reliable, plus
a broker to run, for a few hundred messages a day.

**Consequences.** Delivery is *at least once*: a crash between sending and recording repeats a message. Delivery lags by up
to five seconds. Several instances can share the work.
