#!/usr/bin/env bash
# Print the newest run and, if it finished, its job steps.
T=$(cat ~/.secrets/gh_token)
R=$(curl -sS -H "Authorization: Bearer $T" 'https://api.github.com/repos/soul-technologies/SoulEdge/actions/runs?per_page=1')
ID=$(echo "$R" | jq -r '.workflow_runs[0].id')
echo "$R" | jq -r '.workflow_runs[0] | "run \(.id) \(.status) \(.conclusion)"'
curl -sS -H "Authorization: Bearer $T" "https://api.github.com/repos/soul-technologies/SoulEdge/actions/runs/$ID/jobs" \
 | jq -r '.jobs[] | "job: \(.name) \(.conclusion)", (.steps[]? | "  \(.number) \(.name) \(.conclusion)")'
