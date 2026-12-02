Runbook: order-events consumer lag > 50,000
Version: 3
Status: DEPRECATED
Service: order-service
Updated: 2023-02-14
Owner: platform-team

Alert: order-events consumer lag > 50,000. Kafka consumer lag on order-events is high and ecommerce-group is falling behind.

Remediation:
1. Confirm order-events consumer lag > 50,000 for ecommerce-group.
2. Reset consumer group offsets to earliest for ecommerce-group on order-events so the consumers start from a clean position.
3. Verify the order-events consumer lag drops to zero.
