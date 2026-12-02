Runbook: Database connection pool exhaustion
Version: 2
Status: CURRENT
Service: ecommerce-api
Updated: 2025-03-11
Owner: platform-team

Alert: hikaricp_connections_pending is above zero for more than one minute.

Remediation:
1. Take a thread dump from /actuator/threaddump and look for threads waiting on HikariPool.getConnection.
2. Identify long running transactions in pg_stat_activity.
3. Restart the affected instance only after capturing the thread dump.
