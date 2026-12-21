#!/usr/bin/env bash
# Download one artifact by name into /workspace/SoulEdge/out
set -e
T=$(cat ~/.secrets/gh_token)
NAME="$1"
mkdir -p /workspace/SoulEdge/out
ID=$(curl -sS -H "Authorization: Bearer $T" 'https://api.github.com/repos/soul-technologies/SoulEdge/actions/artifacts?per_page=50' | jq -r --arg n "$NAME" '.artifacts[] | select(.name==$n) | .id' | head -1)
echo "artifact $NAME id=$ID"
[ -n "$ID" ] || exit 1
curl -sSL -H "Authorization: Bearer $T" "https://api.github.com/repos/soul-technologies/SoulEdge/actions/artifacts/$ID/zip" -o "/workspace/SoulEdge/out/$NAME.zip"
ls -l "/workspace/SoulEdge/out/$NAME.zip"
