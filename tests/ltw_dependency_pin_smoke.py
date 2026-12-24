#!/usr/bin/env python3
"""Guard against silently picking an unverified LTW artifact from another branch."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
KNOWN_GOOD_LTW_RUN_ID = "49023392262"
WORKFLOWS = (
    ROOT / ".github/workflows/android.yml",
    ROOT / ".github/workflows/release.yml",
)

for workflow in WORKFLOWS:
    source = workflow.read_text()
    assert "repo: MojoLauncher/LTW" in source, workflow
    section = source.split("- name: Get LTW", 1)[1].split("- name: Get Mesa", 1)[0]
    assert f"run_id: {KNOWN_GOOD_LTW_RUN_ID}" in section, workflow
    assert "name: output-aar" in section, workflow
    assert "workflow_conclusion:" not in section, workflow
    assert "continue-on-error: true" not in section, workflow

print("LTW dependency is pinned to the known-good pre-EGL artifact in both build workflows.")
