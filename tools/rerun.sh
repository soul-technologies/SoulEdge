#!/usr/bin/env bash
T=$(cat ~/.secrets/gh_token)
ID=$(curl -sS -H "Authorization: Bearer $T" 'https://api.github.com/repos/soul-technologies/SoulEdge/actions/runs?per_page=1' | jq -r '.workflow_runs[0].id')
curl -sS -X POST -H "Authorization: Bearer $T" -H 'Accept: application/vnd.github+json' \
  "https://api.github.com/repos/soul-technologies/SoulEdge/actions/runs/$ID/rerun" -o /tmp/rerun.json -w 'rerun %{http_code}\n'
cat /tmp/rerun.json | head -3
