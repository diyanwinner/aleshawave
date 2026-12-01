#!/usr/bin/env python3
"""Compare candidate hashes with repository checksums; never grant trust automatically."""

import argparse
from concurrent.futures import ThreadPoolExecutor
import json
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
import zipfile

NS = {"v": "https://schema.gradle.org/dependency-verification"}
REPOSITORIES = {
    "maven-central": "https://repo.maven.apache.org/maven2/",
    "google-maven": "https://dl.google.com/dl/android/maven2/",
    "jitpack": "https://jitpack.io/",
}
CENTRAL_GITHUB = {"com.github.tony19", "com.github.ben-manes.caffeine"}


def repository(group):
    if group.startswith("com.github.") and group not in CENTRAL_GITHUB:
        return "jitpack"
    if group.startswith(("androidx.", "com.android.", "com.google.android.",
                         "com.google.firebase.", "com.google.gms.")):
        return "google-maven"
    return "maven-central"


def publisher_hash(url):
    try:
        with urllib.request.urlopen(url, timeout=12) as response:
            value = response.read(200).decode().strip().split()[0].lower()
            return value if len(value) == 64 and all(c in "0123456789abcdef" for c in value) else None
    except (urllib.error.URLError, ValueError, IndexError, UnicodeDecodeError):
        return None


def check(entry):
    group, name, version, filename, candidate = entry
    repo = repository(group)
    url = f"{REPOSITORIES[repo]}{group.replace('.', '/')}/{name}/{version}/{filename}"
    official = publisher_hash(url + ".sha256")
    status = ("consistent_but_provenance_unverified" if official == candidate else
              "mismatched" if official else "unresolved")
    return {"coordinate": f"{group}:{name}:{version}", "artifact": filename,
            "repository_candidate": repo, "status": status,
            "publisher_checksum": official, "candidate_checksum": candidate}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("candidate")
    parser.add_argument("--group-prefix", default="")
    parser.add_argument("--output")
    parser.add_argument("--workers", type=int, default=16)
    args = parser.parse_args()
    if args.candidate.endswith(".zip"):
        with zipfile.ZipFile(args.candidate) as archive:
            root = ET.fromstring(archive.read("UNTRUSTED-verification-metadata.xml"))
    else:
        root = ET.parse(args.candidate).getroot()
    entries = []
    for component in root.findall(".//v:component", NS):
        group, name, version = (component.get(k) for k in ("group", "name", "version"))
        if not group.startswith(args.group_prefix):
            continue
        for artifact in component.findall("v:artifact", NS):
            recorded = artifact.find("v:sha256", NS)
            if recorded is not None:
                entries.append((group, name, version, artifact.get("name"), recorded.get("value")))
    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        results = list(pool.map(check, entries))
    counts = {name: sum(row["status"] == name for row in results) for name in
              ("publisher_verified", "independently_reproduced",
               "consistent_but_provenance_unverified", "mismatched", "unresolved")}
    report = {"counts": counts, "entries": results,
              "note": "A matching repository checksum does not authenticate its publisher or prove reproducibility."}
    output = json.dumps(report, indent=2)
    if args.output:
        with open(args.output, "w", encoding="utf-8") as target:
            target.write(output + "\n")
    else:
        print(output)


if __name__ == "__main__":
    main()
