#!/usr/bin/env python3
"""Query OSV for Maven coordinates; an unavailable feed is an unresolved check."""

import json
import sys
import urllib.request
import xml.etree.ElementTree as ET

NS = {"v": "https://schema.gradle.org/dependency-verification"}
root = ET.parse(sys.argv[1]).getroot()
components = sorted({(c.get("group"), c.get("name"), c.get("version"))
                     for c in root.findall(".//v:component", NS)})
queries = [{"package": {"ecosystem": "Maven", "name": f"{g}:{n}"}, "version": v}
           for g, n, v in components]
findings = []
for start in range(0, len(queries), 100):
    batch = queries[start:start + 100]
    request = urllib.request.Request(
        "https://api.osv.dev/v1/querybatch",
        data=json.dumps({"queries": batch}).encode(),
        headers={"Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(request, timeout=40) as response:
        results = json.load(response)["results"]
    for coordinate, result in zip(components[start:start + 100], results):
        if result.get("vulns"):
            findings.append({"coordinate": coordinate,
                             "ids": [v["id"] for v in result["vulns"]]})
print(json.dumps({"queried": len(queries), "findings": findings}, indent=2))
