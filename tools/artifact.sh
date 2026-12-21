#!/usr/bin/env bash
# Download the newest artifact with this name into /workspace/SoulEdge/out
set -e
T=$(cat ~/.secrets/gh_token)
NAME="$1"
mkdir -p /workspace/SoulEdge/out
ID=$(curl -sS -H "Authorization: Bearer $T" 'https://api.github.com/repos/soul-technologies/SoulEdge/actions/artifacts?per_page=100' | jq -r --arg n "$NAME" '[.artifacts[] | select(.name==$n)] | sort_by(.created_at) | last | .id')
echo "artifact $NAME id=$ID"
[ -n "$ID" ] && [ "$ID" != "null" ] || exit 1
curl -sSL -H "Authorization: Bearer $T" "https://api.github.com/repos/soul-technologies/SoulEdge/actions/artifacts/$ID/zip" -o "/workspace/SoulEdge/out/$NAME.zip"
ls -l "/workspace/SoulEdge/out/$NAME.zip"
