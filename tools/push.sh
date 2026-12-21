#!/usr/bin/env bash
# Push main to GitHub using the token in the agent's private file area.
set -e
cd /workspace/SoulEdge
T=$(cat ~/.secrets/gh_token)
git add -A
if ! git diff --cached --quiet; then
  git -c commit.gpgsign=false commit -q -m "${1:-update}"
fi
git push -q "https://x-access-token:$T@github.com/soul-technologies/SoulEdge.git" main
echo pushed
