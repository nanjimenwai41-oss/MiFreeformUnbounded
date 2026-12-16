#!/usr/bin/env python3
"""Verify native build identity and 16 KB ELF/ZIP alignment of every APK library."""

import argparse
from pathlib import Path
import struct
import zipfile

NATIVE_VARIANT_BY_BUILD_TYPE = {
    "debug": "Debug",
    "release": "Release",
    "migration": "Release",
    "migrationDebug": "Debug",
}


def program_headers(data: bytes):
    if data[:6] != b"\x7fELF\x02\x01":
        raise ValueError("Expected a little-endian ELF64 library")
    phoff = struct.unpack_from("<Q", data, 32)[0]
    phsize, phcount = struct.unpack_from("<HH", data, 54)
    if phsize < 56 or phcount == 0 or phoff + phsize * phcount > len(data):
        raise ValueError("Invalid ELF program header table")
    for index in range(phcount):
        yield struct.unpack_from("<IIQQQQQQ", data, phoff + index * phsize)


def verify_elf_alignment(data: bytes) -> None:
    loads = [header for header in program_headers(data) if header[0] == 1]
    if not loads:
        raise ValueError("ELF library has no PT_LOAD segments")
    for _, _, offset, address, _, size, _, alignment in loads:
        if alignment < 16384 or alignment & (alignment - 1):
            raise ValueError(f"PT_LOAD alignment {alignment:#x} does not support 16 KB pages")
        if offset % alignment != address % alignment:
            raise ValueError("PT_LOAD file offset and virtual address are not congruent")
        if offset + size > len(data):
            raise ValueError("PT_LOAD segment exceeds library size")


def verify_apk_alignment(archive: zipfile.ZipFile) -> int:
    libraries = [info for info in archive.infolist() if info.filename.startswith("lib/") and info.filename.endswith(".so")]
    if not libraries:
        raise ValueError("APK contains no native libraries")
    for info in libraries:
        try:
            verify_elf_alignment(archive.read(info))
            if info.compress_type == zipfile.ZIP_STORED:
                archive.fp.seek(info.header_offset)
                header = archive.fp.read(30)
                name_size, extra_size = struct.unpack_from("<HH", header, 26)
                data_offset = info.header_offset + 30 + name_size + extra_size
                if data_offset % 16384:
                    raise ValueError(f"Uncompressed library ZIP offset {data_offset:#x} is not 16 KB aligned")
        except (ValueError, struct.error) as error:
            raise ValueError(f"{info.filename}: {error}") from error
    return len(libraries)


def build_id(data: bytes) -> str:
    for header in program_headers(data):
        if header[0] != 4:  # PT_NOTE
            continue
        offset = header[2]
        end = offset + header[5]
        if end > len(data):
            raise ValueError("ELF note exceeds library size")
        while offset + 12 <= end:
            namesize, descsize, kind = struct.unpack_from("<III", data, offset)
            offset += 12
            name = data[offset:offset + namesize]
            offset += (namesize + 3) & ~3
            description = data[offset:offset + descsize]
            offset += (descsize + 3) & ~3
            if kind == 3 and name == b"GNU\0" and len(description) == descsize:
                return description.hex()
    raise ValueError("ELF library has no GNU build ID")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--variant", choices=("debug", "release", "migration", "migrationDebug"), default="release")
    parser.add_argument("--apk", type=Path)
    parser.add_argument("--native-library", type=Path)
    args = parser.parse_args()
    root = Path(__file__).resolve().parent.parent
    apk = args.apk or root / f"app/build/outputs/apk/{args.variant}/app-{args.variant}.apk"
    native_variant = NATIVE_VARIANT_BY_BUILD_TYPE[args.variant]
    candidates = list((root / "app/build/intermediates/cxx" / native_variant).glob(
        "*/obj/local/arm64-v8a/libfreeformnative.so"))
    library = args.native_library or (max(candidates, key=lambda p: p.stat().st_mtime) if candidates else None)
    if library is None:
        raise SystemExit("Native verification failed: no compiled arm64-v8a library")
    try:
        expected = build_id(library.read_bytes())
        with zipfile.ZipFile(apk) as archive:
            count = verify_apk_alignment(archive)
            actual = build_id(archive.read("lib/arm64-v8a/libfreeformnative.so"))
        if actual != expected:
            raise ValueError(f"APK build ID {actual} does not match compiled library {expected}")
    except (OSError, KeyError, ValueError, struct.error, zipfile.BadZipFile) as error:
        raise SystemExit(f"Native verification failed: {error}") from error
    print(f"Native OK: {args.variant} arm64-v8a build ID {actual}")
    print(f"16 KB alignment OK: all {count} packaged native libraries")


if __name__ == "__main__":
    main()
