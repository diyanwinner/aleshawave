#!/usr/bin/env python3
"""Compare two untrusted Gradle inventories without promoting either."""

import json
import sys
import xml.etree.ElementTree as ET

NS = {"v": "https://schema.gradle.org/dependency-verification"}


def entries(path):
    result = {}
    for component in ET.parse(path).findall(".//v:component", NS):
        coordinate = tuple(component.get(k) for k in ("group", "name", "version"))
        for artifact in component.findall("v:artifact", NS):
            digest = artifact.find("v:sha256", NS)
            if digest is not None:
                result[coordinate + (artifact.get("name"),)] = digest.get("value")
    return result


def main():
    first, second = (entries(path) for path in sys.argv[1:3])
    keys = first.keys() | second.keys()
    report = {
        "first_count": len(first),
        "second_count": len(second),
        "added": [key for key in sorted(keys) if key not in first],
        "removed": [key for key in sorted(keys) if key not in second],
        "changed": [key for key in sorted(keys) if key in first and key in second and first[key] != second[key]],
    }
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
