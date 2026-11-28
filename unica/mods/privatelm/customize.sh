#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# PrivateLM is intentionally excluded from this personal ROM build.
DELETE_FROM_WORK_DIR "system" "system/app/PrivateLM" || return 1
_PRIVATE_LM_ALLOWLIST="$WORK_DIR/system/system/etc/sysconfig/allowed-system-preload-apps.xml"
if [[ -f "$_PRIVATE_LM_ALLOWLIST" ]]; then
    python3 - "$_PRIVATE_LM_ALLOWLIST" <<'PY_XML' || return 1
from pathlib import Path
import sys
import xml.etree.ElementTree as ET
path = Path(sys.argv[1])
tree = ET.parse(path)
root = tree.getroot()
for node in list(root):
    if node.attrib.get("package") == "com.orailnoor.privatelm":
        root.remove(node)
tree.write(path, encoding="utf-8", xml_declaration=True)
PY_XML
fi
unset _PRIVATE_LM_ALLOWLIST
