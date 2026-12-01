#!/usr/bin/env python3
"""Compare an audit ZIP with publisher checksums; never promote generated hashes."""

import argparse
import json
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
import zipfile

NS = {"v": "https://schema.gradle.org/dependency-verification"}
CENTRAL = "https://repo.maven.apache.org/maven2/"


def publisher_hash(url):
    try:
        with urllib.request.urlopen(url, timeout=12) as response:
            value = response.read(200).decode().strip().split()[0].lower()
            return value if len(value) == 64 and all(c in "0123456789abcdef" for c in value) else None
    except (urllib.error.URLError, ValueError, IndexError):
        return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("audit_zip")
    parser.add_argument("--group-prefix", default="com.github.")
    args = parser.parse_args()
    with zipfile.ZipFile(args.audit_zip) as archive:
        root = ET.fromstring(archive.read("UNTRUSTED-verification-metadata.xml"))
    results = []
    for component in root.findall(".//v:component", NS):
        group, name, version = (component.get(k) for k in ("group", "name", "version"))
        if not group.startswith(args.group_prefix):
            continue
        for artifact in component.findall("v:artifact", NS):
            recorded = artifact.find("v:sha256", NS)
            if recorded is None:
                continue
            filename = artifact.get("name")
            base = f"{CENTRAL}{group.replace('.', '/')}/{name}/{version}/{filename}"
            official = publisher_hash(base + ".sha256")
            status = "publisher_checksum_match" if official == recorded.get("value") else (
                "mismatch" if official else "unresolved"
            )
            results.append({"coordinate": f"{group}:{name}:{version}", "artifact": filename,
                            "status": status, "publisher_sha256": official,
                            "candidate_sha256": recorded.get("value")})
    print(json.dumps(results, indent=2))


if __name__ == "__main__":
    main()
