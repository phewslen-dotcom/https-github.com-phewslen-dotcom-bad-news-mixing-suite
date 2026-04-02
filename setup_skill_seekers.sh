#!/usr/bin/env bash
# B.N.A. Skill Seekers Setup
# Installs skill-seekers and wires up the MCP server + knowledge base

set -e

echo "[B.N.A.] Installing skill-seekers..."
pip install "skill-seekers[all]"

echo "[B.N.A.] Ingesting project into knowledge base..."
skill-seekers create . --target claude --enhance-workflow architecture-comprehensive

echo "[B.N.A.] Packaging for RAG frameworks..."
skill-seekers package knowledge/bna_mixing_suite --target langchain
skill-seekers package knowledge/bna_mixing_suite --target llamaindex

echo "[B.N.A.] Starting MCP server (stdio)..."
echo "Add to Claude Code MCP config:"
echo "  python -m skill_seekers.mcp.server_fastmcp"
echo ""
echo "[B.N.A.] Skill Seekers ready. Knowledge base: SKILL.md"
