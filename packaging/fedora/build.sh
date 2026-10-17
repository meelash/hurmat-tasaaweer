#!/usr/bin/env bash
# Build the Fedora package (and its source package, for COPR) into dist/.
#   packaging/fedora/build.sh           .src.rpm and .rpm
#   packaging/fedora/build.sh --srpm    .src.rpm only
# Needs rpmbuild and python3-devel; the models in models/ (tools/export_models.sh,
# or MODELS=dir); downloads ncnn's wheel for this system's Python.
set -euo pipefail
REPO=$(cd "$(dirname "$0")/../.." && pwd)
cd "$REPO"
NAME=hurmat-tasaaweer
SPEC=packaging/fedora/$NAME.spec
MODELS=${MODELS:-models}
TOP=$REPO/build/rpm
NCNN=$(sed -n 's/^%global ncnn_version //p' "$SPEC")
PYV=$(rpm --eval '%{python3_version_nodots}')

# v0.1.0 → 0.1.0; 3 commits later → 0.1.0^3.gabc1234 (sorts after 0.1.0, before 0.1.1).
desc=$(git describe --tags --match 'v*' 2>/dev/null || echo v0.0.0-0-g$(git rev-parse --short HEAD))
VER=${desc#v}
if [[ $VER =~ ^(.+)-([0-9]+)-g([0-9a-f]+)$ ]]; then
    VER="${BASH_REMATCH[1]}^${BASH_REMATCH[2]}.g${BASH_REMATCH[3]}"
fi
[ -n "$(git status --porcelain)" ] && VER="$VER.dirty"

rm -rf "$TOP" && mkdir -p "$TOP/SOURCES"
# The working tree (tracked and new files), so uncommitted changes are included.
git ls-files -co --exclude-standard -- hurmat extension packaging LICENSE NOTICE.md README.md |
    tar -czf "$TOP/SOURCES/$NAME-$VER.tar.gz" --transform "s|^|$NAME-$VER/|" -T -
for m in yolo11s-seg yolo11s-pose; do
    d=$MODELS/${m}_ncnn_model
    [ -f "$d/model.ncnn.bin" ] || { echo "missing $d (run tools/export_models.sh)" >&2; exit 1; }
done
tar -czf "$TOP/SOURCES/$NAME-models.tar.gz" -C "$MODELS" \
    yolo11s-seg_ncnn_model/{metadata.yaml,model.ncnn.param,model.ncnn.bin} \
    yolo11s-pose_ncnn_model/{metadata.yaml,model.ncnn.param,model.ncnn.bin}
python3 -m pip download -q --no-deps --only-binary=:all: --python-version "$PYV" \
    --platform manylinux_2_28_x86_64 "ncnn==$NCNN" -d "$TOP/SOURCES"

mode=-ba
[ "${1:-}" = --srpm ] && mode=-bs
rpmbuild "$mode" --define "_topdir $TOP" --define "ver $VER" "$SPEC"
mkdir -p dist
find "$TOP/RPMS" "$TOP/SRPMS" -name '*.rpm' -exec cp {} dist/ \; 2>/dev/null
ls -1 dist/$NAME-*.rpm
