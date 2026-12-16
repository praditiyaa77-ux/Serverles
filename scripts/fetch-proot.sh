#!/usr/bin/env bash
# Ambil proot, loader, dan libtalloc (aarch64) dari repo Termux, ubah nama agar bisa dipaketkan di jniLibs.
set -euo pipefail
BASE=https://packages.termux.dev/apt/termux-main
OUT="$PWD/app/src/main/jniLibs/arm64-v8a"
mkdir -p "$OUT"
W=$(mktemp -d)
cd "$W"
curl -fsSL "$BASE/dists/stable/main/binary-aarch64/Packages" -o Packages
pkgfile() {
  awk -v p="$1" 'BEGIN{RS="";FS="\n"}{n="";f="";for(i=1;i<=NF;i++){if($i~/^Package: /)n=substr($i,10);if($i~/^Filename: /)f=substr($i,11)}if(n==p){print f;exit}}' Packages
}
for pkg in proot libtalloc; do
  f=$(pkgfile "$pkg")
  [ -n "$f" ] || { echo "Paket $pkg tidak ditemukan di repo Termux"; exit 1; }
  curl -fsSL "$BASE/$f" -o "$pkg.deb"
  mkdir "x-$pkg"
  (cd "x-$pkg" && ar x "../$pkg.deb" && tar -xf data.tar.xz)
done
P=$(find x-proot -type f -name proot | head -1)
L=$(find x-proot -type f -path '*libexec/proot/loader' | head -1)
T=$(find x-libtalloc -type f -name 'libtalloc.so*' | head -1)
for v in "$P" "$L" "$T"; do [ -n "$v" ] || { echo "Berkas proot/loader/talloc tidak lengkap"; exit 1; }; done
cp "$P" "$OUT/libproot.so"
cp "$L" "$OUT/libproot-loader.so"
cp "$T" "$OUT/libtalloc.so"
patchelf --replace-needed libtalloc.so.2 libtalloc.so "$OUT/libproot.so"
echo "NEEDED libproot.so:"
readelf -d "$OUT/libproot.so" | grep NEEDED || true
