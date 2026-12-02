Runbook: Kafka consumer lag on order-events
Version: 7
Status: CURRENT
Service: order-service
Updated: 2025-04-02
Owner: platform-team

Alert: order-events lag growing.

Remediation:
1. Check partition skew and the slowest consumer instance in Grafana.
2. Scale the ecommerce-api consumers up to the partition count.
3. Check database latency in the analytics update path.
4. Escalate to the on-call engineer before changing any consumer group offsets.
