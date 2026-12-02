#!/bin/bash
set -u
KIBANA_URL="${KIBANA_URL:-http://kibana:5601}"
OBJECTS_FILE="${OBJECTS_FILE:-/setup/saved-objects.ndjson}"
DATA_VIEW_ID="${DATA_VIEW_ID:-ecommerce-logs}"

for attempt in $(seq 1 60); do
  if curl -sf "${KIBANA_URL}/api/status" | grep -q '"level":"available"'; then
    break
  fi
  echo "Waiting for Kibana (${attempt}/60)"
  sleep 5
done

for attempt in $(seq 1 10); do
  response=$(curl -s -X POST "${KIBANA_URL}/api/saved_objects/_import?overwrite=true" \
    -H "kbn-xsrf: true" \
    -F "file=@${OBJECTS_FILE}")
  if echo "${response}" | grep -q '"success":true'; then
    curl -s -X POST "${KIBANA_URL}/api/data_views/default" \
      -H "kbn-xsrf: true" \
      -H "Content-Type: application/json" \
      -d "{\"data_view_id\":\"${DATA_VIEW_ID}\",\"force\":true}" > /dev/null
    echo "Kibana saved objects imported"
    exit 0
  fi
  echo "Import attempt ${attempt} failed: ${response}"
  sleep 5
done

echo "Kibana saved objects import failed"
exit 1
