#!/usr/bin/env bash
# Download and unpack the newest run's logs.
T=$(cat ~/.secrets/gh_token)
ID=$(curl -sS -H "Authorization: Bearer $T" 'https://api.github.com/repos/soul-technologies/SoulEdge/actions/runs?per_page=1' | jq -r '.workflow_runs[0].id')
rm -rf /tmp/logs /tmp/logs.zip
curl -sSL -H "Authorization: Bearer $T" "https://api.github.com/repos/soul-technologies/SoulEdge/actions/runs/$ID/logs" -o /tmp/logs.zip
ls -l /tmp/logs.zip
mkdir -p /tmp/logs
unzip -o -q /tmp/logs.zip -d /tmp/logs || true
ls /tmp/logs | head
